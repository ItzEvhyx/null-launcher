package com.nullos.launcher.core.domain.model

data class ComponentKey(
    val packageName: String,
    val className: String,
    val userSerialNumber: Long = 0L,
) {
    val stableId: String get() = "$packageName/$className#$userSerialNumber"
}

data class AppEntry(
    val key: ComponentKey,
    val label: String,
    val customLabel: String? = null,
    val isFavorite: Boolean = false,
    val favoriteRank: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false,
    val launchCount: Int = 0,
) {
    val displayLabel: String get() = customLabel?.takeIf { it.isNotBlank() } ?: label
    val sectionChar: Char
        get() {
            val first = displayLabel.trim().firstOrNull { it.isLetterOrDigit() } ?: '#'
            return if (first.isLetter()) first.uppercaseChar() else '#'
        }
}

enum class ClockStyle(
    val id: String,
    val indexLabel: String,
    val displayName: String,
    val previewSample: String,
) {
    MINIMAL("minimal", "01", "Minimal", "8:48"),
    SPLIT_FLAP("split_flap", "02", "Split-Flap", "[08][48]"),
    DOT_MATRIX("dot_matrix", "03", "Dot Matrix", "8:48"),
    EDITORIAL("editorial", "04", "Editorial", "eight 48"),
    SWISS_TALL("swiss_tall", "05", "Swiss Tall", "8:48"),
    RADIAL("radial", "06", "Radial", "8:48"),
    SERIF_STACK("serif_stack", "07", "Serif Stack", "08·48"),
    WEEK_STRIP("week_strip", "08", "Week Strip", "8:48");

    companion object {
        fun fromId(id: String?): ClockStyle = entries.firstOrNull { it.id == id } ?: MINIMAL
    }
}

enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    RAIN,
    STORM,
    UNKNOWN,
}

data class WeatherSnapshot(
    val temperatureC: Int? = null,
    val condition: WeatherCondition = WeatherCondition.PARTLY_CLOUDY,
) {
    val displayTemp: String get() = temperatureC?.let { "${it}°" } ?: "—°"
}

data class MediaState(
    val packageName: String = "",
    val title: String = "",
    val artist: String = "",
    val lyricsLines: List<String> = emptyList(),
    val isPlaying: Boolean = false,
    val progressFraction: Float = 0f,
    val hasActiveSession: Boolean = false,
)

data class GitHubContributions(
    val username: String = NullPreferences.DEFAULT_GITHUB_USER,
    val totalLastYear: Int = 0,
    val currentStreak: Int = 0,
    /** Chronological list of contribution levels (0..4) for the latest 18 weeks (126 days). */
    val recentLevels: List<Int> = emptyList(),
    val isLoaded: Boolean = false,
)

data class NotificationActionItem(
    val index: Int,
    val title: String,
    val supportsDirectReply: Boolean = false,
    val replyHint: String = "Reply…",
)

data class InlineNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val expandedLines: List<String> = emptyList(),
    val actions: List<NotificationActionItem> = emptyList(),
    val timestampMillis: Long,
    val isSilent: Boolean = false,
    val isOngoing: Boolean = false,
    val isClearable: Boolean = true,
    val canReply: Boolean = false,
)

data class BrowserApp(
    val packageName: String,
    val label: String,
)

data class MusicApp(
    val packageName: String,
    val label: String,
)

data class ControlInlineNotice(
    val message: String,
    val actionLabel: String? = null,
    val isDndAction: Boolean = false,
    val isShizukuAction: Boolean = false,
    val nonce: Long = 0L,
)

data class WebSearchPreview(
    val query: String,
    val heading: String? = null,
    val snippet: String? = null,
    val suggestions: List<String> = emptyList(),
    val isLoading: Boolean = false,
)

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String,
)

data class SimCardInfo(
    val slotNumber: Int,
    val subscriptionId: Int,
    val carrierName: String,
    val phoneNumber: String = "",
    val isActiveDataSim: Boolean = false,
)

data class ControlCenterState(
    val brightnessFraction: Float = 0.74f,
    val autoBrightnessEnabled: Boolean = false,
    val volumeFraction: Float = 0.58f,
    val wifiEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = false,
    val mobileDataEnabled: Boolean = true,
    val mobileDataUsageLabel: String = "0 MB",
    val hasUsageStatsAccess: Boolean = false,
    val simCards: List<SimCardInfo> = emptyList(),
    val hasPhoneStatePermission: Boolean = false,
    val batterySaverEnabled: Boolean = false,
    val flashlightEnabled: Boolean = false,
    val dndEnabled: Boolean = false,
    val soundOn: Boolean = true,
    val focusModeEnabled: Boolean = false,
    val autoRotateEnabled: Boolean = false,
    val airplaneModeEnabled: Boolean = false,
    val hotspotEnabled: Boolean = false,
    val screenRecording: Boolean = false,
    val locationEnabled: Boolean = true,
    val darkThemeEnabled: Boolean = true,
    val batteryPercent: Int = 87,
    val isCharging: Boolean = false,
    val signalBars: Int = 4,
    val networkTypeLabel: String = "4G",
    val volteActive: Boolean = true,
    val hasWeLifeApp: Boolean = false,
)

data class PermissionState(
    val isDefaultHome: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasWriteSettings: Boolean = false,
    val hasWallpaperBlurAccess: Boolean = false,
    val hasDndAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val hasShizukuAccess: Boolean = false,
    val isShizukuInstalled: Boolean = false,
)

data class NullPreferences(
    val onboardingCompleted: Boolean = false,
    val welcomePlayed: Boolean = false,
    val homeQuote: String = DEFAULT_QUOTE,
    val clockStyle: ClockStyle = ClockStyle.MINIMAL,
    val use24HourClock: Boolean = false,
    val githubUsername: String = DEFAULT_GITHUB_USER,
    val defaultBrowserPackage: String? = null,
    val defaultMusicAppPackage: String? = null,
    val unlockRippleEnabled: Boolean = true,
    val showGestureTip: Boolean = false,
    val immersiveTopSwipeOverride: Boolean = true,
) {
    companion object {
        const val DEFAULT_QUOTE = "Edit your quote here"
        const val DEFAULT_GITHUB_USER = "ItzEvhyx"
        const val MAX_QUOTE_CHARS = 72
        const val MAX_FAVORITES = 6
        const val WELCOME_SPEED_MULTIPLIER = 1.5f

        fun sanitizeQuote(raw: String): String {
            val cleaned = raw
                .trim()
                .trim('"', '“', '”')
                .replace(Regex("\\s+"), " ")
                .take(MAX_QUOTE_CHARS)
            return cleaned.ifBlank { DEFAULT_QUOTE }
        }
    }
}

data class AlphabetBucket(
    val letter: Char,
    val apps: List<AppEntry>,
    val firstFlatIndex: Int,
)

data class AlphabetIndex(
    val letters: List<Char>,
    val buckets: List<AlphabetBucket>,
    val flatApps: List<AppEntry>,
)
