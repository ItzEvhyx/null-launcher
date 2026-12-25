package com.nullos.launcher.core.system.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nullos.launcher.core.domain.model.MediaState
import com.nullos.launcher.core.system.notifications.NotificationStore
import com.nullos.launcher.core.system.notifications.NullNotificationListenerService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaSessionBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val mediaManager = context.getSystemService(MediaSessionManager::class.java)
    private var activeController: MediaController? = null

    private val _mediaState = MutableStateFlow(MediaState())
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    private val _albumArt = MutableStateFlow<ImageBitmap?>(null)
    val albumArt: StateFlow<ImageBitmap?> = _albumArt.asStateFlow()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishFromController(activeController)
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishFromController(activeController)
    }

    fun refreshActiveSession() {
        if (!NotificationStore.hasNotificationAccess(context)) return
        runCatching {
            val listenerComponent = ComponentName(context, NullNotificationListenerService::class.java)
            val controllers = mediaManager.getActiveSessions(listenerComponent)
            val picked = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()

            if (picked?.sessionToken != activeController?.sessionToken) {
                activeController?.unregisterCallback(controllerCallback)
                activeController = picked
                activeController?.registerCallback(controllerCallback)
            }
            publishFromController(picked)
        }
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
        val artBmp = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        _albumArt.value = artBmp?.asImageBitmap()

        val pb = controller.playbackState
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(1L) ?: 1L
        val pos = pb?.position?.coerceIn(0L, duration) ?: 0L

        _mediaState.value = MediaState(
            packageName = controller.packageName,
            title = title,
            artist = artist,
            lyricsLines = listOf(title, artist, "♪  now playing on your device"),
            isPlaying = isPlaying,
            progressFraction = (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
            hasActiveSession = true,
        )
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
