package com.nullos.launcher

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import com.nullos.launcher.core.data.prefs.NullPreferencesRepository
import com.nullos.launcher.core.domain.model.AlphabetIndex
import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.AppShortcutItem
import com.nullos.launcher.core.domain.model.BrowserApp
import com.nullos.launcher.core.domain.model.ClockStyle
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.model.ControlCenterState
import com.nullos.launcher.core.domain.model.ControlInlineNotice
import com.nullos.launcher.core.domain.model.GitHubContributions
import com.nullos.launcher.core.domain.model.InlineNotification
import com.nullos.launcher.core.domain.model.MediaState
import com.nullos.launcher.core.domain.model.MusicApp
import com.nullos.launcher.core.domain.model.NullPreferences
import com.nullos.launcher.core.domain.model.PermissionState
import com.nullos.launcher.core.domain.model.WeatherSnapshot
import com.nullos.launcher.core.domain.model.WebSearchPreview
import com.nullos.launcher.core.domain.usecase.BuildAlphabetIndexUseCase
import com.nullos.launcher.core.system.apps.AppCatalogRepository
import com.nullos.launcher.core.system.apps.LauncherAppsBridge
import com.nullos.launcher.core.system.browser.BrowserResolver
import com.nullos.launcher.core.system.browser.WebPreviewRepository
import com.nullos.launcher.core.system.controls.BluetoothTapOutcome
import com.nullos.launcher.core.system.controls.SystemControlBridge
import com.nullos.launcher.core.system.github.GitHubContributionsRepository
import com.nullos.launcher.core.system.media.MediaSessionBridge
import com.nullos.launcher.core.system.notifications.NotificationStore
import com.nullos.launcher.core.system.wallpaper.WallpaperBlurBridge
import com.nullos.launcher.core.system.weather.WeatherRepository
import com.nullos.launcher.feature.home.ActiveSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LauncherRoute {
    LOADING,
    DEFAULT_HOME,
    WELCOME,
    PICK_FAVORITES,
    HOME,
    SETTINGS,
}

@HiltViewModel
class LauncherViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferencesRepository: NullPreferencesRepository,
    private val appCatalogRepository: AppCatalogRepository,
    private val launcherAppsBridge: LauncherAppsBridge,
    private val mediaSessionBridge: MediaSessionBridge,
    private val browserResolver: BrowserResolver,
    private val webPreviewRepository: WebPreviewRepository,
    private val githubRepository: GitHubContributionsRepository,
    private val wallpaperBlurBridge: WallpaperBlurBridge,
    private val systemControlBridge: SystemControlBridge,
    private val weatherRepository: WeatherRepository,
) : ViewModel() {

    private val buildAlphabetIndex = BuildAlphabetIndexUseCase()

    val preferences: StateFlow<NullPreferences?> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allApps: StateFlow<List<AppEntry>> = appCatalogRepository.allApps

    val favorites: StateFlow<List<AppEntry>> = allApps
        .map { apps ->
            apps.filter { it.isFavorite && !it.isHidden }
                .sortedBy { it.favoriteRank }
                .take(NullPreferences.MAX_FAVORITES)
        }
        // Ignore launchCount-only DB mutations so launching an app NEVER recomposes the Home favorites list!
        .distinctUntilChanged { old, new ->
            old.size == new.size && old.indices.all { i ->
                old[i].key.stableId == new[i].key.stableId &&
                    old[i].displayLabel == new[i].displayLabel &&
                    old[i].favoriteRank == new[i].favoriteRank
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hiddenApps: StateFlow<List<AppEntry>> = allApps
        .map { apps -> apps.filter { it.isHidden } }
        .distinctUntilChanged { old, new ->
            old.size == new.size && old.indices.all { i ->
                old[i].key.stableId == new[i].key.stableId && old[i].displayLabel == new[i].displayLabel
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pinnedDockApps: StateFlow<List<AppEntry>> = allApps
        .map { apps -> resolvePinnedDockApps(apps) }
        .distinctUntilChanged { old, new ->
            old.size == new.size && old.indices.all { i ->
                old[i].key.stableId == new[i].key.stableId && old[i].displayLabel == new[i].displayLabel
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val alphabetIndex: StateFlow<AlphabetIndex> = allApps
        .map { apps -> buildAlphabetIndex(apps.filter { !it.isHidden }) }
        // Keep hot across app switches (Eagerly) & ignore launchCount-only updates!
        .distinctUntilChanged { old, new ->
            old.letters == new.letters &&
                old.buckets.size == new.buckets.size &&
                old.buckets.indices.all { bi ->
                    val ob = old.buckets[bi].apps
                    val nb = new.buckets[bi].apps
                    ob.size == nb.size && ob.indices.all { ai ->
                        ob[ai].key.stableId == nb[ai].key.stableId && ob[ai].displayLabel == nb[ai].displayLabel
                    }
                }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            AlphabetIndex(emptyList(), emptyList(), emptyList()),
        )

    val weather: StateFlow<WeatherSnapshot> = weatherRepository.weather
    val mediaState: StateFlow<MediaState> = mediaSessionBridge.mediaState
    val albumArt: StateFlow<ImageBitmap?> = mediaSessionBridge.albumArt
    val blurredWallpaper: StateFlow<ImageBitmap?> = wallpaperBlurBridge.wallpaperBitmap
    val wallpaperPalette: StateFlow<List<Int>> = wallpaperBlurBridge.wallpaperPalette
    val githubContributions: StateFlow<GitHubContributions> = githubRepository.contributions
    val notifications: StateFlow<List<InlineNotification>> = NotificationStore.notifications
    val notificationSmallIcons: StateFlow<Map<String, ImageBitmap>> = NotificationStore.smallIconsByKey
    val notificationLargeIcons: StateFlow<Map<String, ImageBitmap>> = NotificationStore.largeIconsByKey
    val notificationPictures: StateFlow<Map<String, ImageBitmap>> = NotificationStore.picturesByKey
    val controlState: StateFlow<ControlCenterState> = systemControlBridge.controlState
    val controlNotice: StateFlow<ControlInlineNotice?> = systemControlBridge.inlineNotice
    val weLifePackage: String = SystemControlBridge.WELIFE_PACKAGE

    private val _permissionState = MutableStateFlow(systemControlBridge.getPermissionState())
    val permissionState: StateFlow<PermissionState> = _permissionState.asStateFlow()

    private val _browsers = MutableStateFlow<List<BrowserApp>>(emptyList())
    val browsers: StateFlow<List<BrowserApp>> = _browsers.asStateFlow()

    private val _musicApps = MutableStateFlow<List<MusicApp>>(emptyList())
    val musicApps: StateFlow<List<MusicApp>> = _musicApps.asStateFlow()

    private val _routeOverride = MutableStateFlow<LauncherRoute?>(null)
    val routeOverride: StateFlow<LauncherRoute?> = _routeOverride.asStateFlow()

    private val _skippedDefaultHome = MutableStateFlow(false)
    val skippedDefaultHome: StateFlow<Boolean> = _skippedDefaultHome.asStateFlow()

    private val _unlockRippleNonce = MutableStateFlow(0)
    val unlockRippleNonce: StateFlow<Int> = _unlockRippleNonce.asStateFlow()

    private val _homeResetEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val homeResetEvents: SharedFlow<Unit> = _homeResetEvents.asSharedFlow()

    private val _externalSheetRequest = MutableStateFlow(ActiveSheet.NONE)
    val externalSheetRequest: StateFlow<ActiveSheet> = _externalSheetRequest.asStateFlow()

    @Volatile
    private var lastNetworkRefreshMs: Long = 0L

    @Volatile
    private var lastCatalogHash: Int = 0

    init {
        refreshSystemState(fullReload = true)
    }

    fun onHostResumed() {
        // Defer background status sync until Android's 120Hz Home-return transition & status-bar hide settle!
        refreshSystemState(fullReload = false, resumeDeferMs = 550L)
    }

    fun onHomeIntentReceived() {
        val prefs = preferences.value
        if (prefs?.onboardingCompleted == true) {
            if (_routeOverride.value != null) {
                _routeOverride.value = null
            }
            _homeResetEvents.tryEmit(Unit)
        }
    }

    fun refreshSystemState(fullReload: Boolean = false, resumeDeferMs: Long = 0L) {
        systemControlBridge.refreshState(delayMs = resumeDeferMs)
        viewModelScope.launch(Dispatchers.IO) {
            if (resumeDeferMs > 0L) delay(resumeDeferMs)
            _permissionState.value = systemControlBridge.getPermissionState()

            val catalogHash = allApps.value.size
            if (fullReload || _browsers.value.isEmpty() || catalogHash != lastCatalogHash) {
                lastCatalogHash = catalogHash
                _browsers.value = browserResolver.getInstalledBrowsers()
                _musicApps.value = browserResolver.getInstalledMusicApps()
            }

            mediaSessionBridge.refreshActiveSession()
            wallpaperBlurBridge.refreshWallpaper(force = false)

            if (fullReload) {
                NotificationStore.requestRefresh()
            }

            val now = SystemClock.uptimeMillis()
            if (fullReload || now - lastNetworkRefreshMs > 10 * 60_000L) {
                lastNetworkRefreshMs = now
                weatherRepository.refreshIfPermitted()
                val user = preferences.value?.githubUsername ?: NullPreferences.DEFAULT_GITHUB_USER
                githubRepository.refresh(user)
            }
        }
    }

    fun createDefaultHomeIntent(): Intent = systemControlBridge.createDefaultHomeIntent()

    fun continueFromDefaultHome() {
        _skippedDefaultHome.value = true
    }

    fun onWelcomeFinished() {
        val wasOverride = _routeOverride.value == LauncherRoute.WELCOME
        _routeOverride.value = null
        if (!wasOverride) {
            viewModelScope.launch { preferencesRepository.markWelcomePlayed() }
        }
    }

    fun saveFavoritesAndEnterHome(selectedKeys: List<ComponentKey>) {
        viewModelScope.launch {
            appCatalogRepository.setFavorites(selectedKeys)
            preferencesRepository.completeOnboarding()
            _routeOverride.value = null
        }
    }

    fun skipFavoritesAndEnterHome() {
        viewModelScope.launch {
            preferencesRepository.completeOnboarding()
            _routeOverride.value = null
        }
    }

    fun openSettings() {
        _routeOverride.value = LauncherRoute.SETTINGS
    }

    fun closeOverrideToHome() {
        _routeOverride.value = null
    }

    fun openEditFavoritesFromSettings() {
        _routeOverride.value = LauncherRoute.PICK_FAVORITES
    }

    fun replayWelcomeFromSettings() {
        _routeOverride.value = LauncherRoute.WELCOME
    }

    fun openHomeSheetFromSettings(sheet: ActiveSheet) {
        _routeOverride.value = null
        _externalSheetRequest.value = sheet
    }

    fun clearExternalSheetRequest() {
        _externalSheetRequest.value = ActiveSheet.NONE
    }

    fun triggerUnlockRipple() {
        _unlockRippleNonce.update { it + 1 }
    }

    fun previewUnlockRippleFromSettings() {
        _routeOverride.value = null
        _unlockRippleNonce.update { it + 1 }
    }

    fun getCachedIcon(key: ComponentKey): ImageBitmap? = launcherAppsBridge.getCachedIcon(key)
    suspend fun loadIcon(key: ComponentKey): ImageBitmap? = launcherAppsBridge.loadIcon(key)
    fun getCachedPackageIcon(packageName: String): ImageBitmap? = launcherAppsBridge.getCachedPackageIcon(packageName)
    suspend fun loadPackageIcon(packageName: String): ImageBitmap? = launcherAppsBridge.loadPackageIcon(packageName)
    suspend fun fetchWebPreview(query: String): WebSearchPreview = webPreviewRepository.fetchPreview(query)
    suspend fun loadShortcuts(key: ComponentKey): List<AppShortcutItem> = launcherAppsBridge.loadAppShortcuts(key)

    fun openClockApp() = systemControlBridge.openClockApp()
    fun openWeLifeApp() = systemControlBridge.openWeLifeApp()
    fun openGitHubApp() {
        val user = preferences.value?.githubUsername ?: NullPreferences.DEFAULT_GITHUB_USER
        systemControlBridge.openGitHubApp(user)
    }

    fun saveGitHubUsername(raw: String) {
        viewModelScope.launch {
            preferencesRepository.setGitHubUsername(raw)
            val cleaned = raw.trim().removePrefix("@").ifBlank { NullPreferences.DEFAULT_GITHUB_USER }
            githubRepository.refresh(cleaned)
        }
    }

    fun launchApp(key: ComponentKey, anchorView: View? = null, sourceBounds: Rect? = null) {
        if (launcherAppsBridge.launchApp(key, anchorView, sourceBounds)) {
            // Defer Room launch-count write until after the launch transition finishes so Room never triggers
            // a UI-thread recomposition mid-launch!
            viewModelScope.launch(Dispatchers.IO) {
                delay(700L)
                appCatalogRepository.recordLaunch(key)
            }
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) = launcherAppsBridge.launchShortcut(shortcut)

    fun unpinFavorite(key: ComponentKey) {
        viewModelScope.launch { appCatalogRepository.toggleFavorite(key) }
    }

    fun moveFavorite(key: ComponentKey, delta: Int) {
        viewModelScope.launch { appCatalogRepository.moveFavorite(key, delta) }
    }

    fun reorderFavorites(orderedKeys: List<ComponentKey>) {
        viewModelScope.launch { appCatalogRepository.reorderFavorites(orderedKeys) }
    }

    fun unhideApp(key: ComponentKey) {
        viewModelScope.launch { appCatalogRepository.toggleHidden(key) }
    }

    fun openAppInfo(key: ComponentKey) = launcherAppsBridge.openAppInfo(key)
    fun uninstallApp(key: ComponentKey) = launcherAppsBridge.requestUninstall(key)

    fun saveQuote(raw: String) {
        viewModelScope.launch { preferencesRepository.setHomeQuote(raw) }
    }

    fun resetQuote() {
        viewModelScope.launch { preferencesRepository.resetHomeQuote() }
    }

    fun selectClockStyle(style: ClockStyle) {
        viewModelScope.launch { preferencesRepository.setClockStyle(style) }
    }

    fun setUse24HourClock(use24Hour: Boolean) {
        viewModelScope.launch { preferencesRepository.setUse24HourClock(use24Hour) }
    }

    fun setUnlockRippleEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUnlockRippleEnabled(enabled) }
    }

    fun setImmersiveTopSwipeOverride(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setImmersiveTopSwipeOverride(enabled) }
    }

    fun performWebSearch(query: String, browserPackage: String?, saveAlways: Boolean) {
        viewModelScope.launch {
            if (saveAlways) {
                preferencesRepository.setDefaultBrowser(browserPackage)
            }
        }
        if (query.isNotBlank()) {
            browserResolver.openWebSearch(query, browserPackage)
        }
    }

    fun openMusicApp(packageName: String, saveAlways: Boolean) {
        if (saveAlways) {
            viewModelScope.launch { preferencesRepository.setDefaultMusicApp(packageName) }
        }
        browserResolver.openPackage(packageName)
    }

    /**
     * Opens the active media session's app if something is playing, otherwise opens the saved default
     * music app if set. Returns false when no music app is saved yet so UI shows the picker sheet.
     */
    fun openActiveOrDefaultMusicApp(): Boolean {
        val activePkg = mediaState.value.packageName
        if (activePkg.isNotBlank() && (mediaState.value.isPlaying || mediaState.value.title.isNotBlank())) {
            if (browserResolver.openPackage(activePkg)) return true
        }
        val savedPkg = preferences.value?.defaultMusicAppPackage
        if (!savedPkg.isNullOrBlank()) {
            if (browserResolver.openPackage(savedPkg)) return true
        }
        return false
    }

    fun clearControlNotice() = systemControlBridge.clearInlineNotice()

    fun openNotification(key: String, callerContext: Context = appContext) {
        NotificationStore.open(callerContext, key)
    }

    fun triggerNotificationAction(key: String, actionIndex: Int, replyText: String?, callerContext: Context = appContext) {
        NotificationStore.triggerAction(callerContext, key, actionIndex, replyText)
    }

    /**
     * Resolves the 4 top pinned utility dock apps (Camera, AI Gallery, Phone, Messages)
     * across both TECNO HiOS and stock/other Android devices cleanly.
     */
    private fun resolvePinnedDockApps(apps: List<AppEntry>): List<AppEntry> {
        if (apps.isEmpty()) return emptyList()
        val picked = mutableListOf<AppEntry>()
        val used = mutableSetOf<String>()

        fun pickFirst(
            exactPackages: List<String>,
            labelMatches: List<String>,
            pkgSubstrings: List<String>,
            excludeClassSubstrings: List<String> = emptyList(),
        ) {
            fun AppEntry.isAllowed(): Boolean =
                key.stableId !in used &&
                    excludeClassSubstrings.none { key.className.contains(it, ignoreCase = true) }

            val found = exactPackages.firstNotNullOfOrNull { pkg ->
                // Prefer exact package + exact label match first (handles multi-activity packages like Phone + Contacts)
                apps.firstOrNull { app ->
                    app.isAllowed() &&
                        app.key.packageName.equals(pkg, ignoreCase = true) &&
                        labelMatches.any { app.displayLabel.equals(it, ignoreCase = true) }
                } ?: apps.firstOrNull { app ->
                    app.isAllowed() && app.key.packageName.equals(pkg, ignoreCase = true)
                }
            } ?: apps.firstOrNull { app ->
                app.isAllowed() && labelMatches.any { app.displayLabel.equals(it, ignoreCase = true) }
            } ?: apps.firstOrNull { app ->
                app.isAllowed() && labelMatches.any { app.displayLabel.contains(it, ignoreCase = true) }
            } ?: apps.firstOrNull { app ->
                app.isAllowed() && pkgSubstrings.any { app.key.packageName.contains(it, ignoreCase = true) }
            }
            if (found != null) {
                picked += found
                used += found.key.stableId
            }
        }

        // 1. Camera
        pickFirst(
            exactPackages = listOf("com.transsion.camera", "com.android.camera", "com.google.android.GoogleCamera", "com.sec.android.app.camera"),
            labelMatches = listOf("Camera"),
            pkgSubstrings = listOf(".camera"),
        )
        // 2. AI Gallery / Gallery / Photos
        pickFirst(
            exactPackages = listOf("com.gallery20", "com.transsion.gallery", "com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery"),
            labelMatches = listOf("AI Gallery", "Gallery", "Photos"),
            pkgSubstrings = listOf("gallery", "photos"),
        )
        // 3. Phone / Dialer (explicitly exclude Contacts activity in shared caller packages!)
        pickFirst(
            exactPackages = listOf("com.sh.smart.caller", "com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer"),
            labelMatches = listOf("Phone", "Dialer"),
            pkgSubstrings = listOf("caller", "dialer"),
            excludeClassSubstrings = listOf("contact"),
        )
        // 4. Messages
        pickFirst(
            exactPackages = listOf("com.transsion.smartmessage", "com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging"),
            labelMatches = listOf("Messages", "Messaging"),
            pkgSubstrings = listOf("smartmessage", "messaging", ".mms"),
        )

        return picked
    }

    fun dismissNotification(key: String) = NotificationStore.dismiss(key)
    fun forceCloseNotification(key: String, packageName: String) {
        NotificationStore.forceDismiss(key)
        viewModelScope.launch(Dispatchers.IO) {
            systemControlBridge.forceCloseApp(packageName)
            delay(250L)
            NotificationStore.requestRefresh()
        }
    }
    fun clearAllNotifications() = NotificationStore.clearAll()

    fun setBrightness(fraction: Float) = systemControlBridge.setBrightness(fraction)
    fun toggleAutoBrightness() = systemControlBridge.toggleAutoBrightness()
    fun setVolume(fraction: Float) = systemControlBridge.setMediaVolume(fraction)
    fun toggleFlashlight() = systemControlBridge.toggleFlashlight()
    fun toggleDnd() = systemControlBridge.toggleDnd()
    fun toggleSound() = systemControlBridge.toggleSoundMode()
    fun toggleFocus() = systemControlBridge.toggleFocusMode()
    fun toggleAutoRotate() = systemControlBridge.toggleAutoRotate()
    fun toggleWifi() = systemControlBridge.toggleWifi()
    fun openWifiSettings() = systemControlBridge.openWifiSettings()
    fun tryToggleBluetoothDirectly(): BluetoothTapOutcome = systemControlBridge.tryToggleBluetoothDirectly()
    fun onBluetoothEnabledStartScan() {
        systemControlBridge.refreshState()
        systemControlBridge.startBluetoothScan()
    }
    fun openBluetoothSettings() = systemControlBridge.openBluetoothSettings()
    fun toggleMobileData(): Boolean = systemControlBridge.toggleMobileData()
    fun openMobileDataMoreSettings() = systemControlBridge.openMobileDataMoreSettings()
    fun toggleBatterySaver() = systemControlBridge.toggleBatterySaver()
    fun openBatterySaverSettings() = systemControlBridge.openBatterySaverSettings()
    fun toggleAirplaneMode() = systemControlBridge.toggleAirplaneMode()
    fun openAirplaneModeSettings() = systemControlBridge.openAirplaneModeSettings()
    fun toggleHotspot() = systemControlBridge.toggleHotspot()
    fun openHotspotSettings() = systemControlBridge.openHotspotSettings()
    fun openSoundSettings() = systemControlBridge.openSoundSettings()
    fun openFocusSettings() = systemControlBridge.openFocusSettings()
    fun openDisplaySettings() = systemControlBridge.openDisplaySettings()
    fun openScreenRecorderSettings() = systemControlBridge.openScreenRecorderSettings()
    fun openQrScannerFallback() = systemControlBridge.openQrScannerFallback()
    fun openCameraApp() = systemControlBridge.openCameraApp()
    fun openCastSettings() = systemControlBridge.openCastSettings()
    fun toggleLocation() = systemControlBridge.toggleLocation()
    fun openLocationSettings() = systemControlBridge.openLocationSettings()
    fun openSystemSettings() = systemControlBridge.openSystemSettings()
    fun openWeLifeAppInfo() = systemControlBridge.openWeLifeAppInfo()
    fun openNotificationListenerSettings() = systemControlBridge.openNotificationListenerSettings()
    fun openDndSettings() = systemControlBridge.openDndSettings()
    fun openWriteSettingsPermission() = systemControlBridge.openWriteSettingsPermission()
    fun openWallpaperBlurPermission() = systemControlBridge.openWallpaperBlurPermission()
    fun openUsageAccessSettings() = systemControlBridge.openUsageAccessSettings()
    fun requestOrOpenShizuku() = systemControlBridge.requestOrOpenShizuku()

    fun togglePlayPause() = mediaSessionBridge.togglePlayPause()
    fun skipPrev() = mediaSessionBridge.skipPrevious()
    fun skipNext() = mediaSessionBridge.skipNext()
}
