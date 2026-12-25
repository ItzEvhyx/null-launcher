package com.nullos.launcher.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pure Achromatic Cool-Obsidian tokens synced 1:1 with Figma v11 ("Null Primitives" & "Null Semantic").
 */
object NullColors {
    val Obsidian950 = Color(0xFF0B0F13)
    val Obsidian900 = Color(0xFF0E1114)
    val Obsidian850 = Color(0xD6141920) // 84%
    val Obsidian800 = Color(0x9E1A2028) // 62%
    val Obsidian750 = Color(0x75222A33) // 46%
    val SheetSurface = Color(0xFA13171B) // 98% flush mobile bottom card sheet
    val ControlMatte = Color(0xFF222529)
    val Scrim = Color(0xC70A0D11) // 78%
    val HomeWallpaperScrim = Color(0x660B0F13) // 40% gentle readability scrim over user's wallpaper

    val InkPrimary = Color(0xFFF5F7FA)
    val InkSecondary = Color(0xFFB8BFC8)
    val InkTertiary = Color(0xFF767E88)
    val InkInverse = Color(0xFF0B0F13)

    val PureWhite = Color(0xFFFFFFFF)
    val PureBlack = Color(0xFF000000)
    val AccentIce = Color(0xFFD8DEE6)

    val BorderGlass = Color(0x24FFFFFF) // 14%
    val BorderGlassStrong = Color(0x3DFFFFFF) // 24%
    val BorderSubtle = Color(0x14FFFFFF) // 8%
    val IconRim = Color(0x38FFFFFF) // 22%
}

object NullSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val homeFavoriteGap = 26.dp
}

object NullRadii {
    val sm = 12.dp
    val md = 18.dp
    val lg = 24.dp
    val sheetTop = 28.dp
    val controlCapsule = 42.dp
    val pill = 999.dp
}

object NullFonts {
    val Sans = FontFamily.SansSerif
    val Mono = FontFamily.Monospace
    val Serif = FontFamily.Serif
}

private val NullColorScheme = darkColorScheme(
    primary = NullColors.PureWhite,
    onPrimary = NullColors.Obsidian950,
    secondary = NullColors.AccentIce,
    onSecondary = NullColors.Obsidian950,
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
        fontSize = 68.sp,
        lineHeight = 72.sp,
        letterSpacing = (-2.4).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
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
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = NullFonts.Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.5.sp,
        lineHeight = 22.sp,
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
