package com.nullos.launcher.core.system.controls

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.app.usage.NetworkStatsManager
import android.os.Process
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.nullos.launcher.core.domain.model.ControlCenterState
import com.nullos.launcher.core.domain.model.ControlInlineNotice
import com.nullos.launcher.core.domain.model.PermissionState
import com.nullos.launcher.core.domain.model.SimCardInfo
import com.nullos.launcher.core.system.notifications.NotificationStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.NetworkInterface
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class BluetoothTapOutcome {
    HANDLED_DIRECTLY,
    NEEDS_PERMISSION_OR_ENABLE_DIALOG,
    BLOCKED_DISABLE_NEEDS_SHIZUKU,
}

@Singleton
class SystemControlBridge @Inject constructor(
    @ApplicationContext private val context: Context,
    private val shizuku: ShizukuControlBridge,
) {
    companion object {
        const val WELIFE_PACKAGE = "com.smartlife.nebula"
        const val GITHUB_PACKAGE = "com.github.android"
        private const val DATA_PREFS = "null_daily_mobile_data"
        private const val KEY_DAY = "day_iso_v4"
        private const val KEY_BASE_BYTES = "base_mobile_bytes_v4"
        private const val KEY_LAST_DELTA = "last_mobile_delta_v4"
        private const val ACTION_WIFI_AP_STATE_CHANGED = "android.net.wifi.WIFI_AP_STATE_CHANGED"
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_WIFI_AP_STATE = "wifi_state"
        private const val WIFI_AP_STATE_ENABLED = 13
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val batteryManager = context.getSystemService(BatteryManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val roleManager = context.getSystemService(RoleManager::class.java)
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
    private val telephonyManager = context.getSystemService(TelephonyManager::class.java)
    private val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val networkStatsManager = context.getSystemService(NetworkStatsManager::class.java)
    private val dataPrefs = context.getSharedPreferences(DATA_PREFS, Context.MODE_PRIVATE)

    @Volatile
    private var hotspotBroadcastActive: Boolean? = null

    // Preserve user's Sound button state across Focus mode (Android ZenModeHelper maps external ringerMode -> SILENT)
    @Volatile
    private var soundOnBeforeFocus: Boolean? = null

    // Prevent self-triggered brightness/volume observers from running heavy refreshes mid-drag
    @Volatile
    private var suppressBrightnessObserverUntilMs: Long = 0L

    @Volatile
    private var suppressVolumeBroadcastUntilMs: Long = 0L

    @Volatile
    private var pendingBrightnessInt: Int = -1

    @Volatile
    private var lastWrittenBrightnessInt: Int = -1

    @Volatile
    private var pendingVolumeIndex: Int = -1

    @Volatile
    private var lastWrittenVolumeIndex: Int = -1

    private var brightnessWriteJob: Job? = null
    private var volumeWriteJob: Job? = null
    private var refreshJob: Job? = null

    private val _controlState = MutableStateFlow(ControlCenterState())
    val controlState: StateFlow<ControlCenterState> = _controlState.asStateFlow()

    private val _inlineNotice = MutableStateFlow<ControlInlineNotice?>(null)
    val inlineNotice: StateFlow<ControlInlineNotice?> = _inlineNotice.asStateFlow()

    private var backCameraId: String? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == backCameraId) {
                _controlState.update { it.copy(flashlightEnabled = enabled) }
            }
        }
    }

    private val brightnessObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            if (SystemClock.uptimeMillis() < suppressBrightnessObserverUntilMs) return
            // Fast lightweight read only for brightness (zero heavy NetworkStats/Telephony IPC!)
            scope.launch {
                val curBri = runCatching {
                    Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
                }.getOrDefault(180)
                val autoBri = runCatching {
                    Settings.System.getInt(
                        context.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                    ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                }.getOrDefault(false)
                _controlState.update {
                    it.copy(
                        brightnessFraction = (curBri / 255f).coerceIn(0.05f, 1f),
                        autoBrightnessEnabled = autoBri,
                    )
                }
            }
        }
    }

    private val settingsObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            scheduleRefresh(60L)
        }
    }

    private val hasWeLifeInstalled: Boolean by lazy {
        runCatching {
            context.packageManager.getLaunchIntentForPackage(WELIFE_PACKAGE) != null
        }.getOrDefault(false)
    }

    private val systemStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val pct = if (level >= 0) ((level * 100) / scale).coerceIn(0, 100) else _controlState.value.batteryPercent
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    val cur = _controlState.value
                    if (cur.batteryPercent != pct || cur.isCharging != charging) {
                        _controlState.update { it.copy(batteryPercent = pct, isCharging = charging) }
                    }
                    return
                }

                ACTION_VOLUME_CHANGED -> {
                    if (SystemClock.uptimeMillis() < suppressVolumeBroadcastUntilMs) return
                    // Fast lightweight volume read only (never triggers full snapshot mid-drag!)
                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    _controlState.update {
                        it.copy(volumeFraction = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f))
                    }
                    return
                }

                ACTION_WIFI_AP_STATE_CHANGED -> {
                    val apState = intent.getIntExtra(EXTRA_WIFI_AP_STATE, -1)
                    if (apState != -1) {
                        hotspotBroadcastActive = (apState == WIFI_AP_STATE_ENABLED)
                    }
                }
            }
            scheduleRefresh(80L)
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
            cameraManager.registerTorchCallback(torchCallback, mainHandler)
        }

        // Separate lightweight observer for brightness vs general system toggles
        runCatching {
            val cr = context.contentResolver
            cr.registerContentObserver(Settings.Global.getUriFor("mobile_data"), false, settingsObserver)
            cr.registerContentObserver(Settings.Global.getUriFor("multi_sim_data_call"), false, settingsObserver)
            for (i in 1..4) {
                cr.registerContentObserver(Settings.Global.getUriFor("mobile_data$i"), false, settingsObserver)
            }
            cr.registerContentObserver(Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON), false, settingsObserver)
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false, settingsObserver)
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS), false, brightnessObserver)
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE), false, brightnessObserver)
        }

        runCatching {
            val filter = IntentFilter().apply {
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
                addAction(ACTION_WIFI_AP_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                addAction(ACTION_VOLUME_CHANGED)
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(LocationManager.MODE_CHANGED_ACTION)
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
                addAction(Intent.ACTION_BATTERY_CHANGED)
            }
            ContextCompat.registerReceiver(
                context,
                systemStateReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        }

        scope.launch {
            ScreenRecordState.isRecording.collect { recording ->
                _controlState.update { it.copy(screenRecording = recording) }
            }
        }

        // Initial snapshot asynchronously off the Main Thread
        refreshState()
    }

    fun clearInlineNotice() {
        _inlineNotice.value = null
    }

    private fun postNotice(
        message: String,
        actionLabel: String? = null,
        isDndAction: Boolean = false,
        isShizukuAction: Boolean = false,
    ) {
        _inlineNotice.value = ControlInlineNotice(
            message = message,
            actionLabel = actionLabel,
            isDndAction = isDndAction,
            isShizukuAction = isShizukuAction,
            nonce = SystemClock.uptimeMillis(),
        )
    }

    fun refreshState(delayMs: Long = 0L) {
        scheduleRefresh(delayMs)
    }

    private fun scheduleRefresh(delayMs: Long = 350L) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            if (delayMs > 0L) delay(delayMs)
            val snap = readSnapshot(_controlState.value)
            _controlState.value = snap
        }
    }

    @SuppressLint("MissingPermission")
    private fun readSnapshot(prev: ControlCenterState?): ControlCenterState {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val curBri = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
        }.getOrDefault(180)
        val autoBri = runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }.getOrDefault(false)

        val dnd = runCatching {
            notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)
        val rawRingerMode = audioManager.ringerMode
        val soundOn = if (dnd && rawRingerMode == AudioManager.RINGER_MODE_SILENT) {
            // Focus/DND projects external ringerMode -> SILENT without disabling user's Sound preference
            soundOnBeforeFocus ?: prev?.soundOn ?: true
        } else {
            rawRingerMode == AudioManager.RINGER_MODE_NORMAL
        }
        val batPct = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val isCharging = runCatching { batteryManager.isCharging }.getOrDefault(false)

        val wifiEnabled = runCatching {
            wifiManager?.isWifiEnabled
        }.getOrNull() ?: runCatching {
            connectivityManager?.getNetworkCapabilities(connectivityManager.activeNetwork)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }.getOrNull() ?: (prev?.wifiEnabled ?: false)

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

        val hotspotOn = readHotspotEnabled()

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
        val hasUsageStats = hasUsageStatsPermission()

        val simCards = readSimCards(hasPhoneState)
        val dailyDataLabel = readDailyMobileDataUsage(hasUsageStats)

        val hasWeLife = hasWeLifeInstalled

        // Preserve user's in-flight slider positions if they were just dragging
        val now = SystemClock.uptimeMillis()
        val effectiveBri = if (now < suppressBrightnessObserverUntilMs && prev != null) {
            prev.brightnessFraction
        } else {
            (curBri / 255f).coerceIn(0.05f, 1f)
        }
        val effectiveVol = if (now < suppressVolumeBroadcastUntilMs && prev != null) {
            prev.volumeFraction
        } else {
            (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
        }

        return ControlCenterState(
            brightnessFraction = effectiveBri,
            autoBrightnessEnabled = autoBri,
            volumeFraction = effectiveVol,
            wifiEnabled = wifiEnabled,
            bluetoothEnabled = btEnabled,
            mobileDataEnabled = mobileDataOn,
            mobileDataUsageLabel = dailyDataLabel,
            hasUsageStatsAccess = hasUsageStats,
            simCards = simCards,
            hasPhoneStatePermission = hasPhoneState,
            batterySaverEnabled = powerManager.isPowerSaveMode,
            flashlightEnabled = prev?.flashlightEnabled ?: false,
            dndEnabled = dnd,
            soundOn = soundOn,
            focusModeEnabled = dnd,
            autoRotateEnabled = autoRotateOn,
            airplaneModeEnabled = airplaneOn,
            hotspotEnabled = hotspotOn,
            screenRecording = ScreenRecordState.isRecording.value,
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

    private fun readHotspotEnabled(): Boolean {
        hotspotBroadcastActive?.let { return it }
        return runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return false
            while (ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                val name = iface.name.lowercase(Locale.US)
                if (iface.isUp && (name.startsWith("ap") || name == "wlan1" || name.startsWith("swlan") || name.startsWith("softap"))) {
                    return true
                }
            }
            false
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private fun readMobileDataEnabled(): Boolean {
        val cr = context.contentResolver
        val dataSubId = runCatching {
            val sub = SubscriptionManager.getDefaultDataSubscriptionId()
            if (sub > 0) sub else Settings.Global.getInt(cr, "multi_sim_data_call", -1)
        }.getOrDefault(-1)

        if (dataSubId > 0) {
            val perSim = runCatching { Settings.Global.getInt(cr, "mobile_data$dataSubId", -1) }.getOrDefault(-1)
            if (perSim == 0 || perSim == 1) return perSim == 1
        }

        val hasPhoneState = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPhoneState) {
            val tmState = runCatching { telephonyManager?.isDataEnabled }.getOrNull()
            if (tmState != null) return tmState
        }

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

    private fun hasUsageStatsPermission(): Boolean {
        return runCatching {
            val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
            val mode = appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private fun readDailyMobileDataUsage(hasUsageStats: Boolean): String {
        // Tier 1: Exact kernel-level Android NetworkStatsManager cellular usage for today (00:00 -> now)
        if (hasUsageStats) {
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
            if (exactBytes != null) {
                return formatDataMb(exactBytes)
            }
        }

        // Tier 2: OEM System daily traffic counter when exposed (e.g. TECNO HiOS qs_user_daily_traffic_data)
        val oemDailyBytes = runCatching {
            Settings.Global.getLong(context.contentResolver, "qs_user_daily_traffic_data", -1L)
        }.getOrDefault(-1L)
        if (oemDailyBytes >= 0L) {
            return formatDataMb(oemDailyBytes)
        }

        // Tier 3: Safe incremental cellular delta fallback (immune to multi-interface ccmni/rmnet boot-counter jumps!)
        val today = LocalDate.now().toString()
        val savedDay = dataPrefs.getString(KEY_DAY, null)
        val savedDelta = if (savedDay == today) dataPrefs.getLong(KEY_LAST_DELTA, 0L) else 0L
        val onCellular = runCatching {
            connectivityManager?.getNetworkCapabilities(connectivityManager.activeNetwork)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        }.getOrDefault(false)

        val rx = TrafficStats.getMobileRxBytes()
        val tx = TrafficStats.getMobileTxBytes()
        if (rx < 0L || tx < 0L || (rx + tx) == 0L) {
            return formatDataMb(savedDelta)
        }

        val totalSinceBoot = rx + tx
        val storedBase = dataPrefs.getLong(KEY_BASE_BYTES, -1L)
        if (savedDay != today || storedBase <= 0L) {
            dataPrefs.edit()
                .putString(KEY_DAY, today)
                .putLong(KEY_BASE_BYTES, totalSinceBoot)
                .putLong(KEY_LAST_DELTA, 0L)
                .apply()
            return formatDataMb(0L)
        }

        val rawStep = totalSinceBoot - storedBase
        // Reject impossible single-poll interface-flap spikes (e.g. MediaTek ccmni0 waking with 4GB boot counter)
        val maxPlausibleJump = 128L * 1024L * 1024L
        if (!onCellular || rawStep < 0L || rawStep > maxPlausibleJump) {
            dataPrefs.edit().putLong(KEY_BASE_BYTES, totalSinceBoot).apply()
            return formatDataMb(savedDelta)
        }

        val nextDelta = (savedDelta + rawStep).coerceAtLeast(0L)
        dataPrefs.edit()
            .putLong(KEY_BASE_BYTES, totalSinceBoot)
            .putLong(KEY_LAST_DELTA, nextDelta)
            .apply()
        return formatDataMb(nextDelta)
    }

    /** Always measure mobile data in MB (never GB), matching the original system control center. */
    private fun formatDataMb(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb < 0.01) "0 MB" else String.format(Locale.US, "%.2f MB", mb)
    }

    private fun hasWriteSecureSettings(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.WRITE_SECURE_SETTINGS
    ) == PackageManager.PERMISSION_GRANTED

    // --- 120 FPS Zero-Lag Off-Main-Thread Sliders ---

    fun setBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.05f, 1f)
        val targetBri = (clamped * 255f).toInt().coerceIn(8, 255)
        suppressBrightnessObserverUntilMs = SystemClock.uptimeMillis() + 500L
        _controlState.update { it.copy(brightnessFraction = clamped, autoBrightnessEnabled = false) }
        if (targetBri == pendingBrightnessInt) return
        pendingBrightnessInt = targetBri

        if (brightnessWriteJob?.isActive == true) return
        brightnessWriteJob = scope.launch {
            while (true) {
                val toWrite = pendingBrightnessInt
                if (toWrite == lastWrittenBrightnessInt) break
                lastWrittenBrightnessInt = toWrite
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
                            toWrite,
                        )
                    }
                }
                delay(18L)
            }
        }
    }

    fun toggleAutoBrightness() {
        val next = !_controlState.value.autoBrightnessEnabled
        if (Settings.System.canWrite(context)) {
            suppressBrightnessObserverUntilMs = SystemClock.uptimeMillis() + 450L
            _controlState.update { it.copy(autoBrightnessEnabled = next) }
            scope.launch {
                runCatching {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        if (next) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                        else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                    )
                }
            }
        } else {
            postNotice("Allow Modify System Settings for Auto-Brightness")
        }
    }

    fun setMediaVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        suppressVolumeBroadcastUntilMs = SystemClock.uptimeMillis() + 500L
        _controlState.update { it.copy(volumeFraction = clamped) }
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val targetIdx = (clamped * maxVol).toInt().coerceIn(0, maxVol)
        if (targetIdx == pendingVolumeIndex) return
        pendingVolumeIndex = targetIdx

        if (volumeWriteJob?.isActive == true) return
        volumeWriteJob = scope.launch {
            while (true) {
                val toWrite = pendingVolumeIndex
                if (toWrite == lastWrittenVolumeIndex) break
                lastWrittenVolumeIndex = toWrite
                runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, toWrite, 0) }
                delay(18L)
            }
        }
    }

    // --- Direct Tap Toggles (NEVER open full Settings app on a normal tap!) ---

    fun toggleFlashlight() {
        val next = !_controlState.value.flashlightEnabled
        val camId = backCameraId
        if (camId != null) {
            runCatching { cameraManager.setTorchMode(camId, next) }
        }
        _controlState.update { it.copy(flashlightEnabled = next) }
    }

    fun toggleWifi() {
        val next = !_controlState.value.wifiEnabled
        if (shizuku.tryRunControlAction("wifi", next)) {
            _controlState.update { it.copy(wifiEnabled = next) }
            scheduleRefresh(500L)
            return
        }
        // Compact floating Wi-Fi sheet directly over Controls (never leaves to full Settings app)
        launchSettingsIntent(Settings.Panel.ACTION_WIFI, Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
    }

    @SuppressLint("MissingPermission")
    fun tryToggleBluetoothDirectly(): BluetoothTapOutcome {
        val cur = _controlState.value.bluetoothEnabled
        val next = !cur
        if (shizuku.tryRunControlAction("bluetooth", next)) {
            _controlState.update { it.copy(bluetoothEnabled = next) }
            if (next) mainHandler.postDelayed({ startBluetoothScan() }, 650L)
            scheduleRefresh(600L)
            return BluetoothTapOutcome.HANDLED_DIRECTLY
        }

        val adapter = bluetoothManager?.adapter
        val hasConnect = ContextCompat.checkSelfPermission(
            context, Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED

        if (next) {
            if (!hasConnect || adapter == null) return BluetoothTapOutcome.NEEDS_PERMISSION_OR_ENABLE_DIALOG
            @Suppress("DEPRECATION")
            val ok = runCatching { adapter.enable() }.getOrDefault(false)
            return if (ok) {
                _controlState.update { it.copy(bluetoothEnabled = true) }
                mainHandler.postDelayed({ startBluetoothScan() }, 650L)
                scheduleRefresh(600L)
                BluetoothTapOutcome.HANDLED_DIRECTLY
            } else {
                BluetoothTapOutcome.NEEDS_PERMISSION_OR_ENABLE_DIALOG
            }
        } else {
            // Turning Bluetooth OFF: try direct disable; if Android 13+ blocks without Shizuku, open Bluetooth page cleanly
            if (hasConnect && adapter != null) {
                @Suppress("DEPRECATION")
                val ok = runCatching { adapter.disable() }.getOrDefault(false)
                if (ok) {
                    _controlState.update { it.copy(bluetoothEnabled = false) }
                    scheduleRefresh(600L)
                    return BluetoothTapOutcome.HANDLED_DIRECTLY
                }
            }
            openBluetoothSettings()
            return BluetoothTapOutcome.HANDLED_DIRECTLY
        }
    }

    @SuppressLint("MissingPermission")
    fun startBluetoothScan() {
        val hasScan = ContextCompat.checkSelfPermission(
            context, Manifest.permission.BLUETOOTH_SCAN
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasScan) return
        runCatching {
            val adapter = bluetoothManager?.adapter ?: return
            if (adapter.isEnabled && !adapter.isDiscovering) {
                adapter.startDiscovery()
            }
        }
    }

    fun toggleMobileData(): Boolean {
        val next = !_controlState.value.mobileDataEnabled
        if (shizuku.tryRunControlAction("mobile_data", next)) {
            _controlState.update { it.copy(mobileDataEnabled = next) }
            scheduleRefresh(500L)
            return true
        }
        launchSettingsIntent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_DATA_ROAMING_SETTINGS)
        return false
    }

    fun toggleDnd() {
        val next = !_controlState.value.dndEnabled
        if (notificationManager.isNotificationPolicyAccessGranted) {
            val prevSoundOn = _controlState.value.soundOn
            val prevMusicVol = runCatching {
                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            }.getOrDefault(-1)

            runCatching {
                if (next) {
                    soundOnBeforeFocus = prevSoundOn
                    // Guarantee Focus mode NEVER mutes media/music, alarms, or system sounds while studying/working!
                    val existing = notificationManager.notificationPolicy
                    val preservedCategories = existing.priorityCategories or
                        NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA or
                        NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS or
                        NotificationManager.Policy.PRIORITY_CATEGORY_SYSTEM
                    notificationManager.setNotificationPolicy(
                        NotificationManager.Policy(
                            preservedCategories,
                            existing.priorityCallSenders,
                            existing.priorityMessageSenders,
                            existing.suppressedVisualEffects,
                        )
                    )
                    notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    // Ensure STREAM_MUSIC stays unmuted at its exact pre-Focus volume
                    if (audioManager.isStreamMute(AudioManager.STREAM_MUSIC)) {
                        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
                    }
                    if (prevMusicVol > 0 && audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, prevMusicVol, 0)
                    }
                } else {
                    notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                    if (soundOnBeforeFocus == false) {
                        audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                    }
                    soundOnBeforeFocus = null
                }
            }
            // Keep Sound button state untouched when toggling Focus mode!
            _controlState.update {
                it.copy(
                    dndEnabled = next,
                    focusModeEnabled = next,
                    soundOn = prevSoundOn,
                )
            }
        } else {
            postNotice(
                message = "Allow Focus access for 1-tap toggle",
                actionLabel = "Allow",
                isDndAction = true,
            )
        }
    }

    fun toggleSoundMode() {
        val nextSoundOn = !_controlState.value.soundOn
        if (_controlState.value.dndEnabled) {
            soundOnBeforeFocus = nextSoundOn
        }
        runCatching {
            audioManager.ringerMode = if (nextSoundOn) {
                AudioManager.RINGER_MODE_NORMAL
            } else {
                AudioManager.RINGER_MODE_VIBRATE
            }
        }
        _controlState.update { it.copy(soundOn = nextSoundOn) }
    }

    fun toggleFocusMode() = toggleDnd()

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
            postNotice("Allow Modify System Settings for Auto-Rotate · Hold for Settings")
        }
    }

    fun toggleBatterySaver() {
        val next = !_controlState.value.batterySaverEnabled
        if (next && runCatching { batteryManager.isCharging }.getOrDefault(false) &&
            (shizuku.isAuthorized() || hasWriteSecureSettings())
        ) {
            postNotice("Unplug charger to enable Battery Saver")
            return
        }
        if (shizuku.tryRunControlAction("battery_saver", next)) {
            _controlState.update { it.copy(batterySaverEnabled = next) }
            scheduleRefresh(400L)
            return
        }
        if (hasWriteSecureSettings()) {
            val ok = runCatching {
                Settings.Global.putInt(context.contentResolver, "low_power", if (next) 1 else 0)
            }.getOrDefault(false)
            if (ok) {
                _controlState.update { it.copy(batterySaverEnabled = next) }
                scheduleRefresh(400L)
                return
            }
        }
        openBatterySaverSettings()
    }

    fun toggleAirplaneMode() {
        val next = !_controlState.value.airplaneModeEnabled
        if (shizuku.tryRunControlAction("airplane", next)) {
            _controlState.update { it.copy(airplaneModeEnabled = next) }
            scheduleRefresh(500L)
            return
        }
        openAirplaneModeSettings()
    }

    fun toggleLocation() {
        val next = !_controlState.value.locationEnabled
        if (shizuku.tryRunControlAction("location", next)) {
            _controlState.update { it.copy(locationEnabled = next) }
            scheduleRefresh(400L)
            return
        }
        if (hasWriteSecureSettings()) {
            val ok = runCatching {
                @Suppress("DEPRECATION")
                Settings.Secure.putInt(
                    context.contentResolver,
                    Settings.Secure.LOCATION_MODE,
                    if (next) Settings.Secure.LOCATION_MODE_HIGH_ACCURACY else Settings.Secure.LOCATION_MODE_OFF,
                )
            }.getOrDefault(false)
            if (ok) {
                _controlState.update { it.copy(locationEnabled = next) }
                scheduleRefresh(400L)
                return
            }
        }
        openLocationSettings()
    }

    fun toggleHotspot() = openHotspotSettings()

    // --- Hold (Long-Press) & Direct Settings Launchers ---

    fun openWifiSettings() = launchSettingsIntent(Settings.ACTION_WIFI_SETTINGS)
    fun openMobileDataPanel() = launchSettingsIntent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_DATA_ROAMING_SETTINGS)
    fun openMobileDataMoreSettings() = launchSettingsIntent(Settings.ACTION_DATA_ROAMING_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
    fun openBluetoothSettings() = launchSettingsIntent(Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openSoundSettings() = launchSettingsIntent(Settings.ACTION_SOUND_SETTINGS)
    fun openFocusSettings() = launchSettingsIntent("android.settings.ZEN_MODE_SETTINGS", Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    fun openBatterySaverSettings() = launchSettingsIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS, Intent.ACTION_POWER_USAGE_SUMMARY)
    fun openAirplaneModeSettings() = launchSettingsIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
    fun openHotspotSettings() {
        val directWifiTether = Intent("com.android.settings.WIFI_TETHER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(directWifiTether) }.isSuccess) return
        launchSettingsIntent("android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)
    }
    fun openDisplaySettings() = launchSettingsIntent(Settings.ACTION_DISPLAY_SETTINGS)
    fun openCastSettings() = launchSettingsIntent(Settings.ACTION_CAST_SETTINGS)
    fun openLocationSettings() = launchSettingsIntent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    fun openSystemSettings() = launchSettingsIntent(Settings.ACTION_SETTINGS)
    fun openNotificationListenerSettings() = launchSettingsIntent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    fun openDndSettings() = launchSettingsIntent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    fun openScreenRecorderSettings() {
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

    fun openCameraApp() {
        val cam = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(cam) }
    }

    fun openQrScannerFallback() {
        val lens = context.packageManager.getLaunchIntentForPackage("com.google.ar.lens")
        if (lens != null) {
            lens.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(lens) }.isSuccess) return
        }
        openCameraApp()
    }

    fun openWeLifeApp() {
        val launch = context.packageManager.getLaunchIntentForPackage(WELIFE_PACKAGE)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launch) }
        }
    }

    fun openWeLifeAppInfo() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$WELIFE_PACKAGE")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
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

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            launchSettingsIntent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        }
    }

    /**
     * Force-closes an app triggered by hold-swiping its notification.
     * - Tier 1 (Shizuku authorized): true OS-level `am force-stop <pkg>` (kills foreground services & timers too).
     * - Tier 2 (Standard out-of-the-box on any Android phone): `ActivityManager.killBackgroundProcesses(pkg)`.
     * Never terminates critical Android OS packages.
     */
    fun forceCloseApp(packageName: String): Boolean {
        if (packageName.isBlank() ||
            packageName == "android" ||
            packageName == "com.android.systemui" ||
            packageName == "com.android.phone" ||
            packageName == context.packageName
        ) {
            return false
        }
        if (shizuku.forceStopPackage(packageName)) {
            return true
        }
        return runCatching {
            val am = context.getSystemService(ActivityManager::class.java)
            am?.killBackgroundProcesses(packageName)
            true
        }.getOrDefault(false)
    }

    fun requestOrOpenShizuku() = shizuku.requestOrOpenShizuku()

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
        val hasDnd = runCatching { notificationManager.isNotificationPolicyAccessGranted }.getOrDefault(false)
        val hasUsageStats = hasUsageStatsPermission()
        val hasShizuku = shizuku.isAuthorized()
        val shizukuInstalled = shizuku.isShizukuInstalled()
        if (hasShizuku) shizuku.ensureBound()
        return PermissionState(
            isDefaultHome = isHome,
            hasNotificationAccess = hasNotif,
            hasLocationPermission = hasLoc,
            hasWriteSettings = hasWrite,
            hasWallpaperBlurAccess = hasWallBlur,
            hasDndAccess = hasDnd,
            hasUsageStatsAccess = hasUsageStats,
            hasShizukuAccess = hasShizuku,
            isShizukuInstalled = shizukuInstalled,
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
