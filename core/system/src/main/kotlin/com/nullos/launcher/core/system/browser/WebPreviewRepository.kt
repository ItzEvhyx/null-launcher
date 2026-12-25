package com.nullos.launcher.core.system.browser

import android.util.LruCache
import com.nullos.launcher.core.domain.model.WebSearchPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight zero-API-key instant search preview & autocomplete repository for Hybrid Search.
 * Fetches Google Firefox-format autocomplete suggestions + Wikipedia summary snippet in parallel.
 */
@Singleton
class WebPreviewRepository @Inject constructor() {

    private val cache = LruCache<String, WebSearchPreview>(64)

    suspend fun fetchPreview(rawQuery: String): WebSearchPreview {
        val q = rawQuery.trim()
        if (q.length < 2) return WebSearchPreview(query = q)
        cache.get(q.lowercase())?.let { return it }

        return withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(q, "UTF-8")
            val (suggestions, wiki) = coroutineScope {
                val sugDeferred = async { fetchGoogleSuggestions(encoded) }
                val wikiDeferred = async { fetchWikipediaSnippet(encoded) }
                sugDeferred.await() to wikiDeferred.await()
            }

            val preview = WebSearchPreview(
                query = q,
                heading = wiki.first,
                snippet = wiki.second,
                suggestions = suggestions.filterNot { it.equals(q, ignoreCase = true) }.take(4),
                isLoading = false,
            )
            if (preview.snippet != null || preview.suggestions.isNotEmpty()) {
                cache.put(q.lowercase(), preview)
            }
            preview
        }
    }

    private fun fetchGoogleSuggestions(encodedQuery: String): List<String> = runCatching {
        val body = httpGet("https://suggestqueries.google.com/complete/search?client=firefox&q=$encodedQuery")
            ?: return@runCatching emptyList()
        val arr = JSONArray(body)
        if (arr.length() < 2) return@runCatching emptyList()
        val list = arr.getJSONArray(1)
        buildList {
            for (i in 0 until list.length().coerceAtMost(6)) {
                val item = list.optString(i).trim()
                if (item.isNotBlank()) add(item)
            }
        }
    }.getOrDefault(emptyList())

    private fun fetchWikipediaSnippet(encodedQuery: String): Pair<String?, String?> = runCatching {
        val body = httpGet(
            "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encodedQuery&format=json&srlimit=1"
        ) ?: return@runCatching (null to null)
        val searchArr = JSONObject(body).optJSONObject("query")?.optJSONArray("search")
            ?: return@runCatching (null to null)
        if (searchArr.length() == 0) return@runCatching (null to null)
        val first = searchArr.getJSONObject(0)
        val title = first.optString("title").trim().ifBlank { null }
        val rawSnippet = first.optString("snippet").trim()
        val cleanSnippet = stripHtml(rawSnippet).ifBlank { null }
        title to cleanSnippet
    }.getOrDefault(null to null)

    private fun stripHtml(input: String): String {
        return input
            .replace(Regex("<[^>]+>"), "")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun httpGet(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 3_000
            readTimeout = 3_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "NullLauncher/1.0 (https://github.com/ItzEvhyx/null-launcher)")
        }
        return try {
            if (conn.responseCode == 200) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } finally {
            conn.disconnect()
        }
    }
}
