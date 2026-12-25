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
 * Loads the user's live Android wallpaper palette AND pre-blurs a compact GPU-friendly bitmap ONCE
 * off the Main Thread (when Wallpaper Glass Blur permission is granted), avoiding expensive per-frame
 * RenderEffect blurs during shade, search, and wave-scrubber transitions.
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

    @Volatile
    private var loadedOnce = false

    private val wallpaperChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshWallpaper(force = true)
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
        refreshWallpaper(force = true)
    }

    /**
     * Only decodes & pre-blurs the wallpaper on cold start, ACTION_WALLPAPER_CHANGED, or when
     * Wallpaper Glass Blur permission was just newly granted (zero work on normal Home resumes!).
     */
    @SuppressLint("MissingPermission")
    fun refreshWallpaper(force: Boolean = false) {
        val hasStoragePerm = Environment.isExternalStorageManager()
        if (!force && loadedOnce) {
            if (hasStoragePerm && _wallpaperBitmap.value != null) return
            if (!hasStoragePerm && _wallpaperBitmap.value == null) return
        }

        scope.launch {
            val palette = runCatching {
                val wc = wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                buildList {
                    wc?.primaryColor?.toArgb()?.let { add(it) }
                    wc?.secondaryColor?.toArgb()?.let { add(it) }
                    wc?.tertiaryColor?.toArgb()?.let { add(it) }
                }
            }.getOrDefault(emptyList())
            if (palette.isNotEmpty()) _wallpaperPalette.value = palette

            if (!hasStoragePerm) {
                _wallpaperBitmap.value = null
                loadedOnce = true
                return@launch
            }

            val bmp = runCatching {
                val drawable = wallpaperManager.drawable ?: return@runCatching null
                // Compact 240px-wide pre-blurred texture: renders at 0ms GPU blur cost across 120Hz transitions
                val targetW = 240
                val srcW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
                val srcH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 2400
                val targetH = ((targetW.toFloat() / srcW.toFloat()) * srcH).toInt().coerceIn(240, 600)

                val scaled = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    Bitmap.createScaledBitmap(drawable.bitmap, targetW, targetH, true)
                } else {
                    Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).also { b ->
                        val c = Canvas(b)
                        drawable.setBounds(0, 0, targetW, targetH)
                        drawable.draw(c)
                    }
                }
                val mutable = if (scaled.isMutable && scaled.config == Bitmap.Config.ARGB_8888) {
                    scaled
                } else {
                    scaled.copy(Bitmap.Config.ARGB_8888, true).also {
                        if (scaled != (drawable as? BitmapDrawable)?.bitmap) scaled.recycle()
                    }
                }
                fastBoxBlurInPlace(mutable, radius = 10, passes = 2)
                mutable.asImageBitmap()
            }.getOrNull()

            _wallpaperBitmap.value = bmp
            loadedOnce = true
        }
    }

    /** Fast O(W*H) separable box blur applied once on Dispatchers.IO (~4ms on 240x540). */
    private fun fastBoxBlurInPlace(bitmap: Bitmap, radius: Int, passes: Int) {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 2 || h <= 2 || radius <= 0) return
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val div = 2 * radius + 1

        repeat(passes) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOff = y * w
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (i in -radius..radius) {
                    val p = pixels[rowOff + i.coerceIn(0, w - 1)]
                    rSum += (p ushr 16) and 0xFF
                    gSum += (p ushr 8) and 0xFF
                    bSum += p and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOff + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val rem = pixels[rowOff + (x - radius).coerceIn(0, w - 1)]
                    val add = pixels[rowOff + (x + radius + 1).coerceIn(0, w - 1)]
                    rSum += ((add ushr 16) and 0xFF) - ((rem ushr 16) and 0xFF)
                    gSum += ((add ushr 8) and 0xFF) - ((rem ushr 8) and 0xFF)
                    bSum += (add and 0xFF) - (rem and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (i in -radius..radius) {
                    val p = temp[i.coerceIn(0, h - 1) * w + x]
                    rSum += (p ushr 16) and 0xFF
                    gSum += (p ushr 8) and 0xFF
                    bSum += p and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val rem = temp[(y - radius).coerceIn(0, h - 1) * w + x]
                    val add = temp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                    rSum += ((add ushr 16) and 0xFF) - ((rem ushr 16) and 0xFF)
                    gSum += ((add ushr 8) and 0xFF) - ((rem ushr 8) and 0xFF)
                    bSum += (add and 0xFF) - (rem and 0xFF)
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}
