package com.nullos.launcher.core.system.controls

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScreenRecordState {
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    internal fun setRecording(recording: Boolean) {
        _isRecording.value = recording
    }
}

/**
 * Native Android 12-15 MediaProjection + MediaRecorder screen recording service.
 * Saves H.264 MP4 directly to Movies/NullScreenRecordings via MediaStore (zero storage permissions).
 */
class NullScreenRecordService : Service() {

    companion object {
        const val ACTION_START = "com.nullos.launcher.action.START_SCREEN_RECORD"
        const val ACTION_STOP = "com.nullos.launcher.action.STOP_SCREEN_RECORD"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_DATA = "extra_data"

        private const val CHANNEL_ID = "null_screen_record"
        private const val NOTIF_ID = 7402

        fun createStartIntent(context: Context, resultCode: Int, data: Intent): Intent =
            Intent(context, NullScreenRecordService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_DATA, data)
            }

        fun createStopIntent(context: Context): Intent =
            Intent(context, NullScreenRecordService::class.java).apply {
                action = ACTION_STOP
            }
    }

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var outputUri: Uri? = null
    private var outputPfd: ParcelFileDescriptor? = null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopAndSave(showToast = true)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                if (ScreenRecordState.isRecording.value) return START_NOT_STICKY
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_DATA)
                }
                if (resultCode != Activity.RESULT_OK || data == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureChannel()
                startForeground(
                    NOTIF_ID,
                    buildRecordingNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
                )
                startRecording(resultCode, data)
            }

            ACTION_STOP -> {
                stopAndSave(showToast = true)
            }
        }
        return START_NOT_STICKY
    }

    private fun startRecording(resultCode: Int, data: Intent) {
        val started = runCatching {
            val mpm = getSystemService(MediaProjectionManager::class.java)
            val projection = mpm.getMediaProjection(resultCode, data) ?: error("Projection unavailable")
            mediaProjection = projection
            projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))

            val wm = getSystemService(WindowManager::class.java)
            val bounds = wm.currentWindowMetrics.bounds
            val densityDpi = resources.displayMetrics.densityDpi.coerceIn(DisplayMetrics.DENSITY_MEDIUM, 640)
            // Keep dimensions even and capped cleanly at 1080p for universal H.264 hardware encoder compatibility
            val rawW = bounds.width().coerceAtLeast(720)
            val rawH = bounds.height().coerceAtLeast(1280)
            val scale = if (rawW > 1080) 1080f / rawW else 1f
            val width = ((rawW * scale).toInt() / 2) * 2
            val height = ((rawH * scale).toInt() / 2) * 2

            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "NullScreen_$stamp.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NullScreenRecordings")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not allocate MediaStore video URI")
            val pfd = contentResolver.openFileDescriptor(uri, "w")
                ?: error("Could not open output file descriptor")
            outputUri = uri
            outputPfd = pfd

            val recorder = MediaRecorder(this).apply {
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(pfd.fileDescriptor)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                setVideoSize(width, height)
                setVideoFrameRate(30)
                setVideoEncodingBitRate(8_000_000)
                prepare()
            }
            mediaRecorder = recorder

            virtualDisplay = projection.createVirtualDisplay(
                "NullScreenRecord",
                width,
                height,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null,
                null,
            )
            recorder.start()
            ScreenRecordState.setRecording(true)
            true
        }.getOrElse {
            cleanupUnsaved()
            false
        }

        if (!started) {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(applicationContext, "Could not start screen recording", Toast.LENGTH_SHORT).show()
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopAndSave(showToast: Boolean) {
        val wasRecording = ScreenRecordState.isRecording.value
        ScreenRecordState.setRecording(false)

        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null

        runCatching { virtualDisplay?.release() }
        virtualDisplay = null

        runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
        runCatching { mediaProjection?.stop() }
        mediaProjection = null

        runCatching { outputPfd?.close() }
        outputPfd = null

        val savedUri = outputUri
        outputUri = null
        if (savedUri != null && wasRecording) {
            runCatching {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                contentResolver.update(savedUri, doneValues, null, null)
            }
            if (showToast) {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(applicationContext, "Screen recording saved", Toast.LENGTH_SHORT).show()
                }
            }
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cleanupUnsaved() {
        ScreenRecordState.setRecording(false)
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
        runCatching { outputPfd?.close() }
        outputPfd = null
        outputUri?.let { uri -> runCatching { contentResolver.delete(uri, null, null) } }
        outputUri = null
    }

    override fun onDestroy() {
        if (ScreenRecordState.isRecording.value) {
            stopAndSave(showToast = false)
        }
        super.onDestroy()
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Screen Recording",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Active Null Launcher screen recording status"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildRecordingNotification(): Notification {
        val stopPending = PendingIntent.getService(
            this,
            1,
            createStopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle("Recording screen")
            .setContentText("Tap Stop or press Screen Record in Controls to save.")
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    null,
                    "Stop",
                    stopPending,
                ).build()
            )
            .build()
    }
}
