package com.nullos.launcher.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.R

/**
 * Pure Neutral Achromatic Dark Glass tokens (black / charcoal / gray / white — zero blue tint).
 */
object NullColors {
    val VoidBlack = Color(0xFF000000)
    val Obsidian950 = Color(0xFF060606)
    val Obsidian900 = Color(0xFF0C0C0C)
    val Obsidian850 = Color(0xD9121212) // 85% translucent dark glass
    val Obsidian800 = Color(0xB8181818) // 72% neutral charcoal glass
    val Obsidian750 = Color(0x8C222222) // 55% frosted charcoal
    val SheetSurface = Color(0xF5111111) // 96% neutral black bottom card sheet
    val ControlMatte = Color(0xCC1C1C1C) // 80% translucent neutral dark tile
    val ControlTrack = Color(0xB3161616) // 70% dark glass slider track
    val Scrim = Color(0xB8000000) // 72% neutral black scrim
    val OverlayDim = Color(0xCC050505) // 80% deep translucent dark overlay
    val HomeWallpaperScrim = Color(0x47000000) // 28% neutral dark scrim over user's wallpaper

    val InkPrimary = Color(0xFFF5F5F5)
    val InkSecondary = Color(0xFFA8A8A8)
    val InkTertiary = Color(0xFF6E6E6E)
    val InkInverse = Color(0xFF080808)

    val PureWhite = Color(0xFFFFFFFF)
    val PureBlack = Color(0xFF000000)
    val AccentIce = Color(0xFFDCDCDC)

    val BorderGlass = Color(0x21FFFFFF) // 13% neutral hairline
    val BorderGlassStrong = Color(0x3BFFFFFF) // 23% neutral hairline
    val BorderSubtle = Color(0x14FFFFFF) // 8% neutral hairline
    val IconRim = Color(0x2EFFFFFF) // 18% subtle icon rim
}

object NullSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val homeFavoriteGap = 18.dp
}

object NullRadii {
    val sm = 12.dp
    val md = 18.dp
    val lg = 24.dp
    val sheetTop = 28.dp
    val controlSlider = 26.dp
    val pill = 999.dp
}

/**
 * Bundled real Times-style Serif (Liberation Serif) and Mono fonts so OEM font overrides
 * (e.g., TECNO HiOS / Xiaomi / Samsung) never replace Null's serif typography with sans-serif.
 */
object NullFonts {
    val Sans = FontFamily.SansSerif
    val Serif = FontFamily(
        Font(R.font.null_serif_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
        Font(R.font.null_serif_italic, weight = FontWeight.Normal, style = FontStyle.Italic),
        Font(R.font.null_serif_bold, weight = FontWeight.Bold, style = FontStyle.Normal),
    )
    val Mono = FontFamily(
        Font(R.font.null_mono_regular, weight = FontWeight.Normal),
        Font(R.font.null_mono_bold, weight = FontWeight.Bold),
    )
}

private val NullColorScheme = darkColorScheme(
    primary = NullColors.PureWhite,
    onPrimary = NullColors.VoidBlack,
    secondary = NullColors.AccentIce,
    onSecondary = NullColors.VoidBlack,
    background = NullColors.Obsidian900,
    onBackground = NullColors.InkPrimary,
    surface = NullColors.Obsidian900,
    onSurface = NullColors.InkPrimary,
    surfaceVariant = NullColors.ControlMatte,
    onSurfaceVariant = NullColors.InkSecondary,
    outline = NullColors.BorderGlass,
)

val NullTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.Light,
        fontSize = 64.sp,
        lineHeight = 68.sp,
        letterSpacing = (-2.2).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.5.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = NullFonts.Mono,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
    ),
)

@Composable
fun NullTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NullColorScheme,
        typography = NullTypography,
        content = content,
    )
}
