package com.nullos.launcher.core.system.controls

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import dagger.hilt.android.qualifiers.ApplicationContext
import rikka.shizuku.Shizuku
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Safe, opt-in Shizuku bridge for direct 1-tap system toggles on Android 15.
 * Never bypasses permissions: only activates if the user installs Shizuku and taps "Allow".
 */
@Singleton
class ShizukuControlBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQ_CODE_SHIZUKU = 9415
    }

    @Volatile
    private var remoteService: IPrivilegedControlService? = null

    @Volatile
    private var isBinding: Boolean = false

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, PrivilegedControlUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("control_service")
            .debuggable(false)
            .version(1)
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            isBinding = false
            if (service != null && service.pingBinder()) {
                remoteService = IPrivilegedControlService.Stub.asInterface(service)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBinding = false
            remoteService = null
        }
    }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        if (isAuthorized()) ensureBound()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        isBinding = false
        remoteService = null
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQ_CODE_SHIZUKU && grantResult == PackageManager.PERMISSION_GRANTED) {
            ensureBound()
        }
    }

    init {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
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
            } else {
                ensureBound()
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
        if (!isAuthorized()) return
        if (remoteService?.asBinder()?.isBinderAlive == true || isBinding) return
        isBinding = true
        runCatching {
            Shizuku.bindUserService(userServiceArgs, connection)
        }.onFailure {
            isBinding = false
        }
    }

    fun tryRunControlAction(action: String, enable: Boolean): Boolean {
        if (!isAuthorized()) return false
        val svc = remoteService
        if (svc == null || !svc.asBinder().isBinderAlive) {
            ensureBound()
            return false
        }
        return runCatching { svc.runControlAction(action, enable) }.getOrDefault(false)
    }
}
