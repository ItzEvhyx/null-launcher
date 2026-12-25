package com.nullos.launcher.core.system.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nullos.launcher.core.domain.model.InlineNotification
import com.nullos.launcher.core.domain.model.NotificationActionItem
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

    /** Captures small system status icons per notification key so Null's status strip & shade mirror system UI. */
    private val _smallIconsByKey = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val smallIconsByKey: StateFlow<Map<String, ImageBitmap>> = _smallIconsByKey.asStateFlow()

    private val contentIntentsByKey = mutableMapOf<String, PendingIntent>()
    private val packageByKey = mutableMapOf<String, String>()
    private val actionsByKey = mutableMapOf<String, List<Notification.Action>>()

    @Volatile
    private var serviceRef: WeakReference<NullNotificationListenerService>? = null

    fun attach(service: NullNotificationListenerService) {
        serviceRef = WeakReference(service)
    }

    fun detach() {
        serviceRef = null
    }

    fun requestRefresh() {
        runCatching { serviceRef?.get()?.refreshNow() }
    }

    fun publish(
        list: List<InlineNotification>,
        icons: Map<String, ImageBitmap>,
        intents: Map<String, PendingIntent>,
        packages: Map<String, String>,
        actions: Map<String, List<Notification.Action>>,
    ) {
        synchronized(contentIntentsByKey) {
            contentIntentsByKey.clear()
            contentIntentsByKey.putAll(intents)
            packageByKey.clear()
            packageByKey.putAll(packages)
            actionsByKey.clear()
            actionsByKey.putAll(actions)
        }
        _smallIconsByKey.value = icons
        _notifications.value = list
    }

    fun publishMediaArtwork(map: Map<String, ImageBitmap>) {
        if (map.isNotEmpty()) {
            _mediaArtworkByPackage.value = _mediaArtworkByPackage.value + map
        }
    }

    /**
     * Opens the notification's contentIntent with Android 14/15 BAL opt-in,
     * falling back directly to launching the source app package if the PendingIntent is absent or rejected.
     */
    fun open(context: Context, key: String): Boolean {
        val (pi, pkg) = synchronized(contentIntentsByKey) {
            contentIntentsByKey[key] to packageByKey[key]
        }
        val sent = if (pi != null) {
            runCatching {
                sendPendingIntentWithBal(context, pi, null)
                true
            }.getOrDefault(false)
        } else false

        if (sent) return true

        val resolvedPkg = pkg ?: _notifications.value.firstOrNull { it.key == key }?.packageName ?: return false
        return runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage(resolvedPkg)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ?: return false
            context.startActivity(launch)
            true
        }.getOrDefault(false)
    }

    /**
     * Executes a real Notification.Action (e.g., Like, Mute, Start, Reset) or submits a RemoteInput inline reply.
     */
    fun triggerAction(
        context: Context,
        key: String,
        actionIndex: Int,
        replyText: String? = null,
    ): Boolean {
        val action = synchronized(contentIntentsByKey) {
            actionsByKey[key]?.getOrNull(actionIndex)
        } ?: return false
        val pi = action.actionIntent ?: return false

        return runCatching {
            val fillIn = if (!replyText.isNullOrBlank() && !action.remoteInputs.isNullOrEmpty()) {
                val bundle = Bundle()
                action.remoteInputs?.forEach { ri ->
                    bundle.putCharSequence(ri.resultKey, replyText.trim())
                }
                Intent().also { intent ->
                    RemoteInput.addResultsToIntent(action.remoteInputs, intent, bundle)
                }
            } else null

            sendPendingIntentWithBal(context, pi, fillIn)
            requestRefresh()
            true
        }.getOrDefault(false)
    }

    private fun sendPendingIntentWithBal(
        context: Context,
        pi: PendingIntent,
        fillIn: Intent?,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val opts = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
            pi.send(context, 0, fillIn, null, null, null, opts)
        } else {
            pi.send(context, 0, fillIn)
        }
    }

    fun dismiss(key: String) {
        val target = _notifications.value.firstOrNull { it.key == key }
        if (target?.isClearable == false) return
        runCatching { serviceRef?.get()?.cancelNotification(key) }
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    fun clearAll() {
        runCatching { serviceRef?.get()?.cancelAllNotifications() }
        _notifications.value = _notifications.value.filter { !it.isClearable }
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

    fun refreshNow() {
        syncAll()
    }

    private fun syncAll() {
        val active = runCatching { activeNotifications.orEmpty().toList() }.getOrDefault(emptyList())
        val pm = packageManager

        // 1. Extract live album art from any MediaStyle notification (even ongoing ones)
        val artMap = mutableMapOf<String, ImageBitmap>()
        for (sbn in active) {
            val extras = sbn.notification.extras
            if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
                extractLargeBitmap(sbn.notification)?.let { bmp ->
                    artMap[sbn.packageName] = bmp.asImageBitmap()
                }
            }
        }
        NotificationStore.publishMediaArtwork(artMap)

        // 2. Identify group keys that already have real child notifications so we don't duplicate summary wrappers
        val groupsWithChildren = active
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .mapNotNull { it.groupKey }
            .toSet()

        val iconMap = mutableMapOf<String, ImageBitmap>()
        val intentMap = mutableMapOf<String, PendingIntent>()
        val pkgMap = mutableMapOf<String, String>()
        val actionMap = mutableMapOf<String, List<Notification.Action>>()

        // 3. Mirror EVERY system & app notification (including ongoing system alerts like USB, Stopwatch, Step Tracker!)
        val mapped = active
            .filter { sbn ->
                if (sbn.packageName == packageName) return@filter false
                val isGroupSummary = (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
                if (isGroupSummary && sbn.groupKey in groupsWithChildren) return@filter false
                true
            }
            .sortedWith(
                compareBy<StatusBarNotification> { it.isOngoing }
                    .thenByDescending { it.postTime }
            )
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
                val ticker = sbn.notification.tickerText?.toString()?.trim().orEmpty()

                val appName = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
                }.getOrDefault(if (sbn.packageName == "android") "Android System" else sbn.packageName)

                val expandedLines = extractExpandedContextLines(sbn.notification, title, text, bigText)
                val resolvedBody = text.ifBlank { bigText }.ifBlank { expandedLines.lastOrNull().orEmpty() }.ifBlank { subText }.ifBlank { ticker }
                var resolvedTitle = title
                var finalBody = resolvedBody
                var finalExpanded = expandedLines

                // Support custom RemoteViews notifications (e.g., HiOS Stopwatch / Timer) whose EXTRA_TITLE/TEXT are empty
                if (resolvedTitle.isBlank() && finalBody.isBlank()) {
                    val rvTexts = extractRemoteViewsTexts(sbn.notification)
                    if (rvTexts.isNotEmpty()) {
                        resolvedTitle = rvTexts.first()
                        finalBody = rvTexts.drop(1).joinToString(" · ")
                        finalExpanded = rvTexts.drop(1)
                    } else if (sbn.isOngoing) {
                        resolvedTitle = appName
                        finalBody = "Active"
                    } else {
                        return@mapNotNull null
                    }
                }
                if (resolvedTitle.isBlank()) resolvedTitle = appName
                if (finalExpanded.isEmpty() && finalBody.isNotBlank()) {
                    finalExpanded = listOf(finalBody)
                }

                val ranking = Ranking()
                val importance = if (runCatching { currentRanking?.getRanking(sbn.key, ranking) == true }.getOrDefault(false)) {
                    ranking.importance
                } else {
                    NotificationManager.IMPORTANCE_DEFAULT
                }
                val silent = importance <= NotificationManager.IMPORTANCE_LOW

                // Extract real actionable buttons (Like, Reply, Mute, Start, Reset, etc.)
                val rawActions = sbn.notification.actions
                    ?.filter { !it.title.isNullOrBlank() && it.actionIntent != null }
                    .orEmpty()
                val mappedActions = rawActions.mapIndexed { idx, act ->
                    val ri = act.remoteInputs?.firstOrNull()
                    NotificationActionItem(
                        index = idx,
                        title = act.title?.toString()?.trim().orEmpty(),
                        supportsDirectReply = ri != null,
                        replyHint = ri?.label?.toString()?.takeIf { it.isNotBlank() } ?: "Reply…",
                    )
                }
                val canReply = mappedActions.any { it.supportsDirectReply }

                sbn.notification.contentIntent?.let { intentMap[sbn.key] = it }
                pkgMap[sbn.key] = sbn.packageName
                if (rawActions.isNotEmpty()) {
                    actionMap[sbn.key] = rawActions
                }
                extractSmallIconBitmap(sbn.notification)?.let { bmp ->
                    iconMap[sbn.key] = bmp.asImageBitmap()
                }

                InlineNotification(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = appName,
                    title = resolvedTitle,
                    text = finalBody,
                    expandedLines = finalExpanded,
                    actions = mappedActions,
                    timestampMillis = sbn.postTime,
                    isSilent = silent,
                    isOngoing = sbn.isOngoing,
                    isClearable = sbn.isClearable,
                    canReply = canReply,
                )
            }

        NotificationStore.publish(mapped, iconMap, intentMap, pkgMap, actionMap)
    }

    @Suppress("DEPRECATION")
    private fun extractExpandedContextLines(
        notification: Notification,
        title: String,
        text: String,
        bigText: String,
    ): List<String> {
        val extras = notification.extras ?: return emptyList()

        // 1. MessagingStyle messages (Messenger, WhatsApp, Telegram conversation threads)
        val rawMsgs = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (!rawMsgs.isNullOrEmpty()) {
            val msgs = Notification.MessagingStyle.Message.getMessagesFromBundleArray(rawMsgs)
            val lines = msgs.mapNotNull { m ->
                val body = m.text?.toString()?.trim().orEmpty()
                if (body.isBlank()) return@mapNotNull null
                val sender = m.senderPerson?.name?.toString()?.trim().orEmpty()
                if (sender.isNotBlank() && !sender.equals(title, ignoreCase = true)) {
                    "$sender: $body"
                } else {
                    body
                }
            }
            if (lines.isNotEmpty()) return lines.takeLast(8)
        }

        // 2. InboxStyle lines
        val inbox = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotBlank() } }
            .orEmpty()
        if (inbox.isNotEmpty()) return inbox.takeLast(8)

        // 3. BigTextStyle untruncated body
        if (bigText.isNotBlank()) {
            return bigText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(8)
        }

        // 4. Fallback to EXTRA_TEXT
        return if (text.isNotBlank()) listOf(text) else emptyList()
    }

    @Suppress("DEPRECATION")
    private fun extractRemoteViewsTexts(notification: Notification): List<String> = runCatching {
        val rv = notification.bigContentView ?: notification.contentView ?: return emptyList()
        val container = android.widget.FrameLayout(this)
        val view = rv.apply(this, container)
        val out = mutableListOf<String>()
        fun walk(v: android.view.View) {
            if (v is android.widget.TextView) {
                val t = v.text?.toString()?.trim().orEmpty()
                if (t.isNotBlank() && t.length <= 80 && t !in out) out += t
            } else if (v is android.view.ViewGroup) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(view)
        out.take(5)
    }.getOrDefault(emptyList())

    private fun extractLargeBitmap(notification: Notification): Bitmap? = runCatching {
        val drawable = notification.getLargeIcon()?.loadDrawable(this) ?: return null
        drawable.toBitmapSafely(256)
    }.getOrNull()

    private fun extractSmallIconBitmap(notification: Notification): Bitmap? = runCatching {
        val drawable = notification.smallIcon?.loadDrawable(this) ?: return null
        drawable.toBitmapSafely(64)
    }.getOrNull()

    private fun Drawable.toBitmapSafely(maxSize: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null && bitmap.width <= maxSize && bitmap.height <= maxSize) {
            return bitmap
        }
        val w = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSize) ?: maxSize
        val h = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSize) ?: maxSize
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        setBounds(0, 0, w, h)
        draw(canvas)
        return out
    }
}
