package com.nullos.launcher.core.system.github

import com.nullos.launcher.core.data.prefs.NullPreferencesRepository
import com.nullos.launcher.core.domain.model.GitHubContributions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches live GitHub contribution calendar levels (0..4) directly from GitHub's public contributions endpoint
 * and persists an offline cache in DataStore so the monochrome Home widget loads instantly.
 */
@Singleton
class GitHubContributionsRepository @Inject constructor(
    private val prefsRepository: NullPreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _contributions = MutableStateFlow(GitHubContributions())
    val contributions: StateFlow<GitHubContributions> = _contributions.asStateFlow()

    init {
        scope.launch {
            val cached = prefsRepository.loadCachedGitHubContributions()
            _contributions.value = cached
            refresh(cached.username)
        }
    }

    suspend fun refresh(username: String) = withContext(Dispatchers.IO) {
        val cleanUser = username.trim().removePrefix("@")
        if (cleanUser.isBlank()) {
            _contributions.value = GitHubContributions()
            return@withContext
        }
        val encoded = URLEncoder.encode(cleanUser, "UTF-8")
        val html = runCatching {
            val conn = (URL("https://github.com/users/$encoded/contributions").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_500
                readTimeout = 4_500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "NullLauncher/1.0 (https://github.com/ItzEvhyx/null-launcher)")
            }
            try {
                if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() }
                else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return@withContext

        val dayRegex = Regex("""data-date="(\d{4}-\d{2}-\d{2})"[^>]*data-level="([0-4])"""")
        val parsedDays = dayRegex.findAll(html)
            .map { it.groupValues[1] to (it.groupValues[2].toIntOrNull() ?: 0) }
            .sortedBy { it.first }
            .toList()

        if (parsedDays.isEmpty()) return@withContext

        // Total contributions heading (e.g., "1,234 contributions in the last year")
        val totalRegex = Regex("""([\d,]+)\s+contributions?\s+in\s+the\s+last\s+year""", RegexOption.IGNORE_CASE)
        val total = totalRegex.find(html)
            ?.groupValues?.getOrNull(1)
            ?.replace(",", "")
            ?.toIntOrNull()
            ?: parsedDays.count { it.second > 0 }

        // Compute current streak ending today or yesterday
        var streak = 0
        var idx = parsedDays.lastIndex
        if (idx >= 0 && parsedDays[idx].second == 0) idx -= 1
        while (idx >= 0 && parsedDays[idx].second > 0) {
            streak++
            idx--
        }

        // Latest 32 weeks (224 days) so dense big-square heatmap fills full width cleanly on any screen
        val recentLevels = parsedDays.takeLast(224).map { it.second }

        val updated = GitHubContributions(
            username = cleanUser,
            totalLastYear = total,
            currentStreak = streak,
            recentLevels = recentLevels,
            isLoaded = true,
        )
        _contributions.value = updated
        prefsRepository.saveCachedGitHubContributions(updated)
    }
}
