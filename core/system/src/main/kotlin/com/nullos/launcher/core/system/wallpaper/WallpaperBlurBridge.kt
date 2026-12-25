package com.nullos.launcher.core.system.wallpaper

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.os.Environment
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads the user's live Android wallpaper palette (zero permissions required via WallpaperColors)
 * AND downscaled GPU-friendly ImageBitmap (when Wallpaper Glass Blur permission is granted)
 * so Null Launcher renders genuine frosted glass across all Android devices and OEMs.
 */
@Singleton
class WallpaperBlurBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val wallpaperManager = WallpaperManager.getInstance(context)

    private val _wallpaperBitmap = MutableStateFlow<ImageBitmap?>(null)
    val wallpaperBitmap: StateFlow<ImageBitmap?> = _wallpaperBitmap.asStateFlow()

    private val _wallpaperPalette = MutableStateFlow<List<Int>>(emptyList())
    val wallpaperPalette: StateFlow<List<Int>> = _wallpaperPalette.asStateFlow()

    private val wallpaperChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshWallpaper()
        }
    }

    init {
        @Suppress("DEPRECATION")
        runCatching {
            ContextCompat.registerReceiver(
                context,
                wallpaperChangedReceiver,
                IntentFilter(Intent.ACTION_WALLPAPER_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        refreshWallpaper()
    }

    @SuppressLint("MissingPermission")
    fun refreshWallpaper() {
        scope.launch {
            // 1. Always read live wallpaper colors (works with ZERO permissions on Android 8.1+)
            val palette = runCatching {
                val wc = wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                buildList {
                    wc?.primaryColor?.toArgb()?.let { add(it) }
                    wc?.secondaryColor?.toArgb()?.let { add(it) }
                    wc?.tertiaryColor?.toArgb()?.let { add(it) }
                }
            }.getOrDefault(emptyList())
            _wallpaperPalette.value = palette

            // 2. Read full live wallpaper drawable when user opted into Wallpaper Glass Blur
            if (!Environment.isExternalStorageManager()) {
                _wallpaperBitmap.value = null
                return@launch
            }
            val bmp = runCatching {
                val drawable = wallpaperManager.drawable ?: return@runCatching null
                val targetW = 480
                val srcW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
                val srcH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 2400
                val targetH = ((targetW.toFloat() / srcW.toFloat()) * srcH).toInt().coerceIn(480, 1200)

                val out = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    Bitmap.createScaledBitmap(drawable.bitmap, targetW, targetH, true)
                } else {
                    Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).also { b ->
                        val c = Canvas(b)
                        drawable.setBounds(0, 0, targetW, targetH)
                        drawable.draw(c)
                    }
                }
                out.asImageBitmap()
            }.getOrNull()
            _wallpaperBitmap.value = bmp
        }
    }
}
