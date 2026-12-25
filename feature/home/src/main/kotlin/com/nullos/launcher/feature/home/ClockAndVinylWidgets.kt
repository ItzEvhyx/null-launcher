package com.nullos.launcher.feature.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.R
import com.nullos.launcher.core.designsystem.component.NullMonochromeColorFilter
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.domain.model.ClockStyle
import com.nullos.launcher.core.domain.model.GitHubContributions
import com.nullos.launcher.core.domain.model.MediaState
import com.nullos.launcher.core.domain.model.WeatherCondition
import com.nullos.launcher.core.domain.model.WeatherSnapshot
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun formatHourParts(time: LocalTime, use24Hour: Boolean): Pair<String, String> {
    val hPlain = if (use24Hour) {
        time.format(DateTimeFormatter.ofPattern("HH"))
    } else {
        time.format(DateTimeFormatter.ofPattern("h"))
    }
    val hPadded = if (use24Hour) {
        time.format(DateTimeFormatter.ofPattern("HH"))
    } else {
        time.format(DateTimeFormatter.ofPattern("hh"))
    }
    return hPlain to hPadded
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopWidgetPager(
    clockStyle: ClockStyle,
    use24HourClock: Boolean,
    weather: WeatherSnapshot,
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    githubContributions: GitHubContributions,
    onTapClock: () -> Unit,
    onLongPressClock: () -> Unit,
    onToggleMediaPlay: () -> Unit,
    onTapGitHub: () -> Unit,
    onLongPressGitHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val view = LocalView.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(208.dp),
        ) { page ->
            when (page) {
                0 -> {
                    LiveClockWidgetPage(
                        clockStyle = clockStyle,
                        use24HourClock = use24HourClock,
                        weather = weather,
                        onTapClock = onTapClock,
                        onLongPressClock = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onLongPressClock()
                        },
                    )
                }
                1 -> {
                    // Keep Music Player at its original compact 128dp height (do NOT scale up!)
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        RealVinylLyricsWidget(
                            mediaState = mediaState,
                            albumArt = albumArt,
                            onTapWidget = onToggleMediaPlay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(128.dp),
                        )
                    }
                }
                else -> {
                    // Keep GitHub Contributions widget at its original compact 128dp height (do NOT scale up!)
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        GitHubContributionsWidget(
                            data = githubContributions,
                            onTap = onTapGitHub,
                            onLongPress = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onLongPressGitHub()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(128.dp),
                        )
                    }
                }
            }
        }

        // Minimal 3-dot pager indicator (Clock · Vinyl · GitHub)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .width(if (selected) 16.dp else 5.dp)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(if (selected) NullColors.PureWhite else Color.White.copy(alpha = 0.30f))
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiveClockWidgetPage(
    clockStyle: ClockStyle,
    use24HourClock: Boolean,
    weather: WeatherSnapshot,
    onTapClock: () -> Unit,
    onLongPressClock: () -> Unit,
) {
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var nowDate by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowTime = LocalTime.now()
            nowDate = LocalDate.now()
            delay(15_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = onTapClock,
                onLongClick = onLongPressClock,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        ClockStyleRenderer(
            style = clockStyle,
            time = nowTime,
            date = nowDate,
            weather = weather,
            use24Hour = use24HourClock,
        )
    }
}

/**
 * Dense Monochrome GitHub Contributions Heatmap Widget (Page 3 of Top Widget Pager).
 * Scaled-down crisp grid squares under a soft dark overlay with the total contributions count on top.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GitHubContributionsWidget(
    data: GitHubContributions,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedCount = remember(data.totalLastYear) {
        if (data.totalLastYear > 0) {
            java.text.NumberFormat.getIntegerInstance(Locale.US).format(data.totalLastYear)
        } else {
            "—"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x8808080A))
            .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Scaled-down dense square contribution matrix
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            val rows = 7
            val gap = 1.6.dp.toPx()
            val maxCellPx = 9.8.dp.toPx()
            val cellByH = ((size.height - gap * (rows - 1)) / rows).coerceIn(4f, maxCellPx)
            val cols = kotlin.math.ceil(((size.width + gap) / (cellByH + gap)).toDouble()).toInt().coerceIn(18, 32)
            val cell = minOf(cellByH, ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(4f))
            val totalCells = cols * rows
            val paddedLevels = if (data.recentLevels.size >= totalCells) {
                data.recentLevels.takeLast(totalCells)
            } else {
                List(totalCells - data.recentLevels.size) { 0 } + data.recentLevels
            }

            val totalGridW = cols * cell + (cols - 1) * gap
            val totalGridH = rows * cell + (rows - 1) * gap
            val startX = (size.width - totalGridW) / 2f
            val startY = (size.height - totalGridH) / 2f
            val corner = 1.5.dp.toPx()

            for (c in 0 until cols) {
                for (r in 0 until rows) {
                    val idx = c * rows + r
                    val level = paddedLevels.getOrElse(idx) { 0 }
                    val tileColor = when (level) {
                        0 -> Color(0xFF1D1D1F)
                        1 -> Color(0xFF47474A)
                        2 -> Color(0xFF7D7D82)
                        3 -> Color(0xFFB8B8BD)
                        else -> Color(0xFFF0F0F2)
                    }
                    drawRoundRect(
                        color = tileColor,
                        topLeft = Offset(startX + c * (cell + gap), startY + r * (cell + gap)),
                        size = Size(cell, cell),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                }
            }
        }

        // Smooth dark overlay on top so the grid glows subtly beneath the contribution count
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xB8050507),
                            Color(0x88060608),
                            Color(0x52060608),
                        ),
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                if (data.username.isBlank()) {
                    Text(
                        text = "GitHub",
                        color = NullColors.PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        letterSpacing = (-0.4).sp,
                    )
                    Text(
                        text = "tap to link username",
                        color = NullColors.InkSecondary,
                        fontFamily = NullFonts.Mono,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.6.sp,
                    )
                } else {
                    Text(
                        text = formattedCount,
                        color = NullColors.PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        letterSpacing = (-0.8).sp,
                    )
                    Text(
                        text = "contributions",
                        color = NullColors.InkSecondary,
                        fontFamily = NullFonts.Mono,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }
    }
}

/**
 * Clean custom monochrome weather glyph.
 */
@Composable
fun WeatherGlyph(
    condition: WeatherCondition,
    tint: Color = NullColors.InkPrimary,
    size: Dp = 15.dp,
) {
    when (condition) {
        WeatherCondition.CLEAR -> {
            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = tint, modifier = Modifier.size(size))
        }
        WeatherCondition.STORM -> {
            Icon(Icons.Rounded.Thunderstorm, contentDescription = null, tint = tint, modifier = Modifier.size(size))
        }
        WeatherCondition.RAIN -> {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                drawCircle(color = tint, radius = w * 0.22f, center = Offset(w * 0.34f, h * 0.38f))
                drawCircle(color = tint, radius = w * 0.26f, center = Offset(w * 0.56f, h * 0.32f))
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.36f),
                    size = Size(w * 0.72f, h * 0.26f),
                    cornerRadius = CornerRadius(h * 0.15f, h * 0.15f),
                )
                val strokeW = (w * 0.09f).coerceAtLeast(1.4f)
                listOf(0.28f, 0.50f, 0.72f).forEach { xFrac ->
                    drawLine(
                        color = tint,
                        start = Offset(w * xFrac, h * 0.72f),
                        end = Offset(w * (xFrac - 0.08f), h * 0.94f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        WeatherCondition.PARTLY_CLOUDY -> {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                drawCircle(
                    color = tint.copy(alpha = 0.85f),
                    radius = w * 0.20f,
                    center = Offset(w * 0.72f, h * 0.28f),
                )
                drawCircle(color = tint, radius = w * 0.22f, center = Offset(w * 0.34f, h * 0.54f))
                drawCircle(color = tint, radius = w * 0.26f, center = Offset(w * 0.54f, h * 0.48f))
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.52f),
                    size = Size(w * 0.70f, h * 0.28f),
                    cornerRadius = CornerRadius(h * 0.16f, h * 0.16f),
                )
            }
        }
        WeatherCondition.CLOUDY, WeatherCondition.UNKNOWN -> {
            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = tint, modifier = Modifier.size(size))
        }
    }
}

@Composable
fun WeatherInlineChip(
    weather: WeatherSnapshot,
    compactMono: Boolean = false,
    tint: Color = NullColors.InkPrimary,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        WeatherGlyph(condition = weather.condition, tint = tint, size = if (compactMono) 13.dp else 15.dp)
        Text(
            text = weather.displayTemp,
            color = tint,
            fontFamily = if (compactMono) NullFonts.Mono else NullFonts.Sans,
            fontWeight = FontWeight.Medium,
            fontSize = if (compactMono) 11.5.sp else 13.5.sp,
        )
    }
}

@Composable
private fun ClockStyleRenderer(
    style: ClockStyle,
    time: LocalTime,
    date: LocalDate,
    weather: WeatherSnapshot,
    use24Hour: Boolean,
) {
    val (hPlain, hPadded) = formatHourParts(time, use24Hour)
    val mm = time.format(DateTimeFormatter.ofPattern("mm"))
    val dateShort = date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
    val dateUpper = date.format(DateTimeFormatter.ofPattern("EEE · MMM d", Locale.ENGLISH)).uppercase()

    when (style) {
        ClockStyle.MINIMAL -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "$hPlain:$mm",
                    color = NullColors.InkPrimary,
                    fontWeight = FontWeight.Light,
                    fontSize = 86.sp,
                    lineHeight = 90.sp,
                    letterSpacing = (-3.0).sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(text = "$dateShort  ·", color = NullColors.InkSecondary, fontWeight = FontWeight.Medium, fontSize = 15.5.sp)
                    WeatherInlineChip(weather)
                }
            }
        }

        ClockStyle.SPLIT_FLAP -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(hPadded, mm).forEach { digits ->
                        Box(
                            modifier = Modifier
                                .size(width = 112.dp, height = 104.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(NullColors.Obsidian850)
                                .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = digits,
                                color = NullColors.PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 62.sp,
                                letterSpacing = (-1.2).sp,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(Color.Black.copy(alpha = 0.85f))
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(text = "$dateUpper  ·", color = NullColors.InkSecondary, fontFamily = NullFonts.Mono, fontSize = 13.sp)
                    WeatherInlineChip(weather, compactMono = true)
                }
            }
        }

        ClockStyle.DOT_MATRIX -> {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DotMatrixTimeDisplay(hh = hPadded, mm = mm, widthDp = 264.dp, heightDp = 76.dp, cellPx = 14.5f, dotRadius = 4.6f)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(text = "$dateUpper  ·", color = NullColors.InkSecondary, fontFamily = NullFonts.Mono, fontSize = 13.sp)
                    WeatherInlineChip(weather, compactMono = true)
                }
            }
        }

        ClockStyle.EDITORIAL -> {
            val hourWord = hourToWord(time.hour)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = hourWord,
                        color = NullColors.PureWhite,
                        fontFamily = NullFonts.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 58.sp,
                    )
                    Text(
                        text = mm,
                        color = NullColors.InkSecondary,
                        fontWeight = FontWeight.Light,
                        fontSize = 44.sp,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(
                        text = date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)) + "  ·",
                        color = NullColors.InkSecondary,
                        fontSize = 15.sp,
                    )
                    WeatherInlineChip(weather)
                }
            }
        }

        ClockStyle.SWISS_TALL -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "$hPlain:$mm",
                    color = NullColors.PureWhite,
                    fontWeight = FontWeight.Black,
                    fontSize = 90.sp,
                    lineHeight = 90.sp,
                    letterSpacing = (-3.8).sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(text = "$dateUpper  ·", color = NullColors.InkSecondary, fontFamily = NullFonts.Mono, fontSize = 13.sp, letterSpacing = 1.sp)
                    WeatherInlineChip(weather, compactMono = true)
                }
            }
        }

        ClockStyle.RADIAL -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                RadialClockDial(text = "$hPlain:$mm", dialSize = 132.dp, fontSizeSp = 22f)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(text = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)), color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 21.sp)
                    Text(text = date.format(DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)), color = NullColors.InkSecondary, fontSize = 16.sp)
                    WeatherInlineChip(weather)
                }
            }
        }

        ClockStyle.SERIF_STACK -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy((-10).dp)) {
                    Text(text = hPadded, color = NullColors.PureWhite, fontFamily = NullFonts.Serif, fontSize = 64.sp, lineHeight = 62.sp)
                    Text(text = mm, color = NullColors.InkSecondary, fontFamily = NullFonts.Serif, fontSize = 64.sp, lineHeight = 62.sp)
                }
                Box(modifier = Modifier.width(1.dp).height(94.dp).background(NullColors.BorderGlassStrong))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = dateShort, color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 16.5.sp)
                    WeatherInlineChip(weather)
                }
            }
        }

        ClockStyle.WEEK_STRIP -> {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(text = "$hPlain:$mm", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 64.sp, lineHeight = 66.sp)
                    Box(modifier = Modifier.padding(bottom = 10.dp)) { WeatherInlineChip(weather) }
                }
                val days = listOf(
                    DayOfWeek.MONDAY to "M",
                    DayOfWeek.TUESDAY to "T",
                    DayOfWeek.WEDNESDAY to "W",
                    DayOfWeek.THURSDAY to "T",
                    DayOfWeek.FRIDAY to "F",
                    DayOfWeek.SATURDAY to "S",
                    DayOfWeek.SUNDAY to "S",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    days.forEach { (dow, label) ->
                        val isToday = dow == date.dayOfWeek
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (isToday) NullColors.PureWhite else Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = if (isToday) NullColors.PureBlack else NullColors.InkSecondary,
                                fontFamily = NullFonts.Mono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                    Text(
                        text = date.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)),
                        color = NullColors.InkSecondary,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * Genuine distinct visual miniature preview for each of the 8 Clock Styles (respects 12hr/24hr format).
 */
@Composable
fun ClockStyleMiniPreview(
    style: ClockStyle,
    time: LocalTime,
    date: LocalDate,
    weather: WeatherSnapshot,
    use24Hour: Boolean,
) {
    val (hPlain, hPadded) = formatHourParts(time, use24Hour)
    val mm = time.format(DateTimeFormatter.ofPattern("mm"))
    val shortDate = date.format(DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            when (style) {
                ClockStyle.MINIMAL -> {
                    Text(
                        text = "$hPlain:$mm",
                        color = NullColors.PureWhite,
                        fontWeight = FontWeight.Light,
                        fontSize = 28.sp,
                        letterSpacing = (-1.2).sp,
                    )
                }
                ClockStyle.SPLIT_FLAP -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(hPadded, mm).forEach { digits ->
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = digits, color = NullColors.PureWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.Black))
                            }
                        }
                    }
                }
                ClockStyle.DOT_MATRIX -> {
                    DotMatrixTimeDisplay(hh = hPadded, mm = mm, widthDp = 124.dp, heightDp = 38.dp, cellPx = 7.4f, dotRadius = 2.25f)
                }
                ClockStyle.EDITORIAL -> {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = hourToWord(time.hour),
                            color = NullColors.PureWhite,
                            fontFamily = NullFonts.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 24.sp,
                        )
                        Text(
                            text = mm,
                            color = NullColors.InkSecondary,
                            fontWeight = FontWeight.Light,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                }
                ClockStyle.SWISS_TALL -> {
                    Text(
                        text = "$hPlain:$mm",
                        color = NullColors.PureWhite,
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                        letterSpacing = (-2).sp,
                    )
                }
                ClockStyle.RADIAL -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadialClockDial(text = "$hPlain:$mm", dialSize = 42.dp, fontSizeSp = 8.5f)
                        Text(text = shortDate, color = NullColors.InkSecondary, fontSize = 11.sp)
                    }
                }
                ClockStyle.SERIF_STACK -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy((-4).dp)) {
                            Text(text = hPadded, color = NullColors.PureWhite, fontFamily = NullFonts.Serif, fontSize = 20.sp, lineHeight = 20.sp)
                            Text(text = mm, color = NullColors.InkSecondary, fontFamily = NullFonts.Serif, fontSize = 20.sp, lineHeight = 20.sp)
                        }
                        Box(modifier = Modifier.width(1.dp).height(30.dp).background(NullColors.BorderGlassStrong))
                        Text(text = shortDate, color = NullColors.InkSecondary, fontSize = 11.sp)
                    }
                }
                ClockStyle.WEEK_STRIP -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "$hPlain:$mm", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, ch ->
                                val isToday = idx + 1 == date.dayOfWeek.value
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(if (isToday) NullColors.PureWhite else Color.White.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = ch,
                                        color = if (isToday) NullColors.PureBlack else NullColors.InkTertiary,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = "$shortDate ·", color = NullColors.InkSecondary, fontSize = 10.5.sp)
            WeatherInlineChip(weather, compactMono = true, tint = NullColors.InkSecondary)
        }
    }
}

@Composable
private fun RadialClockDial(
    text: String,
    dialSize: Dp,
    fontSizeSp: Float,
) {
    Box(modifier = Modifier.size(dialSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f - 2f
            val majorLen = (r * 0.17f).coerceAtLeast(3f)
            val minorLen = (r * 0.09f).coerceAtLeast(1.8f)
            for (i in 0 until 24) {
                val angle = (i * 15.0 - 90.0) * PI / 180.0
                val major = i % 6 == 0
                val len = if (major) majorLen else minorLen
                val sx = cx + (r - len) * cos(angle).toFloat()
                val sy = cy + (r - len) * sin(angle).toFloat()
                val ex = cx + r * cos(angle).toFloat()
                val ey = cy + r * sin(angle).toFloat()
                drawLine(
                    color = Color.White.copy(alpha = if (major) 0.85f else 0.28f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (major) 2f else 1f,
                )
            }
        }
        Text(
            text = text,
            color = NullColors.PureWhite,
            fontFamily = NullFonts.Mono,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
        )
    }
}

/**
 * Real grooved black vinyl record covered 50% on the left by the cropped album cover sleeve,
 * spinning smoothly while playing, beside real Times-style serif lyrics/track readout.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RealVinylLyricsWidget(
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    onTapWidget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotationState = if (mediaState.isPlaying) {
        val infinite = rememberInfiniteTransition(label = "vinylSpin")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart),
            label = "vinylDeg",
        )
    } else null

    Row(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(onClick = onTapWidget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .width(106.dp)
                .height(114.dp)
                .clipToBounds(),
        ) {
            Image(
                painter = painterResource(id = R.drawable.vinyl_record_disc),
                contentDescription = "Vinyl Record",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(114.dp)
                    .offset(x = (-12).dp, y = 0.dp)
                    .graphicsLayer { rotationZ = rotationState?.value ?: 0f },
            )

            Box(
                modifier = Modifier
                    .width(45.dp)
                    .height(114.dp)
                    .shadow(elevation = 8.dp, shape = RoundedCornerShape(5.dp))
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF1A1A1C))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center,
            ) {
                // Show artwork when actively playing or paused on an active track; stay completely empty when idle
                val hasTrack = mediaState.isPlaying || (mediaState.hasActiveSession && mediaState.title.isNotBlank())
                if (hasTrack && albumArt != null) {
                    Image(
                        bitmap = albumArt,
                        contentDescription = mediaState.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = NullMonochromeColorFilter,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        val hasActiveTrack = mediaState.isPlaying || (mediaState.hasActiveSession && mediaState.title.isNotBlank())
        val lyricShadow = remember {
            Shadow(
                color = Color.Black.copy(alpha = 0.78f),
                offset = Offset(0f, 1.5f),
                blurRadius = 8f,
            )
        }
        if (!hasActiveTrack) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Nothing is playing right now",
                    color = Color.White.copy(alpha = 0.84f),
                    fontFamily = NullFonts.Serif,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = lyricShadow),
                )
            }
        } else {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Song title + smaller artist name on the SAME row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = mediaState.title.ifBlank { "Playing" },
                        color = NullColors.PureWhite,
                        fontFamily = NullFonts.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = lyricShadow),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (mediaState.artist.isNotBlank()) {
                        Text(
                            text = mediaState.artist,
                            color = Color.White.copy(alpha = 0.82f),
                            fontFamily = NullFonts.Serif,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = lyricShadow),
                        )
                    }
                }

                // Live synced song lyrics right below
                val lyricLines = mediaState.lyricsLines.filter {
                    it.isNotBlank() &&
                        !it.equals(mediaState.title, ignoreCase = true) &&
                        !it.equals(mediaState.artist, ignoreCase = true)
                }
                if (lyricLines.isNotEmpty()) {
                    lyricLines.take(3).forEachIndexed { idx, line ->
                        Text(
                            text = line,
                            color = when (idx) {
                                0 -> NullColors.PureWhite.copy(alpha = 0.96f)
                                1 -> Color.White.copy(alpha = 0.82f)
                                else -> Color.White.copy(alpha = 0.68f)
                            },
                            fontFamily = NullFonts.Serif,
                            fontSize = when (idx) {
                                0 -> 13.5.sp
                                1 -> 12.sp
                                else -> 11.sp
                            },
                            lineHeight = 16.5.sp,
                            maxLines = if (idx == 0) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = lyricShadow),
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "Syncing lyrics…",
                            color = Color.White.copy(alpha = 0.76f),
                            fontFamily = NullFonts.Serif,
                            fontSize = 12.sp,
                            maxLines = 1,
                            style = TextStyle(shadow = lyricShadow),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DotMatrixTimeDisplay(
    hh: String,
    mm: String,
    widthDp: Dp,
    heightDp: Dp,
    cellPx: Float,
    dotRadius: Float,
) {
    val glyphs = remember {
        mapOf(
            '0' to listOf("111", "101", "101", "101", "111"),
            '1' to listOf("010", "110", "010", "010", "111"),
            '2' to listOf("111", "001", "111", "100", "111"),
            '3' to listOf("111", "001", "111", "001", "111"),
            '4' to listOf("101", "101", "111", "001", "001"),
            '5' to listOf("111", "100", "111", "001", "111"),
            '6' to listOf("111", "100", "111", "101", "111"),
            '7' to listOf("111", "001", "001", "010", "010"),
            '8' to listOf("111", "101", "111", "101", "111"),
            '9' to listOf("111", "101", "111", "001", "111"),
            ':' to listOf("0", "1", "0", "1", "0"),
        )
    }
    val text = "$hh:$mm"
    Canvas(modifier = Modifier.width(widthDp).height(heightDp)) {
        val scale = density / 3f
        val cell = cellPx * scale.coerceAtLeast(0.8f)
        val dot = dotRadius * scale.coerceAtLeast(0.8f)
        var cursorX = 0f
        text.forEach { ch ->
            val matrix = glyphs[ch] ?: return@forEach
            val cols = matrix.first().length
            for (r in matrix.indices) {
                for (c in 0 until cols) {
                    val lit = matrix[r][c] == '1'
                    drawRoundRect(
                        color = if (lit) Color.White else Color.White.copy(alpha = 0.12f),
                        topLeft = Offset(cursorX + c * cell, r * cell),
                        size = Size(dot * 2.1f, dot * 2.1f),
                        cornerRadius = CornerRadius(dot * 0.65f, dot * 0.65f),
                    )
                }
            }
            cursorX += (cols + 1.05f) * cell
        }
    }
}

private fun hourToWord(hour24: Int): String {
    val h12 = when (val m = hour24 % 12) {
        0 -> 12
        else -> m
    }
    return listOf(
        "twelve", "one", "two", "three", "four", "five",
        "six", "seven", "eight", "nine", "ten", "eleven", "twelve"
    )[h12]
}
