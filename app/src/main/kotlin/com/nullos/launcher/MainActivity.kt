package com.nullos.launcher

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.nullos.launcher.core.system.controls.BluetoothTapOutcome
import com.nullos.launcher.core.system.controls.NullScreenRecordService
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullTheme
import com.nullos.launcher.feature.home.ActiveSheet
import com.nullos.launcher.feature.home.ControlCenterActions
import com.nullos.launcher.feature.home.NullHomeActions
import com.nullos.launcher.feature.home.NullHomeScreen
import com.nullos.launcher.feature.home.NullHomeUiState
import com.nullos.launcher.feature.onboarding.DefaultHomeStepScreen
import com.nullos.launcher.feature.onboarding.PickFavoritesScreen
import com.nullos.launcher.feature.onboarding.StillBreathWelcomeScreen
import com.nullos.launcher.feature.settings.NullSettingsScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val defaultHomeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshSystemState()
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshSystemState()
    }

    private val phoneStatePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshSystemState()
    }

    private val bluetoothEnableLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onBluetoothEnabledStartScan()
        } else {
            viewModel.refreshSystemState()
        }
    }

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val connectGranted = grants[Manifest.permission.BLUETOOTH_CONNECT] == true ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (connectGranted) {
            toggleBluetoothDirectlyOrPrompt()
        }
    }

    private val screenRecordCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ContextCompat.startForegroundService(
                this,
                NullScreenRecordService.createStartIntent(this, result.resultCode, data),
            )
        }
    }

    private val postNotifForRecordLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        launchScreenRecordCapturePrompt()
    }

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                viewModel.triggerUnlockRipple()
            }
        }
    }

    private var currentStatusBarHidden: Boolean? = null
    private val systemStatusBarAnimating = MutableStateFlow(false)

    private fun applyImmersiveStatusBar(hideSystemStatusBar: Boolean) {
        if (currentStatusBarHidden == hideSystemStatusBar) return
        currentStatusBarHidden = hideSystemStatusBar
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideSystemStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    private var currentWindowBlurApplied: Boolean = false

    /**
     * Single-pass Android 12+ SurfaceFlinger GPU blur behind the transparent launcher window.
     * Batches FLAG_BLUR_BEHIND + blurBehindRadius into ONE atomic window.attributes update
     * (avoiding 3 back-to-back synchronous WindowManager relayouts and double blur passes!).
     */
    private fun applyWallpaperBlur(blur: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (currentWindowBlurApplied == blur) return
        currentWindowBlurApplied = blur
        runCatching {
            val radius = if (blur) 36 else 0
            val lp = window.attributes
            val nextFlags = if (blur) {
                lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            } else {
                lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            }
            if (lp.flags != nextFlags || lp.blurBehindRadius != radius) {
                lp.flags = nextFlags
                lp.blurBehindRadius = radius
                window.attributes = lp
            }
        }
    }

    private fun launchBuiltInQrScanner() {
        val options = GmsBarcodeScannerOptions.Builder()
            .enableAutoZoom()
            .build()
        val scanner = GmsBarcodeScanning.getClient(this, options)
        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val raw = barcode.rawValue?.trim().orEmpty()
                if (raw.isEmpty()) return@addOnSuccessListener
                if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
                    val urlIntent = Intent(Intent.ACTION_VIEW, Uri.parse(raw)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { startActivity(urlIntent) }
                } else {
                    val cm = getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("QR Scan", raw))
                    Toast.makeText(this, "Copied: $raw", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                // Fallback to system Camera if Play Services scanner module is unavailable
                viewModel.openQrScannerFallback()
            }
    }

    private fun toggleBluetoothDirectlyOrPrompt() {
        // 1. Try Shizuku / direct BluetoothAdapter toggle first (NEVER opens Settings on tap!)
        when (viewModel.tryToggleBluetoothDirectly()) {
            BluetoothTapOutcome.HANDLED_DIRECTLY,
            BluetoothTapOutcome.BLOCKED_DISABLE_NEEDS_SHIZUKU -> return
            BluetoothTapOutcome.NEEDS_PERMISSION_OR_ENABLE_DIALOG -> Unit
        }

        // 2. Request BLUETOOTH_CONNECT + BLUETOOTH_SCAN runtime permissions once so we can enable + scan in-place
        val hasConnect = ContextCompat.checkSelfPermission(
            this, Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasConnect) {
            bluetoothPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                )
            )
            return
        }

        // 3. Lightweight native OS "Turn on Bluetooth?" popup right over Control Center (NOT full Settings!) + starts scanning!
        runCatching {
            bluetoothEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }

    private fun toggleNativeScreenRecorder() {
        if (viewModel.controlState.value.screenRecording) {
            startService(NullScreenRecordService.createStopIntent(this))
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            postNotifForRecordLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        launchScreenRecordCapturePrompt()
    }

    private fun launchScreenRecordCapturePrompt() {
        runCatching {
            val mpm = getSystemService(MediaProjectionManager::class.java)
            screenRecordCaptureLauncher.launch(mpm.createScreenCaptureIntent())
        }.onFailure {
            viewModel.openScreenRecorderSettings()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        // Render top status strip flush inside the top cutout band.
        // Do NOT hard-pin preferredDisplayModeId: on LTPO 120Hz panels, pinning modeId causes
        // repeated 60Hz <-> 120Hz hardware modesets when exiting apps or entering Recents,
        // stalling SurfaceFlinger DequeueBuffer by 20-30ms/frame! Let native frameRateBoostOnTouch handle 120Hz.
        runCatching {
            val lp = window.attributes
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            window.attributes = lp
        }

        // Android 14+ (API 34+): SurfaceFlinger GPU scale+fade entrance (0 Compose frames, 0 BufferQueue stalls!)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                overrideActivityTransition(
                    OVERRIDE_TRANSITION_OPEN,
                    com.nullos.launcher.core.system.R.anim.null_home_enter,
                    0,
                )
            }
        }

        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        // Hide custom top strip ONLY while Android's system status bar is visibly animating out on app exit
        // (eliminates overlapping double-clock without firing per-frame Compose updates!).
        ViewCompat.setWindowInsetsAnimationCallback(
            window.decorView,
            object : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                override fun onStart(
                    animation: WindowInsetsAnimationCompat,
                    bounds: WindowInsetsAnimationCompat.BoundsCompat,
                ): WindowInsetsAnimationCompat.BoundsCompat {
                    if (animation.typeMask and WindowInsetsCompat.Type.statusBars() != 0) {
                        systemStatusBarAnimating.value = true
                    }
                    return bounds
                }

                override fun onProgress(
                    insets: WindowInsetsCompat,
                    runningAnimations: MutableList<WindowInsetsAnimationCompat>,
                ): WindowInsetsCompat = insets

                override fun onEnd(animation: WindowInsetsAnimationCompat) {
                    if (animation.typeMask and WindowInsetsCompat.Type.statusBars() != 0) {
                        systemStatusBarAnimating.value = false
                    }
                }
            },
        )

        setContent {
            NullTheme {
                NullLauncherRoot(
                    viewModel = viewModel,
                    systemStatusBarAnimatingFlow = systemStatusBarAnimating,
                    onRequestDefaultHome = {
                        defaultHomeLauncher.launch(viewModel.createDefaultHomeIntent())
                    },
                    onRequestLocationPermission = {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    onRequestPhoneStatePermission = {
                        phoneStatePermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_PHONE_STATE,
                                Manifest.permission.READ_PHONE_NUMBERS,
                            )
                        )
                    },
                    onOpenQrScanner = ::launchBuiltInQrScanner,
                    onToggleBluetooth = ::toggleBluetoothDirectlyOrPrompt,
                    onToggleScreenRecorder = ::toggleNativeScreenRecorder,
                    onOpenNotification = { key -> viewModel.openNotification(key, this@MainActivity) },
                    onTriggerNotificationAction = { key, idx, reply ->
                        viewModel.triggerNotificationAction(key, idx, reply, this@MainActivity)
                    },
                    onImmersiveStatusBarChanged = ::applyImmersiveStatusBar,
                    onOverlayBlurChanged = ::applyWallpaperBlur,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onHostResumed()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.onHomeIntentReceived()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(unlockReceiver) }
        super.onDestroy()
    }
}

@Composable
private fun NullLauncherRoot(
    viewModel: LauncherViewModel,
    systemStatusBarAnimatingFlow: MutableStateFlow<Boolean>,
    onRequestDefaultHome: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestPhoneStatePermission: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleScreenRecorder: () -> Unit,
    onOpenNotification: (String) -> Unit,
    onTriggerNotificationAction: (String, Int, String?) -> Unit,
    onImmersiveStatusBarChanged: (Boolean) -> Unit,
    onOverlayBlurChanged: (Boolean) -> Unit,
) {
    // Keep launcher-lifetime StateFlows attached across ON_STOP <-> ON_START (collectAsState) so
    // swiping up from an app NEVER cancels & respawns 25 coroutine collectors on the resume frame!
    val prefs by viewModel.preferences.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val pinnedDockApps by viewModel.pinnedDockApps.collectAsState()
    val hiddenApps by viewModel.hiddenApps.collectAsState()
    val alphabetIndex by viewModel.alphabetIndex.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val mediaState by viewModel.mediaState.collectAsState()
    val albumArt by viewModel.albumArt.collectAsState()
    val blurredWallpaper by viewModel.blurredWallpaper.collectAsState()
    val wallpaperPalette by viewModel.wallpaperPalette.collectAsState()
    val githubContributions by viewModel.githubContributions.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val notificationSmallIcons by viewModel.notificationSmallIcons.collectAsState()
    val notificationLargeIcons by viewModel.notificationLargeIcons.collectAsState()
    val notificationPictures by viewModel.notificationPictures.collectAsState()
    val controlState by viewModel.controlState.collectAsState()
    val controlNotice by viewModel.controlNotice.collectAsState()
    val permissionState by viewModel.permissionState.collectAsState()
    val browsers by viewModel.browsers.collectAsState()
    val musicApps by viewModel.musicApps.collectAsState()
    val routeOverride by viewModel.routeOverride.collectAsState()
    val skippedDefaultHome by viewModel.skippedDefaultHome.collectAsState()
    val unlockRippleNonce by viewModel.unlockRippleNonce.collectAsState()
    val externalSheetRequest by viewModel.externalSheetRequest.collectAsState()
    val systemStatusBarAnimating by systemStatusBarAnimatingFlow.collectAsState()

    // Memoize all 45+ Home callbacks ONCE so recompositions NEVER invalidate Compose skipping!
    val homeActions = remember(
        viewModel,
        onOverlayBlurChanged,
        onToggleBluetooth,
        onRequestPhoneStatePermission,
        onToggleScreenRecorder,
        onOpenQrScanner,
        onOpenNotification,
        onTriggerNotificationAction,
        onRequestLocationPermission,
    ) {
        NullHomeActions(
            onClearExternalSheetRequest = viewModel::clearExternalSheetRequest,
            onOverlayBlurChanged = onOverlayBlurChanged,
            getCachedIcon = viewModel::getCachedIcon,
            loadIcon = viewModel::loadIcon,
            getCachedPackageIcon = viewModel::getCachedPackageIcon,
            loadPackageIcon = viewModel::loadPackageIcon,
            fetchWebPreview = viewModel::fetchWebPreview,
            loadShortcuts = viewModel::loadShortcuts,
            onOpenClockApp = viewModel::openClockApp,
            onOpenGitHubApp = viewModel::openGitHubApp,
            onSaveGitHubUsername = viewModel::saveGitHubUsername,
            onOpenWeLife = viewModel::openWeLifeApp,
            onLaunchApp = viewModel::launchApp,
            onLaunchShortcut = viewModel::launchShortcut,
            onUnpinFavorite = viewModel::unpinFavorite,
            onMoveFavorite = viewModel::moveFavorite,
            onReorderFavorites = viewModel::reorderFavorites,
            onOpenAppInfo = viewModel::openAppInfo,
            onUninstallApp = viewModel::uninstallApp,
            onSaveQuote = viewModel::saveQuote,
            onResetQuote = viewModel::resetQuote,
            onSelectClockStyle = viewModel::selectClockStyle,
            onWebSearch = viewModel::performWebSearch,
            onOpenMusicApp = viewModel::openMusicApp,
            onOpenActiveOrDefaultMusicApp = viewModel::openActiveOrDefaultMusicApp,
            onDismissControlNotice = viewModel::clearControlNotice,
            onOpenNullSettings = viewModel::openSettings,
            onOpenNotification = onOpenNotification,
            onTriggerNotificationAction = onTriggerNotificationAction,
            onDismissNotification = viewModel::dismissNotification,
            onForceCloseNotification = viewModel::forceCloseNotification,
            onClearAllNotifications = viewModel::clearAllNotifications,
            controlActions = ControlCenterActions(
                onSetBrightness = viewModel::setBrightness,
                onToggleAutoBrightness = viewModel::toggleAutoBrightness,
                onSetVolume = viewModel::setVolume,
                onToggleFlashlight = viewModel::toggleFlashlight,
                onToggleDnd = viewModel::toggleDnd,
                onToggleSound = viewModel::toggleSound,
                onHoldSound = viewModel::openSoundSettings,
                onToggleFocus = viewModel::toggleFocus,
                onHoldFocus = viewModel::openFocusSettings,
                onToggleAutoRotate = viewModel::toggleAutoRotate,
                onHoldAutoRotate = viewModel::openDisplaySettings,
                onToggleWifi = viewModel::toggleWifi,
                onHoldWifi = viewModel::openWifiSettings,
                onToggleBluetooth = onToggleBluetooth,
                onHoldBluetooth = viewModel::openBluetoothSettings,
                onToggleMobileData = viewModel::toggleMobileData,
                onHoldMobileData = viewModel::openMobileDataMoreSettings,
                onGrantUsageAccess = viewModel::openUsageAccessSettings,
                onRequestPhoneStatePermission = onRequestPhoneStatePermission,
                onToggleBatterySaver = viewModel::toggleBatterySaver,
                onHoldBatterySaver = viewModel::openBatterySaverSettings,
                onToggleAirplaneMode = viewModel::toggleAirplaneMode,
                onHoldAirplaneMode = viewModel::openAirplaneModeSettings,
                onToggleHotspot = viewModel::toggleHotspot,
                onHoldHotspot = viewModel::openHotspotSettings,
                onToggleScreenRecorder = onToggleScreenRecorder,
                onHoldScreenRecorder = viewModel::openScreenRecorderSettings,
                onOpenQrScanner = onOpenQrScanner,
                onHoldQrScanner = viewModel::openCameraApp,
                onOpenCast = viewModel::openCastSettings,
                onToggleLocation = viewModel::toggleLocation,
                onHoldLocation = viewModel::openLocationSettings,
                onOpenNullSettings = viewModel::openSettings,
                onOpenSystemSettings = viewModel::openSystemSettings,
                onOpenWeLife = viewModel::openWeLifeApp,
                onHoldWeLife = viewModel::openWeLifeAppInfo,
                onTapMusicPlayer = { viewModel.openActiveOrDefaultMusicApp() },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSkipPrev = viewModel::skipPrev,
                onSkipNext = viewModel::skipNext,
            ),
            onGrantNotificationAccess = viewModel::openNotificationListenerSettings,
            onGrantLocation = onRequestLocationPermission,
            onGrantWriteSettings = viewModel::openWriteSettingsPermission,
            onGrantWallpaperBlur = viewModel::openWallpaperBlurPermission,
            onGrantDndAccess = viewModel::openDndSettings,
            onGrantUsageAccess = viewModel::openUsageAccessSettings,
            onGrantShizukuAccess = viewModel::requestOrOpenShizuku,
        )
    }

    val effectiveRoute = when {
        prefs == null -> LauncherRoute.LOADING
        routeOverride != null -> routeOverride!!
        !prefs!!.onboardingCompleted -> when {
            !permissionState.isDefaultHome && !skippedDefaultHome -> LauncherRoute.DEFAULT_HOME
            !prefs!!.welcomePlayed -> LauncherRoute.WELCOME
            else -> LauncherRoute.PICK_FAVORITES
        }
        else -> LauncherRoute.HOME
    }

    val hideSystemStatusBar = effectiveRoute == LauncherRoute.HOME && (prefs?.immersiveTopSwipeOverride == true)
    LaunchedEffect(hideSystemStatusBar) {
        onImmersiveStatusBarChanged(hideSystemStatusBar)
    }

    BackHandler(enabled = effectiveRoute != LauncherRoute.DEFAULT_HOME) {
        when (effectiveRoute) {
            LauncherRoute.SETTINGS,
            LauncherRoute.WELCOME,
            LauncherRoute.PICK_FAVORITES -> {
                if (prefs?.onboardingCompleted == true) {
                    viewModel.closeOverrideToHome()
                }
            }
            LauncherRoute.HOME,
            LauncherRoute.LOADING,
            LauncherRoute.DEFAULT_HOME -> Unit
        }
    }

    AnimatedContent(
        targetState = effectiveRoute,
        transitionSpec = {
            fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(130))
        },
        label = "launcherRoute",
    ) { route ->
        when (route) {
            LauncherRoute.LOADING -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NullColors.Obsidian950),
                )
            }

            LauncherRoute.DEFAULT_HOME -> {
                DefaultHomeStepScreen(
                    isAlreadyDefault = permissionState.isDefaultHome,
                    onRequestDefaultHome = onRequestDefaultHome,
                    onContinue = viewModel::continueFromDefaultHome,
                )
            }

            LauncherRoute.WELCOME -> {
                StillBreathWelcomeScreen(
                    onFinished = viewModel::onWelcomeFinished,
                )
            }

            LauncherRoute.PICK_FAVORITES -> {
                PickFavoritesScreen(
                    allApps = allApps,
                    initialSelectedKeys = favorites.map { it.key },
                    getCachedIcon = viewModel::getCachedIcon,
                    loadIcon = viewModel::loadIcon,
                    onConfirmSelection = viewModel::saveFavoritesAndEnterHome,
                    onSkip = viewModel::skipFavoritesAndEnterHome,
                )
            }

            LauncherRoute.SETTINGS -> {
                val activePrefs = prefs ?: return@AnimatedContent
                val defaultBrowserLabel = browsers
                    .firstOrNull { it.packageName == activePrefs.defaultBrowserPackage }
                    ?.label
                val defaultMusicAppLabel = musicApps
                    .firstOrNull { it.packageName == activePrefs.defaultMusicAppPackage }
                    ?.label
                    ?: allApps.firstOrNull { it.key.packageName == activePrefs.defaultMusicAppPackage }?.displayLabel
                NullSettingsScreen(
                    preferences = activePrefs,
                    favoriteCount = favorites.size,
                    hiddenApps = hiddenApps,
                    permissionState = permissionState,
                    defaultBrowserLabel = defaultBrowserLabel,
                    defaultMusicAppLabel = defaultMusicAppLabel,
                    onBack = viewModel::closeOverrideToHome,
                    onEditFavorites = viewModel::openEditFavoritesFromSettings,
                    onOpenClockStyles = { viewModel.openHomeSheetFromSettings(ActiveSheet.CLOCK_STYLES) },
                    onToggleUse24HourClock = viewModel::setUse24HourClock,
                    onOpenGitHubSettings = { viewModel.openHomeSheetFromSettings(ActiveSheet.EDIT_GITHUB) },
                    onOpenEditQuote = { viewModel.openHomeSheetFromSettings(ActiveSheet.EDIT_QUOTE) },
                    onToggleUnlockRipple = viewModel::setUnlockRippleEnabled,
                    onTestUnlockRipple = viewModel::previewUnlockRippleFromSettings,
                    onToggleImmersiveTopSwipe = viewModel::setImmersiveTopSwipeOverride,
                    onOpenBrowserPicker = { viewModel.openHomeSheetFromSettings(ActiveSheet.BROWSER_PICKER) },
                    onOpenMusicPicker = { viewModel.openHomeSheetFromSettings(ActiveSheet.MUSIC_APP_PICKER) },
                    onReplayWelcome = viewModel::replayWelcomeFromSettings,
                    onOpenPermissions = { viewModel.openHomeSheetFromSettings(ActiveSheet.PERMISSIONS) },
                    onUnhideApp = viewModel::unhideApp,
                )
            }

            LauncherRoute.HOME -> {
                val activePrefs = prefs ?: return@AnimatedContent
                NullHomeScreen(
                    state = NullHomeUiState(
                        preferences = activePrefs,
                        allApps = allApps,
                        favorites = favorites,
                        pinnedDockApps = pinnedDockApps,
                        alphabetIndex = alphabetIndex,
                        weather = weather,
                        mediaState = mediaState,
                        albumArt = albumArt,
                        blurredWallpaper = blurredWallpaper,
                        wallpaperPalette = wallpaperPalette,
                        githubContributions = githubContributions,
                        notifications = notifications,
                        notificationSmallIcons = notificationSmallIcons,
                        notificationLargeIcons = notificationLargeIcons,
                        notificationPictures = notificationPictures,
                        controlState = controlState,
                        controlNotice = controlNotice,
                        permissionState = permissionState,
                        browsers = browsers,
                        musicApps = musicApps,
                        weLifePackage = viewModel.weLifePackage,
                        unlockRippleNonce = unlockRippleNonce,
                        systemStatusBarAnimating = systemStatusBarAnimating,
                        externalSheetRequest = externalSheetRequest,
                    ),
                    homeResetEvents = viewModel.homeResetEvents,
                    actions = homeActions,
                )
            }
        }
    }
}
