package com.nullos.launcher.core.system.controls

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.AlarmClock
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.nullos.launcher.core.domain.model.ControlCenterState
import com.nullos.launcher.core.domain.model.PermissionState
import com.nullos.launcher.core.system.notifications.NotificationStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemControlBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val WELIFE_PACKAGE = "com.smartlife.nebula"
        const val GITHUB_PACKAGE = "com.github.android"
    }

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val batteryManager = context.getSystemService(BatteryManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val roleManager = context.getSystemService(RoleManager::class.java)
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val telephonyManager = context.getSystemService(TelephonyManager::class.java)

    private val _controlState = MutableStateFlow(readSnapshot(null))
    val controlState: StateFlow<ControlCenterState> = _controlState.asStateFlow()

    private var backCameraId: String? = null

    init {
        backCameraId = runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
    }

    fun refreshState() {
        _controlState.value = readSnapshot(_controlState.value)
    }

    @SuppressLint("MissingPermission")
    private fun readSnapshot(prev: ControlCenterState?): ControlCenterState {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val curBri = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
        }.getOrDefault(180)
        val dnd = runCatching {
            notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)
        val soundOn = audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
        val batPct = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val isCharging = runCatching { batteryManager.isCharging }.getOrDefault(false)

        // Real Wi-Fi & Cellular telemetry
        val activeCaps = runCatching {
            connectivityManager?.getNetworkCapabilities(connectivityManager.activeNetwork)
        }.getOrNull()
        val wifiConnected = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ?: (prev?.wifiEnabled ?: true)

        val simReady = runCatching {
            telephonyManager?.simState == TelephonyManager.SIM_STATE_READY
        }.getOrDefault(true)

        val signalLevel = runCatching {
            telephonyManager?.signalStrength?.level?.coerceIn(0, 4)
        }.getOrNull() ?: if (simReady) 3 else 0

        val netType = runCatching {
            @Suppress("DEPRECATION")
            when (telephonyManager?.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_LTE -> "4G"
                TelephonyManager.NETWORK_TYPE_HSPAP,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
                else -> if (simReady) "4G" else ""
            }
        }.getOrDefault(if (simReady) "4G" else "")

        val volteActive = runCatching {
            val enhanced4g = Settings.Global.getInt(context.contentResolver, "volte_vt_enabled", 1) == 1
            simReady && enhanced4g && (netType == "4G" || netType == "5G")
        }.getOrDefault(simReady)

        val hasWeLife = runCatching {
            context.packageManager.getLaunchIntentForPackage(WELIFE_PACKAGE) != null
        }.getOrDefault(false)

        return ControlCenterState(
            brightnessFraction = (curBri / 255f).coerceIn(0.05f, 1f),
            volumeFraction = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f),
            wifiEnabled = wifiConnected,
            bluetoothEnabled = prev?.bluetoothEnabled ?: false,
            batterySaverEnabled = powerManager.isPowerSaveMode,
            flashlightEnabled = prev?.flashlightEnabled ?: false,
            dndEnabled = dnd,
            soundOn = soundOn,
            focusModeEnabled = prev?.focusModeEnabled ?: dnd,
            batteryPercent = if (batPct > 0) batPct else 87,
            isCharging = isCharging,
            signalBars = signalLevel,
            networkTypeLabel = netType,
            volteActive = volteActive,
            hasWeLifeApp = hasWeLife,
        )
    }

    fun setBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.05f, 1f)
        _controlState.update { it.copy(brightnessFraction = clamped) }
        if (Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    (clamped * 255f).toInt().coerceIn(8, 255),
                )
            }
        }
    }

    fun setMediaVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _controlState.update { it.copy(volumeFraction = clamped) }
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * maxVol).toInt().coerceIn(0, maxVol)
        runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
    }

    fun toggleFlashlight() {
        val next = !_controlState.value.flashlightEnabled
        val camId = backCameraId
        if (camId != null) {
            runCatching { cameraManager.setTorchMode(camId, next) }
        }
        _controlState.update { it.copy(flashlightEnabled = next) }
    }

    fun toggleDnd() {
        val next = !_controlState.value.dndEnabled
        if (notificationManager.isNotificationPolicyAccessGranted) {
            runCatching {
                notificationManager.setInterruptionFilter(
                    if (next) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    else NotificationManager.INTERRUPTION_FILTER_ALL
                )
            }
            _controlState.update { it.copy(dndEnabled = next, focusModeEnabled = next) }
        } else {
            openDndSettings()
        }
    }

    fun toggleSoundMode() {
        val nextSoundOn = !_controlState.value.soundOn
        runCatching {
            audioManager.ringerMode = if (nextSoundOn) AudioManager.RINGER_MODE_NORMAL else AudioManager.RINGER_MODE_VIBRATE
        }
        _controlState.update { it.copy(soundOn = nextSoundOn) }
    }

    fun toggleFocusMode() {
        val next = !_controlState.value.focusModeEnabled
        _controlState.update { it.copy(focusModeEnabled = next) }
    }

    fun openWifiPanel() = launchSettingsIntent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIFI_SETTINGS)
    fun openBluetoothSettings() = launchSettingsIntent(Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openBatterySettings() = launchSettingsIntent(Intent.ACTION_POWER_USAGE_SUMMARY, Settings.ACTION_BATTERY_SAVER_SETTINGS)
    fun openCastSettings() = launchSettingsIntent(Settings.ACTION_CAST_SETTINGS)
    fun openLocationSettings() = launchSettingsIntent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    fun openNotificationListenerSettings() = launchSettingsIntent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    fun openDndSettings() = launchSettingsIntent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    fun openWeLifeApp() {
        val launch = context.packageManager.getLaunchIntentForPackage(WELIFE_PACKAGE)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launch) }
        }
    }

    fun openGitHubApp(username: String) {
        val launch = context.packageManager.getLaunchIntentForPackage(GITHUB_PACKAGE)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(launch) }.isSuccess) return
        }
        val uri = Uri.parse("https://github.com/${username.trim()}")
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Launches the user's installed system Clock app (TECNO/Pixel/Samsung/Xiaomi/AOSP). */
    fun openClockApp() {
        val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(alarmIntent) }.isSuccess) return

        val knownClockPackages = listOf(
            "com.transsion.deskclock",
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.sec.android.app.clockpackage",
            "com.oneplus.deskclock",
            "com.miui.clock",
            "com.coloros.alarmclock",
        )
        val pm = context.packageManager
        for (pkg in knownClockPackages) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(launch) }.isSuccess) return
            }
        }
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openWallpaperBlurPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            launchSettingsIntent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        }
    }

    fun createDefaultHomeIntent(): Intent {
        return if (roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }
    }

    fun getPermissionState(): PermissionState {
        val isHome = runCatching { roleManager.isRoleHeld(RoleManager.ROLE_HOME) }.getOrDefault(false)
        val hasNotif = NotificationStore.hasNotificationAccess(context)
        val hasLoc = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasWrite = Settings.System.canWrite(context)
        val hasWallBlur = android.os.Environment.isExternalStorageManager()
        return PermissionState(
            isDefaultHome = isHome,
            hasNotificationAccess = hasNotif,
            hasLocationPermission = hasLoc,
            hasWriteSettings = hasWrite,
            hasWallpaperBlurAccess = hasWallBlur,
        )
    }

    private fun launchSettingsIntent(primaryAction: String, fallbackAction: String? = null) {
        val intent = Intent(primaryAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            if (fallbackAction != null) {
                runCatching { context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
    }
}
