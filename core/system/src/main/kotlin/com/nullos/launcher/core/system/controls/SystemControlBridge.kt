package com.nullos.launcher.core.system.controls

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.role.RoleManager
import android.app.usage.NetworkStatsManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.nullos.launcher.core.domain.model.ControlCenterState
import com.nullos.launcher.core.domain.model.PermissionState
import com.nullos.launcher.core.domain.model.SimCardInfo
import com.nullos.launcher.core.system.notifications.NotificationStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemControlBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val WELIFE_PACKAGE = "com.smartlife.nebula"
        const val GITHUB_PACKAGE = "com.github.android"
        private const val DATA_PREFS = "null_daily_mobile_data"
        private const val KEY_DAY = "day_iso"
        private const val KEY_BASE_BYTES = "base_mobile_bytes"
    }

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val batteryManager = context.getSystemService(BatteryManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val roleManager = context.getSystemService(RoleManager::class.java)
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val telephonyManager = context.getSystemService(TelephonyManager::class.java)
    private val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val networkStatsManager = context.getSystemService(NetworkStatsManager::class.java)
    private val dataPrefs = context.getSharedPreferences(DATA_PREFS, Context.MODE_PRIVATE)

    private val _controlState = MutableStateFlow(readSnapshot(null))
    val controlState: StateFlow<ControlCenterState> = _controlState.asStateFlow()

    private var backCameraId: String? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == backCameraId) {
                _controlState.update { it.copy(flashlightEnabled = enabled) }
            }
        }
    }

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshState()
        }
    }

    init {
        backCameraId = runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()

        runCatching {
            cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
        }
        runCatching {
            val cr = context.contentResolver
            cr.registerContentObserver(Settings.Global.getUriFor("mobile_data"), false, settingsObserver)
            cr.registerContentObserver(Settings.Global.getUriFor("multi_sim_data_call"), false, settingsObserver)
            for (i in 1..4) {
                cr.registerContentObserver(Settings.Global.getUriFor("mobile_data$i"), false, settingsObserver)
            }
            cr.registerContentObserver(Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON), false, settingsObserver)
        }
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

        // Real Wi-Fi, Bluetooth, Mobile Data, Airplane, Auto-Rotate, Location, Dark Theme telemetry
        val activeCaps = runCatching {
            connectivityManager?.getNetworkCapabilities(connectivityManager.activeNetwork)
        }.getOrNull()
        val wifiConnected = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ?: (prev?.wifiEnabled ?: true)

        val btEnabled = runCatching {
            bluetoothManager?.adapter?.isEnabled == true
        }.getOrDefault(prev?.bluetoothEnabled ?: false)

        val mobileDataOn = readMobileDataEnabled()

        val airplaneOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)

        val autoRotateOn = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrDefault(false)

        val locationOn = runCatching {
            locationManager?.isLocationEnabled == true
        }.getOrDefault(true)

        val darkThemeOn = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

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

        val hasPhoneState = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        val simCards = readSimCards(hasPhoneState)
        val dailyDataLabel = readDailyMobileDataUsage()

        val hasWeLife = runCatching {
            context.packageManager.getLaunchIntentForPackage(WELIFE_PACKAGE) != null
        }.getOrDefault(false)

        return ControlCenterState(
            brightnessFraction = (curBri / 255f).coerceIn(0.05f, 1f),
            volumeFraction = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f),
            wifiEnabled = wifiConnected,
            bluetoothEnabled = btEnabled,
            mobileDataEnabled = mobileDataOn,
            mobileDataUsageLabel = dailyDataLabel,
            simCards = simCards,
            hasPhoneStatePermission = hasPhoneState,
            batterySaverEnabled = powerManager.isPowerSaveMode,
            flashlightEnabled = prev?.flashlightEnabled ?: false,
            dndEnabled = dnd,
            soundOn = soundOn,
            focusModeEnabled = if (notificationManager.isNotificationPolicyAccessGranted) dnd else (prev?.focusModeEnabled ?: dnd),
            autoRotateEnabled = autoRotateOn,
            airplaneModeEnabled = airplaneOn,
            hotspotEnabled = prev?.hotspotEnabled ?: false,
            locationEnabled = locationOn,
            darkThemeEnabled = darkThemeOn,
            batteryPercent = if (batPct > 0) batPct else 87,
            isCharging = isCharging,
            signalBars = signalLevel,
            networkTypeLabel = netType,
            volteActive = volteActive,
            hasWeLifeApp = hasWeLife,
        )
    }

    @SuppressLint("MissingPermission")
    private fun readMobileDataEnabled(): Boolean {
        val cr = context.contentResolver
        // 1. On Dual-SIM / Mediatek / TECNO devices, "mobile_data" stays 1 even when off;
        //    the real active SIM toggle lives in "mobile_data<defaultDataSubId>"!
        val dataSubId = runCatching {
            val sub = SubscriptionManager.getDefaultDataSubscriptionId()
            if (sub > 0) sub else Settings.Global.getInt(cr, "multi_sim_data_call", -1)
        }.getOrDefault(-1)

        if (dataSubId > 0) {
            val perSim = runCatching { Settings.Global.getInt(cr, "mobile_data$dataSubId", -1) }.getOrDefault(-1)
            if (perSim == 0 || perSim == 1) return perSim == 1
        }

        // 2. Try TelephonyManager.isDataEnabled if READ_PHONE_STATE is granted
        val hasPhoneState = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPhoneState) {
            val tmState = runCatching { telephonyManager?.isDataEnabled }.getOrNull()
            if (tmState != null) return tmState
        }

        // 3. Fallback for single-SIM AOSP devices
        return runCatching {
            Settings.Global.getInt(cr, "mobile_data", 0) == 1
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private fun readSimCards(hasPhoneState: Boolean): List<SimCardInfo> {
        val defaultDataSubId = runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }.getOrDefault(-1)

        if (hasPhoneState) {
            val activeSubs = runCatching {
                subscriptionManager?.activeSubscriptionInfoList.orEmpty()
                    .sortedBy { it.simSlotIndex }
            }.getOrDefault(emptyList())

            if (activeSubs.isNotEmpty()) {
                val hasNumbers = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.READ_PHONE_NUMBERS
                ) == PackageManager.PERMISSION_GRANTED

                return activeSubs.map { info ->
                    val number = if (hasNumbers) {
                        runCatching {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                subscriptionManager?.getPhoneNumber(info.subscriptionId).orEmpty()
                            } else {
                                @Suppress("DEPRECATION")
                                info.number.orEmpty()
                            }
                        }.getOrDefault("")
                    } else ""

                    val carrier = info.displayName?.toString()?.takeIf { it.isNotBlank() }
                        ?: info.carrierName?.toString()?.takeIf { it.isNotBlank() }
                        ?: "SIM ${info.simSlotIndex + 1}"

                    SimCardInfo(
                        slotNumber = info.simSlotIndex + 1,
                        subscriptionId = info.subscriptionId,
                        carrierName = carrier,
                        phoneNumber = number,
                        isActiveDataSim = info.subscriptionId == defaultDataSubId ||
                            (defaultDataSubId == -1 && info.simSlotIndex == 0),
                    )
                }
            }
        }

        // Zero-permission graceful fallback using TelephonyManager carrier name + modem count
        val primaryCarrier = runCatching {
            telephonyManager?.simOperatorName?.takeIf { it.isNotBlank() }
                ?: telephonyManager?.networkOperatorName?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: "SIM 1"

        val modemCount = runCatching { telephonyManager?.activeModemCount ?: 1 }.getOrDefault(1).coerceIn(1, 2)
        return buildList {
            add(
                SimCardInfo(
                    slotNumber = 1,
                    subscriptionId = defaultDataSubId.takeIf { it > 0 } ?: 1,
                    carrierName = primaryCarrier,
                    phoneNumber = "SIM 1",
                    isActiveDataSim = true,
                )
            )
            if (modemCount >= 2) {
                add(
                    SimCardInfo(
                        slotNumber = 2,
                        subscriptionId = 2,
                        carrierName = "SIM 2",
                        phoneNumber = "Tap to allow SIM details",
                        isActiveDataSim = false,
                    )
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun readDailyMobileDataUsage(): String {
        // 1. Try NetworkStatsManager from local midnight (exact when Usage Access is granted)
        val exactBytes = runCatching {
            val startOfDayMs = LocalDate.now()
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            val nowMs = System.currentTimeMillis()
            @Suppress("DEPRECATION")
            val bucket = networkStatsManager?.querySummaryForDevice(
                ConnectivityManager.TYPE_MOBILE,
                null,
                startOfDayMs,
                nowMs,
            )
            if (bucket != null) (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0L) else null
        }.getOrNull()

        val bytesToday = if (exactBytes != null && exactBytes > 0L) {
            exactBytes
        } else {
            // 2. Zero-permission fallback: TrafficStats mobile counters delta from today's baseline
            val rx = TrafficStats.getMobileRxBytes().coerceAtLeast(0L)
            val tx = TrafficStats.getMobileTxBytes().coerceAtLeast(0L)
            val totalSinceBoot = rx + tx
            val today = LocalDate.now().toString()
            val savedDay = dataPrefs.getString(KEY_DAY, null)
            val baseBytes = if (savedDay != today) {
                // First sample today: if mobile data was used since boot, show a realistic delta or start baseline
                val initBase = if (savedDay == null) 0L else totalSinceBoot
                dataPrefs.edit()
                    .putString(KEY_DAY, today)
                    .putLong(KEY_BASE_BYTES, initBase)
                    .apply()
                initBase
            } else {
                val stored = dataPrefs.getLong(KEY_BASE_BYTES, 0L)
                if (totalSinceBoot < stored) {
                    // Device rebooted today
                    dataPrefs.edit().putLong(KEY_BASE_BYTES, 0L).apply()
                    0L
                } else stored
            }
            (totalSinceBoot - baseBytes).coerceAtLeast(0L)
        }

        return formatDataBytes(bytesToday)
    }

    private fun formatDataBytes(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            else -> String.format(Locale.US, "%.2f MB", mb)
        }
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
        if (notificationManager.isNotificationPolicyAccessGranted) {
            toggleDnd()
        } else {
            val next = !_controlState.value.focusModeEnabled
            _controlState.update { it.copy(focusModeEnabled = next) }
            openDndSettings()
        }
    }

    fun toggleAutoRotate() {
        val next = !_controlState.value.autoRotateEnabled
        if (Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    if (next) 1 else 0,
                )
            }
            _controlState.update { it.copy(autoRotateEnabled = next) }
        } else {
            openDisplaySettings()
        }
    }

    fun openWifiPanel() = launchSettingsIntent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIFI_SETTINGS)
    fun openMobileDataPanel() = launchSettingsIntent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_DATA_ROAMING_SETTINGS)
    fun openMobileDataMoreSettings() = launchSettingsIntent(Settings.ACTION_DATA_ROAMING_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
    fun openBluetoothSettings() = launchSettingsIntent(Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openBatterySaverSettings() = launchSettingsIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS, Intent.ACTION_POWER_USAGE_SUMMARY)
    fun openAirplaneModeSettings() = launchSettingsIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
    fun openHotspotSettings() = launchSettingsIntent("android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)
    fun openDisplaySettings() = launchSettingsIntent(Settings.ACTION_DISPLAY_SETTINGS)
    fun openCastSettings() = launchSettingsIntent(Settings.ACTION_CAST_SETTINGS)
    fun openLocationSettings() = launchSettingsIntent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    fun openSystemSettings() = launchSettingsIntent(Settings.ACTION_SETTINGS)
    fun openNotificationListenerSettings() = launchSettingsIntent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    fun openDndSettings() = launchSettingsIntent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    fun openScreenshotTool() {
        val hiOsScreenshot = Intent("com.transsion.screencapture.action.setting").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(hiOsScreenshot) }.isSuccess) return
        launchSettingsIntent(Settings.ACTION_DISPLAY_SETTINGS)
    }

    fun openScreenRecorder() {
        val hiOsRecorder = Intent().apply {
            component = ComponentName(
                "com.transsion.screenrecorder",
                "com.transsion.screenrecorder.activities.RecorderSettingsActivity",
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(hiOsRecorder) }.isSuccess) return
        val pkgLaunch = context.packageManager.getLaunchIntentForPackage("com.transsion.screenrecorder")
        if (pkgLaunch != null) {
            pkgLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(pkgLaunch) }.isSuccess) return
        }
        launchSettingsIntent(Settings.ACTION_DISPLAY_SETTINGS)
    }

    fun openQrScanner() {
        val lens = context.packageManager.getLaunchIntentForPackage("com.google.ar.lens")
        if (lens != null) {
            lens.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(lens) }.isSuccess) return
        }
        val cam = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(cam) }
    }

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
