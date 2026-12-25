package com.nullos.launcher.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nullos.launcher.core.domain.model.ClockStyle
import com.nullos.launcher.core.domain.model.GitHubContributions
import com.nullos.launcher.core.domain.model.NullPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.nullPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "null_launcher_prefs")

@Singleton
class NullPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val WELCOME_PLAYED = booleanPreferencesKey("welcome_played")
        val HOME_QUOTE = stringPreferencesKey("home_quote")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val GITHUB_USERNAME = stringPreferencesKey("github_username")
        val GITHUB_CACHE_LEVELS = stringPreferencesKey("github_cache_levels")
        val GITHUB_CACHE_TOTAL = intPreferencesKey("github_cache_total")
        val GITHUB_CACHE_STREAK = intPreferencesKey("github_cache_streak")
        val DEFAULT_BROWSER_PKG = stringPreferencesKey("default_browser_pkg")
        val DEFAULT_MUSIC_APP_PKG = stringPreferencesKey("default_music_app_pkg")
        val UNLOCK_RIPPLE_ENABLED = booleanPreferencesKey("unlock_ripple_enabled")
        val SHOW_GESTURE_TIP = booleanPreferencesKey("show_gesture_tip")
        val IMMERSIVE_TOP_SWIPE = booleanPreferencesKey("immersive_top_swipe")
    }

    val preferences: Flow<NullPreferences> = context.nullPrefsDataStore.data.map { p ->
        NullPreferences(
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            welcomePlayed = p[Keys.WELCOME_PLAYED] ?: false,
            homeQuote = p[Keys.HOME_QUOTE]?.takeIf { it.isNotBlank() } ?: NullPreferences.DEFAULT_QUOTE,
            clockStyle = ClockStyle.fromId(p[Keys.CLOCK_STYLE]),
            use24HourClock = p[Keys.USE_24_HOUR_CLOCK] ?: false,
            githubUsername = p[Keys.GITHUB_USERNAME]?.takeIf { it.isNotBlank() } ?: NullPreferences.DEFAULT_GITHUB_USER,
            defaultBrowserPackage = p[Keys.DEFAULT_BROWSER_PKG]?.takeIf { it.isNotBlank() },
            defaultMusicAppPackage = p[Keys.DEFAULT_MUSIC_APP_PKG]?.takeIf { it.isNotBlank() },
            unlockRippleEnabled = p[Keys.UNLOCK_RIPPLE_ENABLED] ?: true,
            showGestureTip = p[Keys.SHOW_GESTURE_TIP] ?: false,
            immersiveTopSwipeOverride = p[Keys.IMMERSIVE_TOP_SWIPE] ?: true,
        )
    }

    suspend fun loadCachedGitHubContributions(): GitHubContributions {
        val p = context.nullPrefsDataStore.data.first()
        val user = p[Keys.GITHUB_USERNAME]?.takeIf { it.isNotBlank() } ?: NullPreferences.DEFAULT_GITHUB_USER
        val levelsRaw = p[Keys.GITHUB_CACHE_LEVELS].orEmpty()
        val levels = levelsRaw.mapNotNull { it.digitToIntOrNull()?.coerceIn(0, 4) }
        return GitHubContributions(
            username = user,
            totalLastYear = p[Keys.GITHUB_CACHE_TOTAL] ?: 0,
            currentStreak = p[Keys.GITHUB_CACHE_STREAK] ?: 0,
            recentLevels = levels,
            isLoaded = levels.isNotEmpty(),
        )
    }

    suspend fun saveCachedGitHubContributions(data: GitHubContributions) {
        context.nullPrefsDataStore.edit {
            it[Keys.GITHUB_USERNAME] = data.username
            it[Keys.GITHUB_CACHE_LEVELS] = data.recentLevels.joinToString("")
            it[Keys.GITHUB_CACHE_TOTAL] = data.totalLastYear
            it[Keys.GITHUB_CACHE_STREAK] = data.currentStreak
        }
    }

    suspend fun markWelcomePlayed() {
        context.nullPrefsDataStore.edit { it[Keys.WELCOME_PLAYED] = true }
    }

    suspend fun completeOnboarding() {
        context.nullPrefsDataStore.edit {
            it[Keys.WELCOME_PLAYED] = true
            it[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setHomeQuote(raw: String) {
        val sanitized = NullPreferences.sanitizeQuote(raw)
        context.nullPrefsDataStore.edit { it[Keys.HOME_QUOTE] = sanitized }
    }

    suspend fun resetHomeQuote() {
        context.nullPrefsDataStore.edit { it[Keys.HOME_QUOTE] = NullPreferences.DEFAULT_QUOTE }
    }

    suspend fun setClockStyle(style: ClockStyle) {
        context.nullPrefsDataStore.edit { it[Keys.CLOCK_STYLE] = style.id }
    }

    suspend fun setUse24HourClock(use24Hour: Boolean) {
        context.nullPrefsDataStore.edit { it[Keys.USE_24_HOUR_CLOCK] = use24Hour }
    }

    suspend fun setGitHubUsername(raw: String) {
        val cleaned = raw.trim().removePrefix("@").replace(Regex("[^A-Za-z0-9-]"), "").take(39)
        context.nullPrefsDataStore.edit {
            it[Keys.GITHUB_USERNAME] = cleaned.ifBlank { NullPreferences.DEFAULT_GITHUB_USER }
        }
    }

    suspend fun setDefaultBrowser(packageName: String?) {
        context.nullPrefsDataStore.edit {
            if (packageName.isNullOrBlank()) it.remove(Keys.DEFAULT_BROWSER_PKG)
            else it[Keys.DEFAULT_BROWSER_PKG] = packageName
        }
    }

    suspend fun setDefaultMusicApp(packageName: String?) {
        context.nullPrefsDataStore.edit {
            if (packageName.isNullOrBlank()) it.remove(Keys.DEFAULT_MUSIC_APP_PKG)
            else it[Keys.DEFAULT_MUSIC_APP_PKG] = packageName
        }
    }

    suspend fun setUnlockRippleEnabled(enabled: Boolean) {
        context.nullPrefsDataStore.edit { it[Keys.UNLOCK_RIPPLE_ENABLED] = enabled }
    }

    suspend fun setImmersiveTopSwipeOverride(enabled: Boolean) {
        context.nullPrefsDataStore.edit { it[Keys.IMMERSIVE_TOP_SWIPE] = enabled }
    }

    suspend fun dismissGestureTip() {
        context.nullPrefsDataStore.edit { it[Keys.SHOW_GESTURE_TIP] = false }
    }
}
