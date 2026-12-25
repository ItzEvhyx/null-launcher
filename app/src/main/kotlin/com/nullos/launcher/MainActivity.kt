package com.nullos.launcher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullTheme
import com.nullos.launcher.feature.home.ActiveSheet
import com.nullos.launcher.feature.home.NullHomeScreen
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

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                viewModel.triggerUnlockRipple()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Transparent edge-to-edge host rendering live over the user's own Android wallpaper
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)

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
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val alphabetIndex by viewModel.alphabetIndex.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val albumArt by viewModel.albumArt.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val controlState by viewModel.controlState.collectAsStateWithLifecycle()
    val permissionState by viewModel.permissionState.collectAsStateWithLifecycle()
    val browsers by viewModel.browsers.collectAsStateWithLifecycle()
    val routeOverride by viewModel.routeOverride.collectAsStateWithLifecycle()
    val skippedDefaultHome by viewModel.skippedDefaultHome.collectAsStateWithLifecycle()
    val unlockRippleNonce by viewModel.unlockRippleNonce.collectAsStateWithLifecycle()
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

    when (effectiveRoute) {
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
                loadIcon = viewModel::loadIcon,
                onConfirmSelection = viewModel::saveFavoritesAndEnterHome,
                onSkip = viewModel::skipFavoritesAndEnterHome,
            )
        }

        LauncherRoute.SETTINGS -> {
            val activePrefs = prefs ?: return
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
                onOpenEditQuote = { viewModel.openHomeSheetFromSettings(ActiveSheet.EDIT_QUOTE) },
                onToggleUnlockRipple = viewModel::setUnlockRippleEnabled,
                onTestUnlockRipple = viewModel::previewUnlockRippleFromSettings,
                onOpenBrowserPicker = { viewModel.openHomeSheetFromSettings(ActiveSheet.BROWSER_PICKER) },
                onReplayWelcome = viewModel::replayWelcomeFromSettings,
                onOpenPermissions = { viewModel.openHomeSheetFromSettings(ActiveSheet.PERMISSIONS) },
                onUnhideApp = viewModel::unhideApp,
            )
        }

        LauncherRoute.HOME -> {
            val activePrefs = prefs ?: return
            NullHomeScreen(
                preferences = activePrefs,
                allApps = allApps,
                favorites = favorites,
                alphabetIndex = alphabetIndex,
                weather = weather,
                mediaState = mediaState,
                albumArt = albumArt,
                notifications = notifications,
                controlState = controlState,
                permissionState = permissionState,
                browsers = browsers,
                unlockRippleNonce = unlockRippleNonce,
                externalSheetRequest = externalSheetRequest,
                onClearExternalSheetRequest = viewModel::clearExternalSheetRequest,
                loadIcon = viewModel::loadIcon,
                loadPackageIcon = viewModel::loadPackageIcon,
                getShortcuts = viewModel::getShortcuts,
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
                onDismissGestureTip = viewModel::dismissGestureTip,
                onOpenNullSettings = viewModel::openSettings,
                onDismissNotification = viewModel::dismissNotification,
                onClearAllNotifications = viewModel::clearAllNotifications,
                onSetBrightness = viewModel::setBrightness,
                onSetVolume = viewModel::setVolume,
                onToggleFlashlight = viewModel::toggleFlashlight,
                onToggleDnd = viewModel::toggleDnd,
                onToggleSound = viewModel::toggleSound,
                onToggleFocus = viewModel::toggleFocus,
                onOpenWifi = viewModel::openWifi,
                onOpenBluetooth = viewModel::openBluetooth,
                onOpenBattery = viewModel::openBattery,
                onOpenCast = viewModel::openCast,
                onOpenLocation = viewModel::openLocationSettings,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSkipPrev = viewModel::skipPrev,
                onSkipNext = viewModel::skipNext,
                onGrantNotificationAccess = viewModel::openNotificationListenerSettings,
                onGrantLocation = onRequestLocationPermission,
                onGrantWriteSettings = viewModel::openWriteSettingsPermission,
            )
        }
    }
}
