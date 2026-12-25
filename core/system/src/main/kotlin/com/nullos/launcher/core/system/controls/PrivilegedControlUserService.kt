package com.nullos.launcher.core.system.controls

import androidx.annotation.Keep
import kotlin.system.exitProcess

/**
 * Optional Shizuku UserService that executes strictly allowlisted Android system control commands
 * ONLY when the user has explicitly installed Shizuku and authorized Null Launcher.
 */
@Keep
class PrivilegedControlUserService : IPrivilegedControlService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun runControlAction(action: String?, enable: Boolean): Boolean {
        val argv: Array<String> = when (action) {
            "wifi" -> arrayOf("cmd", "wifi", "set-wifi-enabled", if (enable) "enabled" else "disabled")
            "bluetooth" -> arrayOf("cmd", "bluetooth_manager", if (enable) "enable" else "disable")
            "mobile_data" -> arrayOf("svc", "data", if (enable) "enable" else "disable")
            "airplane" -> arrayOf("cmd", "connectivity", "airplane-mode", if (enable) "enable" else "disable")
            "battery_saver" -> arrayOf("cmd", "power", "set-mode", if (enable) "1" else "0")
            "location" -> arrayOf("cmd", "location", "set-location-enabled", if (enable) "true" else "false")
            else -> return false
        }
        return runCatching {
            val proc = ProcessBuilder(*argv)
                .redirectErrorStream(true)
                .start()
            proc.waitFor() == 0
        }.getOrDefault(false)
    }
}
