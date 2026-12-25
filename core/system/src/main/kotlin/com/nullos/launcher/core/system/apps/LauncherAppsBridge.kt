package com.nullos.launcher.core.system.apps

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.LruCache
import android.view.View
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nullos.launcher.core.domain.model.AppShortcutItem
import com.nullos.launcher.core.domain.model.ComponentKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class RawInstalledApp(
    val key: ComponentKey,
    val label: String,
    val userHandle: UserHandle,
    val componentName: ComponentName,
    val activityInfo: LauncherActivityInfo,
)

@Singleton
class LauncherAppsBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _installedApps = MutableStateFlow<List<RawInstalledApp>>(emptyList())
    val installedApps: StateFlow<List<RawInstalledApp>> = _installedApps.asStateFlow()

    private val iconCache = LruCache<String, ImageBitmap>(320)
    private val appLookup = mutableMapOf<String, RawInstalledApp>()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageAdded(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refreshApps()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refreshApps()
    }

    init {
        runCatching { launcherApps.registerCallback(callback) }
        refreshApps()
    }

    fun refreshApps() {
        scope.launch {
            val profiles = runCatching { launcherApps.profiles }.getOrDefault(listOf(Process.myUserHandle()))
            val collected = mutableListOf<RawInstalledApp>()
            val ownPkg = context.packageName
            for (profile in profiles) {
                val serial = runCatching { userManager.getSerialNumberForUser(profile) }.getOrDefault(0L)
                val activities = runCatching { launcherApps.getActivityList(null, profile) }.getOrDefault(emptyList())
                for (info in activities) {
                    val comp = info.componentName
                    if (comp.packageName == ownPkg) continue
                    val key = ComponentKey(comp.packageName, comp.className, serial)
                    collected += RawInstalledApp(
                        key = key,
                        label = info.label?.toString()?.trim().orEmpty().ifBlank { comp.packageName },
                        userHandle = profile,
                        componentName = comp,
                        activityInfo = info,
                    )
                }
            }
            val sorted = collected.sortedBy { it.label.lowercase() }
            synchronized(appLookup) {
                appLookup.clear()
                sorted.forEach { appLookup[it.key.stableId] = it }
            }
            _installedApps.value = sorted

            // Pre-warm both component & package icon caches in background for 120Hz zero-stutter scrolling
            for (item in sorted) {
                if (iconCache.get(item.key.stableId) == null) {
                    runCatching {
                        val drawable = item.activityInfo.getBadgedIcon(0)
                        val img = drawable.toSquareBitmap(96).asImageBitmap()
                        iconCache.put(item.key.stableId, img)
                        val pkgKey = "pkg:${item.key.packageName}"
                        if (iconCache.get(pkgKey) == null) {
                            iconCache.put(pkgKey, img)
                        }
                    }
                }
            }
        }
    }

    /** Instant synchronous lookup for zero-jank Compose rendering. */
    fun getCachedIcon(key: ComponentKey): ImageBitmap? = iconCache.get(key.stableId)

    fun getCachedPackageIcon(packageName: String): ImageBitmap? = iconCache.get("pkg:$packageName")

    suspend fun loadIcon(key: ComponentKey): ImageBitmap? {
        iconCache.get(key.stableId)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(key.stableId)?.let { return@withContext it }
            val raw = synchronized(appLookup) { appLookup[key.stableId] } ?: return@withContext null
            val drawable = runCatching { raw.activityInfo.getBadgedIcon(0) }.getOrNull() ?: return@withContext null
            val bmp = drawable.toSquareBitmap(96).asImageBitmap()
            iconCache.put(key.stableId, bmp)
            bmp
        }
    }

    suspend fun loadPackageIcon(packageName: String): ImageBitmap? {
        val cacheKey = "pkg:$packageName"
        iconCache.get(cacheKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(cacheKey)?.let { return@withContext it }
            val drawable = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
                ?: return@withContext null
            val bmp = drawable.toSquareBitmap(96).asImageBitmap()
            iconCache.put(cacheKey, bmp)
            bmp
        }
    }

    /**
     * Launches an app with Android's native icon-origin ClipReveal transition from the exact
     * tapped icon bounds so apps smoothly expand out of their icon (zero abrupt pop-in!).
     */
    fun launchApp(
        key: ComponentKey,
        anchorView: View? = null,
        sourceBounds: Rect? = null,
    ): Boolean {
        val raw = synchronized(appLookup) { appLookup[key.stableId] } ?: return false
        return runCatching {
            val opts = if (anchorView != null && sourceBounds != null && sourceBounds.width() > 0 && sourceBounds.height() > 0) {
                val viewLoc = IntArray(2)
                anchorView.getLocationOnScreen(viewLoc)
                val localLeft = (sourceBounds.left - viewLoc[0]).coerceAtLeast(0)
                val localTop = (sourceBounds.top - viewLoc[1]).coerceAtLeast(0)
                runCatching {
                    ActivityOptions.makeClipRevealAnimation(
                        anchorView,
                        localLeft,
                        localTop,
                        sourceBounds.width(),
                        sourceBounds.height(),
                    ).toBundle()
                }.getOrElse {
                    ActivityOptions.makeScaleUpAnimation(
                        anchorView,
                        localLeft,
                        localTop,
                        sourceBounds.width(),
                        sourceBounds.height(),
                    ).toBundle()
                }
            } else null
            launcherApps.startMainActivity(raw.componentName, raw.userHandle, sourceBounds, opts)
            true
        }.getOrElse {
            runCatching {
                val intent = context.packageManager.getLaunchIntentForPackage(raw.componentName.packageName)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    true
                } else false
            }.getOrDefault(false)
        }
    }

    suspend fun loadAppShortcuts(key: ComponentKey): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        getAppShortcuts(key)
    }

    fun getAppShortcuts(key: ComponentKey): List<AppShortcutItem> {
        val raw = synchronized(appLookup) { appLookup[key.stableId] } ?: return emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(raw.componentName.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, raw.userHandle)
                .orEmpty()
                .take(4)
                .map { s ->
                    AppShortcutItem(
                        id = s.id,
                        packageName = s.`package`,
                        shortLabel = s.shortLabel?.toString().orEmpty().ifBlank { s.id },
                        longLabel = s.longLabel?.toString().orEmpty().ifBlank { s.shortLabel?.toString().orEmpty() },
                    )
                }
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        val user = Process.myUserHandle()
        runCatching {
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, user)
        }
    }

    fun openAppInfo(key: ComponentKey) {
        val raw = synchronized(appLookup) { appLookup[key.stableId] }
        runCatching {
            if (raw != null) {
                launcherApps.startAppDetailsActivity(raw.componentName, raw.userHandle, null, null)
            } else {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", key.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun requestUninstall(key: ComponentKey) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", key.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private fun Drawable.toSquareBitmap(sizePx: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null && bitmap.width == sizePx && bitmap.height == sizePx) {
            return bitmap
        }
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        setBounds(0, 0, sizePx, sizePx)
        draw(canvas)
        return out
    }
}
