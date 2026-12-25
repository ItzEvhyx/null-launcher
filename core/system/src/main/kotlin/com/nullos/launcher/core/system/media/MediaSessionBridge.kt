package com.nullos.launcher.core.system.media

import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nullos.launcher.core.domain.model.MediaState
import com.nullos.launcher.core.system.notifications.NotificationStore
import com.nullos.launcher.core.system.notifications.NullNotificationListenerService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

private data class CachedLyrics(
    val synced: List<Pair<Long, String>> = emptyList(),
    val plain: List<String> = emptyList(),
)

@Singleton
class MediaSessionBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val mediaManager = context.getSystemService(MediaSessionManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var activeController: MediaController? = null
    @Volatile
    private var sessionsListenerRegistered = false

    private val lyricsCache = ConcurrentHashMap<String, CachedLyrics>()
    private var currentTrackKey: String = ""
    private var lyricsFetchJob: Job? = null
    private var positionTickerJob: Job? = null

    private val _mediaState = MutableStateFlow(MediaState())
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    private val _albumArt = MutableStateFlow<ImageBitmap?>(null)
    val albumArt: StateFlow<ImageBitmap?> = _albumArt.asStateFlow()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishFromController(activeController)
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishFromController(activeController)
    }

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestController(controllers.orEmpty())
    }

    init {
        // Mirror NotificationStore album art updates & auto-attach when media notifications appear
        scope.launch {
            NotificationStore.mediaArtworkByPackage.collect { map ->
                val pkg = _mediaState.value.packageName
                if (pkg.isNotBlank() && _albumArt.value == null) {
                    map[pkg]?.let { _albumArt.value = it }
                } else if (activeController == null && map.isNotEmpty()) {
                    refreshActiveSession()
                }
            }
        }
        refreshActiveSession()
    }

    fun refreshActiveSession() {
        if (!NotificationStore.hasNotificationAccess(context)) return
        runCatching {
            val listenerComponent = ComponentName(context, NullNotificationListenerService::class.java)
            if (!sessionsListenerRegistered) {
                // MUST pass mainHandler so calling from Dispatchers.IO never throws "Can't create handler without Looper"!
                mediaManager.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent, mainHandler)
                sessionsListenerRegistered = true
            }
            val controllers = mediaManager.getActiveSessions(listenerComponent)
            bindBestController(controllers)
        }
    }

    private fun bindBestController(controllers: List<MediaController>) {
        val mediaOnly = controllers.filterNot { it.packageName == "com.android.server.telecom" }
        val picked = mediaOnly.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: mediaOnly.firstOrNull {
            it.metadata != null
        } ?: mediaOnly.firstOrNull()

        if (picked?.sessionToken != activeController?.sessionToken) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = picked
            // Pass mainHandler explicitly so callback registration works cleanly from any thread
            activeController?.registerCallback(controllerCallback, mainHandler)
        }
        publishFromController(picked)
    }

    private fun publishFromController(controller: MediaController?) {
        if (controller == null) {
            currentTrackKey = ""
            stopPositionTicker()
            _mediaState.value = MediaState(hasActiveSession = false)
            _albumArt.value = null
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }.orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }.orEmpty()
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }.orEmpty()

        val pb = controller.playbackState
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(1L) ?: 1L
        val posMs = computeLivePositionMs(pb, duration)

        val trackKey = "${artist.lowercase()}::${title.lowercase()}"
        val trackChanged = trackKey != currentTrackKey
        if (trackChanged) {
            currentTrackKey = trackKey
            _albumArt.value = null
            if (title.isNotBlank()) {
                fetchLyricsAsync(trackKey, title, artist, album, duration)
            }
        }

        // Resolve artwork (inline bitmap -> notification largeIcon -> async URI)
        val inlineBmp = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: meta?.description?.iconBitmap

        if (inlineBmp != null) {
            _albumArt.value = inlineBmp.asImageBitmap()
        } else if (_albumArt.value == null) {
            val notifArt = NotificationStore.mediaArtworkByPackage.value[controller.packageName]
            if (notifArt != null) {
                _albumArt.value = notifArt
            }
            val uriString = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_ART_URI)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
                ?: meta?.description?.iconUri?.toString()

            if (!uriString.isNullOrBlank()) {
                val expectedKey = trackKey
                scope.launch {
                    val decoded = loadArtworkFromUri(uriString)
                    if (decoded != null && currentTrackKey == expectedKey) {
                        _albumArt.value = decoded
                    }
                }
            }
        }

        val lyricLines = resolveLyricLines(trackKey, posMs, album)

        _mediaState.value = MediaState(
            packageName = controller.packageName,
            title = title,
            artist = artist,
            lyricsLines = lyricLines,
            isPlaying = isPlaying,
            progressFraction = (posMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
            hasActiveSession = title.isNotBlank(),
        )

        if (isPlaying) {
            ensurePositionTicker(controller)
        } else {
            stopPositionTicker()
        }
    }

    private fun computeLivePositionMs(pb: PlaybackState?, durationMs: Long): Long {
        if (pb == null) return 0L
        var pos = pb.position.coerceAtLeast(0L)
        if (pb.state == PlaybackState.STATE_PLAYING && pb.lastPositionUpdateTime > 0L) {
            val elapsed = (SystemClock.elapsedRealtime() - pb.lastPositionUpdateTime).coerceAtLeast(0L)
            val speed = pb.playbackSpeed.takeIf { it > 0f } ?: 1f
            pos += (elapsed * speed).toLong()
        }
        return pos.coerceIn(0L, durationMs.coerceAtLeast(1L))
    }

    private fun ensurePositionTicker(controller: MediaController) {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (isActive) {
                delay(450L)
                val active = activeController ?: break
                val pb = active.playbackState
                if (pb?.state != PlaybackState.STATE_PLAYING) break
                val meta = active.metadata
                val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(1L) ?: 1L
                val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
                val posMs = computeLivePositionMs(pb, duration)
                val nextLines = resolveLyricLines(currentTrackKey, posMs, album)
                val nextFraction = (posMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                val cur = _mediaState.value
                if (cur.lyricsLines != nextLines || kotlin.math.abs(cur.progressFraction - nextFraction) > 0.005f) {
                    _mediaState.value = cur.copy(
                        lyricsLines = nextLines,
                        progressFraction = nextFraction,
                    )
                }
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun resolveLyricLines(trackKey: String, posMs: Long, albumFallback: String): List<String> {
        val cached = lyricsCache[trackKey]
        if (cached != null) {
            if (cached.synced.isNotEmpty()) {
                val idx = cached.synced.indexOfLast { it.first <= posMs + 350L }
                val startIdx = if (idx >= 0) idx else 0
                val slice = cached.synced.drop(startIdx).take(3).map { it.second }
                if (slice.isNotEmpty()) return slice
            }
            if (cached.plain.isNotEmpty()) {
                return cached.plain.take(3)
            }
        }
        return if (albumFallback.isNotBlank()) listOf(albumFallback) else emptyList()
    }

    private fun fetchLyricsAsync(
        trackKey: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
    ) {
        if (lyricsCache.containsKey(trackKey)) return
        lyricsFetchJob?.cancel()
        lyricsFetchJob = scope.launch {
            val cleanedTitle = cleanTrackQuery(title)
            val cleanedArtist = artist.split(",", "&", "feat.", "ft.", ignoreCase = true)
                .firstOrNull()?.trim().orEmpty()

            val result = fetchFromLrcLibGet(cleanedTitle, cleanedArtist, durationMs)
                ?: fetchFromLrcLibSearch(cleanedTitle, cleanedArtist)
                ?: fetchFromLyricsOvh(cleanedTitle, cleanedArtist)

            if (result != null) {
                lyricsCache[trackKey] = result
                if (currentTrackKey == trackKey) {
                    val active = activeController
                    val pb = active?.playbackState
                    val posMs = computeLivePositionMs(pb, durationMs)
                    val lines = resolveLyricLines(trackKey, posMs, album)
                    _mediaState.value = _mediaState.value.copy(lyricsLines = lines)
                }
            }
        }
    }

    private fun cleanTrackQuery(raw: String): String {
        return raw
            .replace(Regex("""\s*\((feat\.|ft\.|remaster|radio edit|acoustic|live|deluxe)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*-\s*(remaster|single|live|acoustic).*""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun fetchFromLrcLibGet(title: String, artist: String, durationMs: Long): CachedLyrics? = runCatching {
        val encTrack = URLEncoder.encode(title, "UTF-8")
        val encArtist = URLEncoder.encode(artist, "UTF-8")
        val durParam = if (durationMs > 5_000L) "&duration=${durationMs / 1000L}" else ""
        val url = "https://lrclib.net/api/get?track_name=$encTrack&artist_name=$encArtist$durParam"
        val body = httpGetString(url) ?: return null
        parseLrcLibObject(JSONObject(body))
    }.getOrNull()

    private fun fetchFromLrcLibSearch(title: String, artist: String): CachedLyrics? = runCatching {
        val q = URLEncoder.encode("$title $artist".trim(), "UTF-8")
        val body = httpGetString("https://lrclib.net/api/search?q=$q") ?: return null
        val arr = JSONArray(body)
        if (arr.length() == 0) return null
        // Prefer an entry with syncedLyrics
        for (i in 0 until arr.length().coerceAtMost(5)) {
            val obj = arr.optJSONObject(i) ?: continue
            val parsed = parseLrcLibObject(obj)
            if (parsed != null && parsed.synced.isNotEmpty()) return parsed
        }
        parseLrcLibObject(arr.getJSONObject(0))
    }.getOrNull()

    private fun parseLrcLibObject(obj: JSONObject): CachedLyrics? {
        val syncedRaw = obj.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val plainRaw = obj.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }

        val synced = if (syncedRaw != null) parseLrcLines(syncedRaw) else emptyList()
        val plain = if (plainRaw != null) {
            plainRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
        } else emptyList()

        if (synced.isEmpty() && plain.isEmpty()) return null
        return CachedLyrics(synced = synced, plain = plain)
    }

    private fun fetchFromLyricsOvh(title: String, artist: String): CachedLyrics? = runCatching {
        if (artist.isBlank() || title.isBlank()) return null
        val encArtist = URLEncoder.encode(artist, "UTF-8").replace("+", "%20")
        val encTitle = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
        val body = httpGetString("https://api.lyrics.ovh/v1/$encArtist/$encTitle") ?: return null
        val raw = JSONObject(body).optString("lyrics", "").trim()
        val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("Paroles de", ignoreCase = true) }
        if (lines.isEmpty()) null else CachedLyrics(plain = lines)
    }.getOrNull()

    private fun parseLrcLines(lrc: String): List<Pair<Long, String>> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\]""")
        val out = mutableListOf<Pair<Long, String>>()
        for (rawLine in lrc.lines()) {
            val matches = regex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val text = regex.replace(rawLine, "").trim()
            if (text.isBlank()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val fracStr = m.groupValues[3]
                val ms = when (fracStr.length) {
                    0 -> 0L
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    else -> fracStr.take(3).toLongOrNull() ?: 0L
                }
                out += ((min * 60_000L + sec * 1_000L + ms) to text)
            }
        }
        return out.sortedBy { it.first }
    }

    private fun httpGetString(rawUrl: String): String? {
        val conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4_000
            readTimeout = 4_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "NullLauncher/1.0 (https://github.com/ItzEvhyx/null-launcher)")
            instanceFollowRedirects = true
        }
        return try {
            if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() }
            else null
        } finally {
            conn.disconnect()
        }
    }

    private fun loadArtworkFromUri(rawUri: String): ImageBitmap? {
        return runCatching {
            val uri = Uri.parse(rawUri)
            val bmp = when (uri.scheme?.lowercase()) {
                "content", "file" -> {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                "http", "https" -> {
                    val conn = (URL(rawUri).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4_000
                        readTimeout = 4_000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode == 200) {
                            conn.inputStream.use { BitmapFactory.decodeStream(it) }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                }
                else -> null
            }
            bmp?.asImageBitmap()
        }.getOrNull()
    }

    fun togglePlayPause() {
        val c = activeController ?: return
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) c.transportControls.pause() else c.transportControls.play()
        publishFromController(c)
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }
}
