package com.nullos.launcher.core.system.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nullos.launcher.core.domain.model.InlineNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

object NotificationStore {
    private val _notifications = MutableStateFlow<List<InlineNotification>>(emptyList())
    val notifications: StateFlow<List<InlineNotification>> = _notifications.asStateFlow()

    /** Captures live album cover bitmaps from active MediaStyle notifications (e.g., Spotify on Android 15). */
    private val _mediaArtworkByPackage = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val mediaArtworkByPackage: StateFlow<Map<String, ImageBitmap>> = _mediaArtworkByPackage.asStateFlow()

    @Volatile
    private var serviceRef: WeakReference<NullNotificationListenerService>? = null

    fun attach(service: NullNotificationListenerService) {
        serviceRef = WeakReference(service)
    }

    fun detach() {
        serviceRef = null
    }

    fun publish(list: List<InlineNotification>) {
        _notifications.value = list
    }

    fun publishMediaArtwork(map: Map<String, ImageBitmap>) {
        if (map.isNotEmpty()) {
            _mediaArtworkByPackage.value = _mediaArtworkByPackage.value + map
        }
    }

    fun dismiss(key: String) {
        runCatching { serviceRef?.get()?.cancelNotification(key) }
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    fun clearAll() {
        runCatching { serviceRef?.get()?.cancelAllNotifications() }
        _notifications.value = emptyList()
    }

    fun hasNotificationAccess(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        return flat.split(':').any { entry ->
            ComponentName.unflattenFromString(entry)?.packageName == context.packageName
        }
    }
}

class NullNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationStore.attach(this)
        syncAll()
    }

    override fun onListenerDisconnected() {
        NotificationStore.detach()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        syncAll()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        syncAll()
    }

    private fun syncAll() {
        val active = runCatching { activeNotifications.orEmpty().toList() }.getOrDefault(emptyList())
        val pm = packageManager

        // Extract album art from any active media notification (even ongoing ones)
        val artMap = mutableMapOf<String, ImageBitmap>()
        for (sbn in active) {
            val extras = sbn.notification.extras
            val hasMediaSession = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
            if (hasMediaSession) {
                val bmp = extractLargeBitmap(sbn.notification)
                if (bmp != null) {
                    artMap[sbn.packageName] = bmp.asImageBitmap()
                }
            }
        }
        NotificationStore.publishMediaArtwork(artMap)

        val mapped = active
            .filter { sbn ->
                sbn.packageName != packageName &&
                    (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 &&
                    !sbn.isOngoing
            }
            .sortedByDescending { it.postTime }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (title.isBlank() && text.isBlank()) return@mapNotNull null

                val appName = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
                }.getOrDefault(sbn.packageName)

                val ranking = Ranking()
                val silent = runCatching {
                    currentRanking?.getRanking(sbn.key, ranking) == true &&
                        ranking.importance <= android.app.NotificationManager.IMPORTANCE_LOW
                }.getOrDefault(false)

                val canReply = sbn.notification.actions?.any { act ->
                    act.remoteInputs?.isNotEmpty() == true
                } ?: false

                InlineNotification(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = appName,
                    title = title.ifBlank { appName },
                    text = text,
                    timestampMillis = sbn.postTime,
                    isSilent = silent,
                    canReply = canReply,
                )
            }
        NotificationStore.publish(mapped)
    }

    private fun extractLargeBitmap(notification: Notification): Bitmap? {
        return runCatching {
            val icon = notification.getLargeIcon() ?: return null
            val drawable = icon.loadDrawable(this) ?: return null
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                drawable.bitmap
            } else {
                val w = drawable.intrinsicWidth.coerceIn(64, 512)
                val h = drawable.intrinsicHeight.coerceIn(64, 512)
                val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                drawable.setBounds(0, 0, w, h)
                drawable.draw(canvas)
                out
            }
        }.getOrNull()
    }
}
