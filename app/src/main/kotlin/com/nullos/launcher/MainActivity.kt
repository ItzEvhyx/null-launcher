package com.nullos.launcher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                viewModel.triggerUnlockRipple()
            }
        }
    }

    private fun applyImmersiveStatusBar(hideSystemStatusBar: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideSystemStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    /**
     * Real Android 12+ SurfaceFlinger GPU blur behind the transparent launcher window.
     * Blurs the live wallpaper directly behind Control Center, Notifications, Search, Wave Scrubber & Dropdowns!
     */
    private fun applyWallpaperBlur(blur: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val radius = if (blur) 72 else 0
                if (blur) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
                val lp = window.attributes
                if (lp.blurBehindRadius != radius) {
                    lp.blurBehindRadius = radius
                    window.attributes = lp
                }
                window.setBackgroundBlurRadius(radius)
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
                viewModel.openQrScanner()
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

        // Render top status strip flush inside the top cutout band & request highest (120Hz) display refresh rate
        runCatching {
            val lp = window.attributes
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            val bestMode = display?.supportedModes?.maxByOrNull { it.refreshRate }
            if (bestMode != null) {
                lp.preferredDisplayModeId = bestMode.modeId
            }
            window.attributes = lp
        }

        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        setContent {
            NullTheme {
                NullLauncherRoot(
                    viewModel = viewModel,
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
    onRequestDefaultHome: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestPhoneStatePermission: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onImmersiveStatusBarChanged: (Boolean) -> Unit,
    onOverlayBlurChanged: (Boolean) -> Unit,
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val alphabetIndex by viewModel.alphabetIndex.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val albumArt by viewModel.albumArt.collectAsStateWithLifecycle()
    val blurredWallpaper by viewModel.blurredWallpaper.collectAsStateWithLifecycle()
    val wallpaperPalette by viewModel.wallpaperPalette.collectAsStateWithLifecycle()
    val githubContributions by viewModel.githubContributions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val notificationSmallIcons by viewModel.notificationSmallIcons.collectAsStateWithLifecycle()
    val controlState by viewModel.controlState.collectAsStateWithLifecycle()
    val permissionState by viewModel.permissionState.collectAsStateWithLifecycle()
    val browsers by viewModel.browsers.collectAsStateWithLifecycle()
    val routeOverride by viewModel.routeOverride.collectAsStateWithLifecycle()
    val skippedDefaultHome by viewModel.skippedDefaultHome.collectAsStateWithLifecycle()
    val unlockRippleNonce by viewModel.unlockRippleNonce.collectAsStateWithLifecycle()
    val homeResetNonce by viewModel.homeResetNonce.collectAsStateWithLifecycle()
    val externalSheetRequest by viewModel.externalSheetRequest.collectAsStateWithLifecycle()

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
                NullSettingsScreen(
                    preferences = activePrefs,
                    favoriteCount = favorites.size,
                    hiddenApps = hiddenApps,
                    permissionState = permissionState,
                    defaultBrowserLabel = defaultBrowserLabel,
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
                        alphabetIndex = alphabetIndex,
                        weather = weather,
                        mediaState = mediaState,
                        albumArt = albumArt,
                        blurredWallpaper = blurredWallpaper,
                        wallpaperPalette = wallpaperPalette,
                        githubContributions = githubContributions,
                        notifications = notifications,
                        notificationSmallIcons = notificationSmallIcons,
                        controlState = controlState,
                        permissionState = permissionState,
                        browsers = browsers,
                        weLifePackage = viewModel.weLifePackage,
                        unlockRippleNonce = unlockRippleNonce,
                        homeResetNonce = homeResetNonce,
                        externalSheetRequest = externalSheetRequest,
                    ),
                    actions = NullHomeActions(
                        onClearExternalSheetRequest = viewModel::clearExternalSheetRequest,
                        onOverlayBlurChanged = onOverlayBlurChanged,
                        getCachedIcon = viewModel::getCachedIcon,
                        loadIcon = viewModel::loadIcon,
                        getCachedPackageIcon = viewModel::getCachedPackageIcon,
                        loadPackageIcon = viewModel::loadPackageIcon,
                        fetchWebPreview = viewModel::fetchWebPreview,
                        getShortcuts = viewModel::getShortcuts,
                        onOpenClockApp = viewModel::openClockApp,
                        onOpenGitHubApp = viewModel::openGitHubApp,
                        onSaveGitHubUsername = viewModel::saveGitHubUsername,
                        onOpenWeLife = viewModel::openWeLifeApp,
                        onLaunchApp = viewModel::launchApp,
                        onLaunchShortcut = viewModel::launchShortcut,
                        onUnpinFavorite = viewModel::unpinFavorite,
                        onMoveFavorite = viewModel::moveFavorite,
                        onOpenAppInfo = viewModel::openAppInfo,
                        onUninstallApp = viewModel::uninstallApp,
                        onSaveQuote = viewModel::saveQuote,
                        onResetQuote = viewModel::resetQuote,
                        onSelectClockStyle = viewModel::selectClockStyle,
                        onWebSearch = viewModel::performWebSearch,
                        onOpenNullSettings = viewModel::openSettings,
                        onOpenNotification = viewModel::openNotification,
                        onTriggerNotificationAction = viewModel::triggerNotificationAction,
                        onDismissNotification = viewModel::dismissNotification,
                        onClearAllNotifications = viewModel::clearAllNotifications,
                        controlActions = ControlCenterActions(
                            onSetBrightness = viewModel::setBrightness,
                            onSetVolume = viewModel::setVolume,
                            onToggleFlashlight = viewModel::toggleFlashlight,
                            onToggleDnd = viewModel::toggleDnd,
                            onToggleSound = viewModel::toggleSound,
                            onToggleFocus = viewModel::toggleFocus,
                            onToggleAutoRotate = viewModel::toggleAutoRotate,
                            onOpenWifi = viewModel::openWifi,
                            onOpenBluetooth = viewModel::openBluetooth,
                            onOpenMobileDataPanel = viewModel::openMobileDataPanel,
                            onOpenMobileDataMoreSettings = viewModel::openMobileDataMoreSettings,
                            onRequestPhoneStatePermission = onRequestPhoneStatePermission,
                            onOpenBatterySaver = viewModel::openBatterySaver,
                            onOpenAirplaneMode = viewModel::openAirplaneMode,
                            onOpenHotspot = viewModel::openHotspot,
                            onOpenScreenRecorder = viewModel::openScreenRecorder,
                            onOpenQrScanner = onOpenQrScanner,
                            onOpenCast = viewModel::openCast,
                            onOpenLocation = viewModel::openLocationSettings,
                            onOpenNullSettings = viewModel::openSettings,
                            onOpenSystemSettings = viewModel::openSystemSettings,
                            onOpenWeLife = viewModel::openWeLifeApp,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSkipPrev = viewModel::skipPrev,
                            onSkipNext = viewModel::skipNext,
                        ),
                        onGrantNotificationAccess = viewModel::openNotificationListenerSettings,
                        onGrantLocation = onRequestLocationPermission,
                        onGrantWriteSettings = viewModel::openWriteSettingsPermission,
                        onGrantWallpaperBlur = viewModel::openWallpaperBlurPermission,
                    ),
                )
            }
        }
    }
}
