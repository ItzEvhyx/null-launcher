package com.nullos.launcher.core.system.media

import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nullos.launcher.core.domain.model.MediaState
import com.nullos.launcher.core.system.notifications.NotificationStore
import com.nullos.launcher.core.system.notifications.NullNotificationListenerService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaSessionBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val mediaManager = context.getSystemService(MediaSessionManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeController: MediaController? = null
    private var sessionsListenerRegistered = false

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
        // Also mirror NotificationStore album art updates (handles Spotify Android 15 URI/notification artwork seamlessly)
        scope.launch {
            NotificationStore.mediaArtworkByPackage.collect { map ->
                val pkg = _mediaState.value.packageName
                if (pkg.isNotBlank() && _albumArt.value == null) {
                    map[pkg]?.let { _albumArt.value = it }
                }
            }
        }
    }

    fun refreshActiveSession() {
        if (!NotificationStore.hasNotificationAccess(context)) return
        runCatching {
            val listenerComponent = ComponentName(context, NullNotificationListenerService::class.java)
            if (!sessionsListenerRegistered) {
                mediaManager.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent)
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
            activeController?.registerCallback(controllerCallback)
        }
        publishFromController(picked)
    }

    private fun publishFromController(controller: MediaController?) {
        if (controller == null) {
            _mediaState.value = MediaState(hasActiveSession = false)
            _albumArt.value = null
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: "Now Playing"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() } ?: controller.packageName
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }

        // 1. Check inline bitmaps & MediaDescription iconBitmap & MediaStyle notification largeIcon
        val inlineBmp = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: meta?.description?.iconBitmap

        if (inlineBmp != null) {
            _albumArt.value = inlineBmp.asImageBitmap()
        } else {
            val notifArt = NotificationStore.mediaArtworkByPackage.value[controller.packageName]
            if (notifArt != null) {
                _albumArt.value = notifArt
            }
            // 2. Async URI resolution (content:// or https:// from Spotify/YouTube Music/etc.)
            val uriString = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_ART_URI)
                ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
                ?: meta?.description?.iconUri?.toString()

            if (!uriString.isNullOrBlank()) {
                val expectedTitle = title
                scope.launch {
                    val decoded = loadArtworkFromUri(uriString)
                    if (decoded != null && _mediaState.value.title == expectedTitle) {
                        _albumArt.value = decoded
                    }
                }
            }
        }

        val pb = controller.playbackState
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(1L) ?: 1L
        val pos = pb?.position?.coerceIn(0L, duration) ?: 0L

        val lines = buildList {
            add(title)
            add(artist)
            if (album != null && album != title) add(album)
        }

        _mediaState.value = MediaState(
            packageName = controller.packageName,
            title = title,
            artist = artist,
            lyricsLines = lines,
            isPlaying = isPlaying,
            progressFraction = (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
            hasActiveSession = true,
        )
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
