package com.nullos.launcher.core.designsystem.component

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * Shared procedural fine frosted-glass micro-grain texture generated once in memory
 * so frosted cards and overlays have true matte etched-glass diffusion at 120Hz with zero per-frame allocations.
 */
object FrostedGlassNoise {
    val grainBitmap: ImageBitmap by lazy {
        val size = 160
        val pixels = IntArray(size * size)
        val rng = Random(42069)
        for (i in pixels.indices) {
            val lum = rng.nextInt(135, 256)
            val alpha = rng.nextInt(8, 30)
            pixels[i] = AndroidColor.argb(alpha, lum, lum, lum)
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    val grainBrush: ShaderBrush by lazy {
        ShaderBrush(ImageShader(grainBitmap, TileMode.Repeated, TileMode.Repeated))
    }

    val cardBorderBrush: Brush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.34f),
            Color.White.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.20f),
        )
    )

    val cardSheenBrush: Brush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.15f),
            Color.White.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.08f),
        )
    )

    val cardCompactSheenBrush: Brush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.11f),
            Color.White.copy(alpha = 0.04f),
            Color.White.copy(alpha = 0.06f),
        )
    )
}

/**
 * Applies a true multi-layer frosted glass surface to cards, pills, and control tiles:
 * matte-diffused translucent charcoal base + milky diagonal/vertical frost sheen + micro-grain texture + crisp specular rim border.
 */
fun Modifier.frostedGlassCard(
    shape: Shape,
    compact: Boolean = false,
): Modifier = this
    .clip(shape)
    .background(if (compact) Color(0xB818181B) else Color(0xC21D1D21))
    .background(if (compact) FrostedGlassNoise.cardCompactSheenBrush else FrostedGlassNoise.cardSheenBrush)
    .drawWithContent {
        drawRect(brush = FrostedGlassNoise.grainBrush, alpha = 0.55f)
        drawContent()
    }
    .border(1.dp, FrostedGlassNoise.cardBorderBrush, shape)

/**
 * Full-screen frosted glass backdrop behind Notifications, Controls, Search, and Wave Scrubber.
 *
 * - When [blurredWallpaper] is available (user opted into live Wallpaper Glass Blur), blurs the actual
 *   system wallpaper at a constant 38dp GPU radius with 1.09x optical bend and etched frost grain.
 * - When [blurredWallpaper] is unavailable (e.g., OEM disables SurfaceFlinger cross-window blur and storage
 *   permission is not granted), renders a genuine opaque-matte diffused frosted glass sheet infused with the
 *   live wallpaper's real [wallpaperPalette] light lobes + frosted sheen + micro-grain so sharp unblurred
 *   wallpaper edges never bleed through like clear tinted glass.
 */
@Composable
fun FrostedGlassBackdrop(
    blurredWallpaper: ImageBitmap?,
    wallpaperPalette: List<Int>,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    if (alpha <= 0.01f) return

    val glowColors = remember(wallpaperPalette) {
        val raw = wallpaperPalette.ifEmpty { listOf(0xFF424246.toInt(), 0xFF28282C.toInt(), 0xFF56565C.toInt()) }
        raw.map { argb ->
            // Gently soften saturation so the frosted ambient glow matches Null's moody monochrome glass
            val r = AndroidColor.red(argb)
            val g = AndroidColor.green(argb)
            val b = AndroidColor.blue(argb)
            val luma = (0.299f * r + 0.587f * g + 0.114f * b).toInt()
            val nr = ((r * 0.35f + luma * 0.65f).toInt().coerceIn(48, 175))
            val ng = ((g * 0.35f + luma * 0.65f).toInt().coerceIn(48, 175))
            val nb = ((b * 0.35f + luma * 0.65f).toInt().coerceIn(48, 175))
            Color(red = nr / 255f, green = ng / 255f, blue = nb / 255f, alpha = 1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha },
    ) {
        if (blurredWallpaper != null) {
            // Live optical wallpaper frost (100% opaque blurred wallpaper prevents any crisp edges leaking through)
            Image(
                bitmap = blurredWallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.09f
                        scaleY = 1.09f
                    }
                    .blur(38.dp, BlurredEdgeTreatment.Unbounded),
            )
            // Diffused milky-dark frost veil + etched micro-grain
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0x94141417),
                            Color(0xA80F0F12),
                            Color(0x9A131316),
                        )
                    )
                )
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.04f),
                            Color.White.copy(alpha = 0.10f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                )
                drawRect(brush = FrostedGlassNoise.grainBrush, alpha = 0.72f)
            }
        } else {
            // Diffused frosted matte glass infused with real live WallpaperColors ambient light lobes
            Canvas(modifier = Modifier.fillMaxSize()) {
                // 91% matte frosted base — completely eliminates sharp unblurred leaf/wallpaper leak!
                drawRect(Color(0xE8101013))

                val c0 = glowColors.getOrElse(0) { Color(0xFF4C4C52) }
                val c1 = glowColors.getOrElse(1) { Color(0xFF3A3A40) }
                val c2 = glowColors.getOrElse(2) { Color(0xFF5A5A60) }

                // Soft multi-lobe diffused backlight (like light refracting through frosted acrylic)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c0.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.24f, size.height * 0.18f),
                        radius = size.width * 0.85f,
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.24f, size.height * 0.18f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c2.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.48f),
                        radius = size.width * 0.90f,
                    ),
                    radius = size.width * 0.90f,
                    center = Offset(size.width * 0.82f, size.height * 0.48f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c1.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.35f, size.height * 0.82f),
                        radius = size.width * 0.80f,
                    ),
                    radius = size.width * 0.80f,
                    center = Offset(size.width * 0.35f, size.height * 0.82f),
                )

                // Milky frosted specular sheen + fine etched frost grain
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.05f),
                            Color.White.copy(alpha = 0.11f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                )
                drawRect(brush = FrostedGlassNoise.grainBrush, alpha = 0.82f)
            }
        }
    }
}
