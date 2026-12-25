package com.nullos.launcher.core.system.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nullos.launcher.core.domain.model.InlineNotification
import com.nullos.launcher.core.domain.model.NotificationActionItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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

    /** Captures sender portraits / large icons per notification key (e.g., Instagram/Messenger avatars). */
    private val _largeIconsByKey = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val largeIconsByKey: StateFlow<Map<String, ImageBitmap>> = _largeIconsByKey.asStateFlow()

    /** Captures attached rich pictures (BigPictureStyle / shared message photos) per notification key. */
    private val _picturesByKey = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val picturesByKey: StateFlow<Map<String, ImageBitmap>> = _picturesByKey.asStateFlow()

    private val contentIntentsByKey = mutableMapOf<String, PendingIntent>()
    private val packageByKey = mutableMapOf<String, String>()
    private val actionsByKey = mutableMapOf<String, List<Notification.Action>>()
    // Tracks ongoing/non-clearable notifications forcefully dismissed via hold-swipe (key -> postTime)
    private val suppressedPostTimeByKey = mutableMapOf<String, Long>()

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
        smallIcons: Map<String, ImageBitmap>,
        largeIcons: Map<String, ImageBitmap>,
        pictures: Map<String, ImageBitmap>,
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
        _smallIconsByKey.value = smallIcons
        _largeIconsByKey.value = largeIcons
        _picturesByKey.value = pictures
        _notifications.value = list
    }

    fun publishMediaArtwork(map: Map<String, ImageBitmap>) {
        if (map.isNotEmpty()) {
            _mediaArtworkByPackage.value = _mediaArtworkByPackage.value + map
        }
    }

    /**
     * Opens the notification's contentIntent with Android 14/15 BAL allow-always opt-in.
     * For non-Activity PendingIntents (e.g. Meta/Messenger/FB/IG startService or broadcast trampolines
     * blocked by Android 15 BAL for non-SystemUI listeners), sends the PendingIntent AND directly
     * launches the source app so tapping ANY notification reliably opens its app.
     */
    fun open(context: Context, key: String): Boolean {
        val (pi, pkg) = synchronized(contentIntentsByKey) {
            contentIntentsByKey[key] to packageByKey[key]
        }
        val resolvedPkg = pkg ?: _notifications.value.firstOrNull { it.key == key }?.packageName

        if (pi != null) {
            val isActivityIntent = runCatching { pi.isActivity }.getOrDefault(false)
            val sent = runCatching {
                sendPendingIntentWithBal(context, pi, null)
                true
            }.getOrDefault(false)

            // If it was a direct Activity PendingIntent and succeeded, the app is already opening!
            if (sent && isActivityIntent) {
                return true
            }
        }

        // Fallback (or guaranteed launch after service/broadcast trampoline PendingIntent): open the source app directly!
        if (resolvedPkg.isNullOrBlank()) return false
        return runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage(resolvedPkg)
                ?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val opts = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                )
                .toBundle()
            pi.send(context, 0, fillIn, null, null, null, opts)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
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

    /**
     * Force-dismisses ANY notification (including ongoing/non-clearable ones like timers or USB alerts)
     * when the user hold-swipes it: cancels if clearable, snoozes & suppresses locally if ongoing.
     */
    fun forceDismiss(key: String) {
        val target = _notifications.value.firstOrNull { it.key == key }
        val postTime = target?.timestampMillis ?: System.currentTimeMillis()
        synchronized(suppressedPostTimeByKey) {
            suppressedPostTimeByKey[key] = postTime
        }
        val svc = serviceRef?.get()
        if (target?.isClearable != false) {
            runCatching { svc?.cancelNotification(key) }
        } else {
            runCatching { svc?.snoozeNotification(key, 6L * 60L * 60_000L) }
        }
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    internal fun isSuppressed(key: String, postTime: Long): Boolean {
        synchronized(suppressedPostTimeByKey) {
            val suppressedAt = suppressedPostTimeByKey[key] ?: return false
            if (postTime > suppressedAt) {
                suppressedPostTimeByKey.remove(key)
                return false
            }
            return true
        }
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

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    // Cache decoded notification bitmaps by (key#postTime) so unchanged notifications cause ZERO GC/allocations
    private val smallIconCache = LruCache<String, ImageBitmap>(64)
    private val largeIconCache = LruCache<String, ImageBitmap>(48)
    private val pictureCache = LruCache<String, ImageBitmap>(24)

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationStore.attach(this)
        scheduleSync()
    }

    override fun onListenerDisconnected() {
        NotificationStore.detach()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        syncScope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        scheduleSync()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        scheduleSync()
    }

    fun refreshNow() {
        scheduleSync()
    }

    private fun scheduleSync() {
        syncJob?.cancel()
        syncJob = syncScope.launch {
            syncAllInternal()
        }
    }

    private fun syncAllInternal() {
        val active = runCatching { activeNotifications.orEmpty().toList() }.getOrDefault(emptyList())
        val pm = packageManager

        // 1. Extract live album art from any MediaStyle notification (even ongoing ones)
        val artMap = mutableMapOf<String, ImageBitmap>()
        for (sbn in active) {
            val extras = sbn.notification.extras
            if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
                extractLargeBitmap(sbn.notification, maxDim = 256)?.let { bmp ->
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

        val smallIconMap = mutableMapOf<String, ImageBitmap>()
        val largeIconMap = mutableMapOf<String, ImageBitmap>()
        val pictureMap = mutableMapOf<String, ImageBitmap>()
        val intentMap = mutableMapOf<String, PendingIntent>()
        val pkgMap = mutableMapOf<String, String>()
        val actionMap = mutableMapOf<String, List<Notification.Action>>()

        // 3. Mirror EVERY system & app notification (including ongoing system alerts like USB, Stopwatch, Weather!)
        val mapped = active
            .filter { sbn ->
                if (sbn.packageName == packageName) return@filter false
                if (NotificationStore.isSuppressed(sbn.key, sbn.postTime)) return@filter false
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
                val cacheTag = "${sbn.key}#${sbn.postTime}"
                val smallBmp = smallIconCache.get(cacheTag) ?: extractSmallIconBitmap(sbn.notification)?.asImageBitmap()?.also {
                    smallIconCache.put(cacheTag, it)
                }
                if (smallBmp != null) smallIconMap[sbn.key] = smallBmp

                val largeBmp = largeIconCache.get(cacheTag) ?: extractAvatarBitmap(sbn.notification)?.asImageBitmap()?.also {
                    largeIconCache.put(cacheTag, it)
                }
                if (largeBmp != null) largeIconMap[sbn.key] = largeBmp

                val picBmp = pictureCache.get(cacheTag) ?: extractRichPictureBitmap(sbn.notification)?.asImageBitmap()?.also {
                    pictureCache.put(cacheTag, it)
                }
                if (picBmp != null) pictureMap[sbn.key] = picBmp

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

        NotificationStore.publish(mapped, smallIconMap, largeIconMap, pictureMap, intentMap, pkgMap, actionMap)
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

    /**
     * Extracts sender portrait / group avatar for rich visual context:
     * 1. Notification.getLargeIcon() (Instagram / Messenger / Gmail / YouTube avatars)
     * 2. Latest MessagingStyle sender Person.icon
     * 3. EXTRA_PEOPLE_LIST / EXTRA_MESSAGING_PERSON Person.icon
     */
    @Suppress("DEPRECATION")
    private fun extractAvatarBitmap(notification: Notification): Bitmap? {
        extractLargeBitmap(notification, maxDim = 160)?.let { return it }
        val extras = notification.extras ?: return null

        val rawMsgs = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (!rawMsgs.isNullOrEmpty()) {
            val msgs = Notification.MessagingStyle.Message.getMessagesFromBundleArray(rawMsgs)
            for (m in msgs.asReversed()) {
                val icon = m.senderPerson?.icon ?: continue
                icon.loadBitmapSafely(this, 160)?.let { return it }
            }
        }

        val people = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArrayList(Notification.EXTRA_PEOPLE_LIST, Person::class.java)
        } else {
            extras.getParcelableArrayList(Notification.EXTRA_PEOPLE_LIST)
        }
        people?.firstOrNull { it.icon != null }?.icon?.loadBitmapSafely(this, 160)?.let { return it }

        val messagingPerson = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_MESSAGING_PERSON, Person::class.java)
        } else {
            extras.getParcelable(Notification.EXTRA_MESSAGING_PERSON)
        }
        messagingPerson?.icon?.loadBitmapSafely(this, 160)?.let { return it }

        return null
    }

    /**
     * Extracts attached rich media pictures (BigPictureStyle posts/thumbnails/screenshots
     * or MessagingStyle shared photo attachments) preserving exact aspect ratio.
     */
    @Suppress("DEPRECATION")
    private fun extractRichPictureBitmap(notification: Notification): Bitmap? {
        val extras = notification.extras ?: return null

        // 1. Android 12+ BigPictureStyle Icon
        val picIcon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_PICTURE_ICON, Icon::class.java)
        } else {
            extras.getParcelable(Notification.EXTRA_PICTURE_ICON)
        }
        picIcon?.loadBitmapSafely(this, 640)?.let { return it }

        // 2. Classic BigPictureStyle Bitmap
        val picBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_PICTURE, Bitmap::class.java)
        } else {
            extras.getParcelable(Notification.EXTRA_PICTURE)
        }
        picBitmap?.downscaleSafely(640)?.let { return it }

        // 3. MessagingStyle shared image attachment URI
        val rawMsgs = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (!rawMsgs.isNullOrEmpty()) {
            val msgs = Notification.MessagingStyle.Message.getMessagesFromBundleArray(rawMsgs)
            for (m in msgs.asReversed()) {
                val mime = m.dataMimeType ?: continue
                val uri = m.dataUri ?: continue
                if (mime.startsWith("image/", ignoreCase = true)) {
                    decodeUriBitmapSafely(uri, 640)?.let { return it }
                }
            }
        }
        return null
    }

    private fun decodeUriBitmapSafely(uri: Uri, maxDim: Int): Bitmap? = runCatching {
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)?.downscaleSafely(maxDim)
        }
    }.getOrNull()

    private fun extractLargeBitmap(notification: Notification, maxDim: Int): Bitmap? = runCatching {
        notification.getLargeIcon()?.loadBitmapSafely(this, maxDim)
    }.getOrNull()

    private fun extractSmallIconBitmap(notification: Notification): Bitmap? = runCatching {
        notification.smallIcon?.loadBitmapSafely(this, 64)
    }.getOrNull()

    private fun Icon.loadBitmapSafely(context: Context, maxDim: Int): Bitmap? = runCatching {
        loadDrawable(context)?.toBitmapSafely(maxDim)
    }.getOrNull()

    private fun Bitmap.downscaleSafely(maxDim: Int): Bitmap {
        if (width <= 0 || height <= 0) return this
        val longest = maxOf(width, height)
        if (longest <= maxDim) return this
        val scale = maxDim.toFloat() / longest.toFloat()
        val w = (width * scale).toInt().coerceAtLeast(1)
        val h = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(this, w, h, true)
    }

    private fun Drawable.toBitmapSafely(maxDim: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
            return bitmap.downscaleSafely(maxDim)
        }
        val rawW = intrinsicWidth.takeIf { it > 0 } ?: maxDim
        val rawH = intrinsicHeight.takeIf { it > 0 } ?: maxDim
        val longest = maxOf(rawW, rawH)
        val scale = if (longest > maxDim) maxDim.toFloat() / longest.toFloat() else 1f
        val w = (rawW * scale).toInt().coerceAtLeast(1)
        val h = (rawH * scale).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        setBounds(0, 0, w, h)
        draw(canvas)
        return out
    }
}
