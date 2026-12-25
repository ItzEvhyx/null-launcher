package com.nullos.launcher.core.domain.usecase

import com.nullos.launcher.core.domain.model.AlphabetBucket
import com.nullos.launcher.core.domain.model.AlphabetIndex
import com.nullos.launcher.core.domain.model.AppEntry

class BuildAlphabetIndexUseCase {
    operator fun invoke(apps: List<AppEntry>, includeHidden: Boolean = false): AlphabetIndex {
        val visible = apps
            .filter { includeHidden || !it.isHidden }
            .sortedBy { it.displayLabel.lowercase() }

        val grouped = visible.groupBy { it.sectionChar }
        val sortedKeys = grouped.keys.sortedWith(
            compareBy<Char> { it == '#' }.thenBy { it }
        )

        val buckets = mutableListOf<AlphabetBucket>()
        val flat = mutableListOf<AppEntry>()
        for (letter in sortedKeys) {
            val items = grouped[letter].orEmpty()
            buckets += AlphabetBucket(
                letter = letter,
                apps = items,
                firstFlatIndex = flat.size,
            )
            flat += items
        }

        return AlphabetIndex(
            letters = sortedKeys,
            buckets = buckets,
            flatApps = flat,
        )
    }
}

data class SearchResult(
    val matchedApps: List<AppEntry>,
    val webSearchQuery: String?,
    val openNullSettingsHint: Boolean,
)

class SearchAppsUseCase {
    operator fun invoke(query: String, apps: List<AppEntry>): SearchResult {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return SearchResult(
                matchedApps = apps.filter { !it.isHidden }.sortedBy { it.displayLabel.lowercase() },
                webSearchQuery = null,
                openNullSettingsHint = false,
            )
        }
        val q = trimmed.lowercase()
        val scored = apps
            .asSequence()
            .filter { !it.isHidden }
            .mapNotNull { app ->
                val name = app.displayLabel.lowercase()
                val score = scoreMatch(q, name, app.launchCount)
                if (score > 0) app to score else null
            }
            .sortedWith(
                compareByDescending<Pair<AppEntry, Int>> { it.second }
                    .thenBy { it.first.displayLabel.lowercase() }
            )
            .map { it.first }
            .toList()

        val settingsHint = q == "null" || q == "settings" || q.startsWith("null ")
        return SearchResult(
            matchedApps = scored,
            webSearchQuery = trimmed,
            openNullSettingsHint = settingsHint,
        )
    }

    private fun scoreMatch(query: String, label: String, launchCount: Int): Int {
        val boost = launchCount.coerceAtMost(50)
        return when {
            label == query -> 1000 + boost
            label.startsWith(query) -> 800 + boost
            matchesAcronym(query, label) -> 650 + boost
            label.contains(query) -> 500 + boost
            isSubsequence(query, label) -> 250 + boost
            else -> 0
        }
    }

    private fun matchesAcronym(query: String, label: String): Boolean {
        val initials = label
            .split(Regex("[\\s\\-_]+"))
            .mapNotNull { it.firstOrNull() }
            .joinToString("")
        return initials.startsWith(query) && query.length >= 2
    }

    private fun isSubsequence(query: String, label: String): Boolean {
        var qi = 0
        for (ch in label) {
            if (qi < query.length && ch == query[qi]) qi++
        }
        return qi == query.length
    }
}
