package com.nullos.launcher.core.system.controls

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Parcel
import android.os.ParcelFileDescriptor
import android.os.ResultReceiver
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Direct Shizuku Binder engine for instant (<15ms) 1-tap system toggles on Android 15.
 * Uses ShizukuBinderWrapper + SystemServiceHelper directly through the already-running Shizuku server
 * (avoids spawning UserService subprocesses that crash on HiOS 15 LoadedApk.makeApplication).
 * Only activates when the user explicitly installs Shizuku and authorizes Null Launcher.
 */
@Singleton
class ShizukuControlBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        private const val TAG = "NullShizukuControl"
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQ_CODE_SHIZUKU = 9415
        // Standard AOSP IBinder.SHELL_COMMAND_TRANSACTION = ('_'<<24)|('C'<<16)|('M'<<8)|'D'
        private const val SHELL_COMMAND_TRANSACTION = 1598246212
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { _, _ -> }

    init {
        runCatching {
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
    }

    fun isShizukuInstalled(): Boolean = runCatching {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0) != null
    }.getOrDefault(false)

    fun isBinderReady(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun isAuthorized(): Boolean {
        if (!isBinderReady()) return false
        return runCatching {
            if (Shizuku.isPreV11()) false
            else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    fun requestOrOpenShizuku() {
        if (isBinderReady()) {
            if (!isAuthorized()) {
                runCatching { Shizuku.requestPermission(REQ_CODE_SHIZUKU) }
            }
            return
        }
        val launch = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launch) }
            return
        }
        val playIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$SHIZUKU_PACKAGE"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(playIntent) }
    }

    fun ensureBound() {
        // Direct ShizukuBinderWrapper requires no background UserService subprocess.
    }

    fun tryRunControlAction(action: String, enable: Boolean): Boolean {
        if (!isAuthorized()) return false
        val (serviceName, args) = when (action) {
            "wifi" -> "wifi" to arrayOf("set-wifi-enabled", if (enable) "enabled" else "disabled")
            "bluetooth" -> "bluetooth_manager" to arrayOf(if (enable) "enable" else "disable")
            "mobile_data" -> "phone" to arrayOf("data", if (enable) "enable" else "disable")
            "airplane" -> "connectivity" to arrayOf("airplane-mode", if (enable) "enable" else "disable")
            "battery_saver" -> "power" to arrayOf("set-mode", if (enable) "1" else "0")
            "location" -> "location" to arrayOf("set-location-enabled", if (enable) "true" else "false")
            else -> return false
        }
        return transactShellCommand(serviceName, args)
    }

    /**
     * Force-stops a user or OEM app cleanly via Android's ActivityManager shell command (<15ms).
     * Never stops critical system packages or the launcher itself.
     */
    fun forceStopPackage(packageName: String): Boolean {
        if (!isAuthorized()) return false
        if (packageName.isBlank() ||
            packageName == "android" ||
            packageName == "com.android.systemui" ||
            packageName == "com.android.phone" ||
            packageName == context.packageName
        ) {
            return false
        }
        return transactShellCommand("activity", arrayOf("force-stop", packageName))
    }

    private fun transactShellCommand(serviceName: String, args: Array<String>): Boolean {
        return runCatching {
            val rawBinder = SystemServiceHelper.getSystemService(serviceName)
                ?: error("System service '$serviceName' not found")
            val wrapped = ShizukuBinderWrapper(rawBinder)
            ParcelFileDescriptor.open(File("/dev/null"), ParcelFileDescriptor.MODE_READ_WRITE).use { devNull ->
                val data = Parcel.obtain()
                val reply = Parcel.obtain()
                try {
                    data.writeFileDescriptor(devNull.fileDescriptor)
                    data.writeFileDescriptor(devNull.fileDescriptor)
                    data.writeFileDescriptor(devNull.fileDescriptor)
                    data.writeStringArray(args)
                    // ShellCallback.CREATOR reads a single nullable IBinder
                    data.writeStrongBinder(null)
                    // ResultReceiver.CREATOR reads ResultReceiver parcel
                    ResultReceiver(null).writeToParcel(data, 0)
                    val ok = wrapped.transact(SHELL_COMMAND_TRANSACTION, data, reply, 0)
                    reply.readException()
                    Log.d(TAG, "Executed cmd $serviceName ${args.joinToString(" ")} -> ok=$ok")
                    ok
                } finally {
                    data.recycle()
                    reply.recycle()
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Shizuku shell command failed for $serviceName ${args.joinToString(" ")}", err)
        }.getOrDefault(false)
    }
}
