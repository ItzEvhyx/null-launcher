package com.nullos.launcher.feature.home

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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Grain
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.R
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.domain.model.ClockStyle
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopWidgetPager(
    clockStyle: ClockStyle,
    weather: WeatherSnapshot,
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    onLongPressClock: () -> Unit,
    onToggleMediaPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var nowDate by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowTime = LocalTime.now()
            nowDate = LocalDate.now()
            delay(15_000L)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
        ) { page ->
            if (page == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onLongPressClock,
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    ClockStyleRenderer(
                        style = clockStyle,
                        time = nowTime,
                        date = nowDate,
                        weather = weather,
                    )
                }
            } else {
                RealVinylLyricsWidget(
                    mediaState = mediaState,
                    albumArt = albumArt,
                    onTapWidget = onToggleMediaPlay,
                )
            }
        }

        // Dot-only pagination indicator (zero "swipe for..." text label per user spec)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(2) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .width(if (selected) 16.dp else 5.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (selected) NullColors.PureWhite else Color.White.copy(alpha = 0.34f))
                )
            }
        }
    }
}

@Composable
private fun WeatherInlineChip(weather: WeatherSnapshot, compactMono: Boolean = false) {
    val icon = when (weather.condition) {
        WeatherCondition.CLEAR -> Icons.Rounded.WbSunny
        WeatherCondition.RAIN -> Icons.Rounded.Grain
        WeatherCondition.STORM -> Icons.Rounded.Thunderstorm
        else -> Icons.Rounded.Cloud
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NullColors.InkPrimary,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = weather.displayTemp,
            color = NullColors.InkPrimary,
            fontFamily = if (compactMono) NullFonts.Mono else NullFonts.Sans,
            fontWeight = FontWeight.Medium,
            fontSize = if (compactMono) 12.sp else 14.sp,
        )
    }
}

@Composable
private fun ClockStyleRenderer(
    style: ClockStyle,
    time: LocalTime,
    date: LocalDate,
    weather: WeatherSnapshot,
) {
    val hh = time.format(DateTimeFormatter.ofPattern("HH"))
    val mm = time.format(DateTimeFormatter.ofPattern("mm"))
    val dateShort = date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
    val dateUpper = date.format(DateTimeFormatter.ofPattern("EEE · MMM d", Locale.ENGLISH)).uppercase()

    when (style) {
        ClockStyle.MINIMAL -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$hh:$mm",
                    color = NullColors.InkPrimary,
                    fontWeight = FontWeight.Light,
                    fontSize = 68.sp,
                    lineHeight = 72.sp,
                    letterSpacing = (-2.4).sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = "$dateShort  ·", color = NullColors.InkSecondary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    WeatherInlineChip(weather)
                }
            }
        }

        ClockStyle.SPLIT_FLAP -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(hh, mm).forEach { digits ->
                        Box(
                            modifier = Modifier
                                .size(width = 92.dp, height = 84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NullColors.Obsidian850)
                                .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = digits,
                                color = NullColors.PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 52.sp,
                                letterSpacing = (-1).sp,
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = "$dateUpper  ·", color = NullColors.InkSecondary, fontFamily = NullFonts.Mono, fontSize = 11.5.sp)
                    WeatherInlineChip(weather, compactMono = true)
                }
            }
        }

        ClockStyle.DOT_MATRIX -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DotMatrixTimeDisplay(hh = hh, mm = mm)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = "$dateUpper  ·", color = NullColors.InkSecondary, fontFamily = NullFonts.Mono, fontSize = 11.5.sp)
                    WeatherInlineChip(weather, compactMono = true)
                }
            }
        }

        ClockStyle.EDITORIAL -> {
            val hourWord = hourToWord(time.hour)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = hourWord,
                        color = NullColors.PureWhite,
                        fontFamily = NullFonts.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 46.sp,
                    )
                    Text(
                        text = mm,
                        color = NullColors.InkSecondary,
                        fontWeight = FontWeight.Light,
                        fontSize = 36.sp,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)) + "  ·",
                        color = NullColors.InkSecondary,
                        fontSize = 13.5.sp,
                    )
                    WeatherInlineChip(weather)
                }
            }
        }

        ClockStyle.SWISS_TALL -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$hh:$mm",
                    color = NullColors.PureWhite,
                    fontWeight = FontWeight.Black,
                    fontSize = 72.sp,
                    lineHeight = 72.sp,
                    letterSpacing = (-3.5).sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = "$dateUpper  ·", color = NullColors.InkSecondary, fontFamily = NullFonts.Mono, fontSize = 11.5.sp, letterSpacing = 1.sp)
                    WeatherInlineChip(weather, compactMono = true)
                }
            }
        }

        ClockStyle.RADIAL -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.minDimension / 2f - 4f
                        for (i in 0 until 24) {
                            val angle = (i * 15.0 - 90.0) * PI / 180.0
                            val major = i % 6 == 0
                            val len = if (major) 9f else 5f
                            val sx = cx + (r - len) * cos(angle).toFloat()
                            val sy = cy + (r - len) * sin(angle).toFloat()
                            val ex = cx + r * cos(angle).toFloat()
                            val ey = cy + r * sin(angle).toFloat()
                            drawLine(
                                color = Color.White.copy(alpha = if (major) 0.85f else 0.28f),
                                start = Offset(sx, sy),
                                end = Offset(ex, ey),
                                strokeWidth = if (major) 2.2f else 1.2f,
                            )
                        }
                    }
                    Text(
                        text = "$hh:$mm",
                        color = NullColors.PureWhite,
                        fontFamily = NullFonts.Mono,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)), color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Text(text = date.format(DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)), color = NullColors.InkSecondary, fontSize = 14.sp)
                    WeatherInlineChip(weather)
                }
            }
        }

        ClockStyle.SERIF_STACK -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy((-8).dp)) {
                    Text(text = hh, color = NullColors.PureWhite, fontFamily = NullFonts.Serif, fontSize = 52.sp, lineHeight = 50.sp)
                    Text(text = mm, color = NullColors.InkSecondary, fontFamily = NullFonts.Serif, fontSize = 52.sp, lineHeight = 50.sp)
                }
                Box(modifier = Modifier.width(1.dp).height(72.dp).background(NullColors.BorderGlassStrong))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = dateShort, color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    WeatherInlineChip(weather)
                }
            }
        }

        ClockStyle.WEEK_STRIP -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(text = "$hh:$mm", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 48.sp, lineHeight = 50.sp)
                    Box(modifier = Modifier.padding(bottom = 8.dp)) { WeatherInlineChip(weather) }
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
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isToday) NullColors.PureWhite else Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = if (isToday) NullColors.PureBlack else NullColors.InkSecondary,
                                fontFamily = NullFonts.Mono,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                            )
                        }
                    }
                    Text(
                        text = date.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)),
                        color = NullColors.InkSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * Real grooved black vinyl record covered EXACTLY 50% on the left by the cropped album cover sleeve,
 * leaving the right 50% semicircle + white center label & spindle hole exposed beside live serif lyrics.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RealVinylLyricsWidget(
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    onTapWidget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val monoFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }

    Row(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(onClick = onTapWidget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Exact 50%-covered vinyl geometry: 118dp vinyl centered right on the 46dp sleeve edge!
        Box(
            modifier = Modifier
                .width(108.dp)
                .height(118.dp)
                .clipToBounds(),
        ) {
            // 118x118 real glossy grooved vinyl offset at x = 46 - 59 = -13dp so left 50% sits behind sleeve!
            Image(
                painter = painterResource(id = R.drawable.vinyl_record_disc),
                contentDescription = "Vinyl Record",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(118.dp)
                    .offset(x = (-13).dp, y = 0.dp),
            )

            // Cropped album sleeve covering exact left 50% of the vinyl (width = 46dp)
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(118.dp)
                    .shadow(elevation = 8.dp, shape = RoundedCornerShape(5.dp))
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFFE8EDF2))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (albumArt != null) {
                    Image(
                        bitmap = albumArt,
                        contentDescription = mediaState.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = monoFilter,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = mediaState.artist.replace(" ", "\n"),
                        color = Color(0xFF1A2129),
                        fontFamily = NullFonts.Serif,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp),
                    )
                }
            }
        }

        // Right-side serif lyrics / track readout
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            mediaState.lyricsLines.take(4).forEachIndexed { idx, line ->
                Text(
                    text = line,
                    color = when (idx) {
                        0 -> NullColors.PureWhite
                        1 -> NullColors.InkSecondary
                        else -> NullColors.InkTertiary
                    },
                    fontFamily = NullFonts.Serif,
                    fontSize = when (idx) {
                        0 -> 16.sp
                        1 -> 14.sp
                        else -> 12.5.sp
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DotMatrixTimeDisplay(hh: String, mm: String) {
    val glyphs = mapOf(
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
    val text = "$hh:$mm"
    Canvas(modifier = Modifier.width(210.dp).height(62.dp)) {
        val cell = 11.5f
        val dotR = 3.6f
        var cursorX = 0f
        text.forEach { ch ->
            val matrix = glyphs[ch] ?: return@forEach
            val cols = matrix.first().length
            for (r in matrix.indices) {
                for (c in 0 until cols) {
                    val lit = matrix[r][c] == '1'
                    drawRoundRect(
                        color = if (lit) Color.White else Color.White.copy(alpha = 0.10f),
                        topLeft = Offset(cursorX + c * cell, r * cell),
                        size = Size(dotR * 2.2f, dotR * 2.2f),
                        cornerRadius = CornerRadius(2.5f, 2.5f),
                    )
                }
            }
            cursorX += (cols + 1.1f) * cell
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
