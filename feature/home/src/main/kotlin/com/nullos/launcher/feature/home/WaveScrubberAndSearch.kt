package com.nullos.launcher.feature.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.domain.model.AlphabetIndex
import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.physics.WaveMath
import com.nullos.launcher.core.domain.usecase.SearchAppsUseCase

/**
 * UX-08A · 120Hz Concave Gaussian Wave Alphabet Scrubber & Live A-Z Overlay.
 * All wave transforms execute in Modifier.graphicsLayer {} with zero layout thrash.
 */
@Composable
fun WaveAlphabetScrubberOverlay(
    alphabetIndex: AlphabetIndex,
    initialLetter: Char?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    onLaunchApp: (ComponentKey) -> Unit,
    onOpenSearch: () -> Unit,
    onDismiss: () -> Unit,
) {
    val letters = alphabetIndex.letters
    if (letters.isEmpty()) {
        onDismiss()
        return
    }

    val view = LocalView.current
    val density = LocalDensity.current
    var railHeightPx by remember { mutableFloatStateOf(1f) }
    var touchY by remember { mutableStateOf<Float?>(null) }
    var isScrubbing by remember { mutableStateOf(false) }
    var activeIndex by remember(letters, initialLetter) {
        val idx = initialLetter?.let { letters.indexOf(it) }?.takeIf { it >= 0 } ?: (letters.size / 2)
        mutableIntStateOf(idx)
    }

    val engagement by animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        label = "waveEngagement",
    )

    val sigmaPx = with(density) { 68.dp.toPx() }
    val maxShiftPx = with(density) { 58.dp.toPx() }

    val activeLetter = letters.getOrElse(activeIndex) { letters.first() }
    val bucketApps = remember(alphabetIndex, activeLetter) {
        alphabetIndex.buckets.firstOrNull { it.letter == activeLetter }?.apps.orEmpty()
    }

    fun updateFromY(y: Float) {
        touchY = y
        val step = (railHeightPx / letters.size.coerceAtLeast(1)).coerceAtLeast(1f)
        val idx = (y / step).toInt().coerceIn(0, letters.lastIndex)
        if (idx != activeIndex) {
            activeIndex = idx
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.Obsidian950.copy(alpha = 0.78f))
            .clickable(onClick = onDismiss)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Left side: Active letter header + filtered scaled-up 36dp circular monochrome apps
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 26.dp, end = 94.dp, top = 36.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = activeLetter.toString(),
                    color = NullColors.PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp,
                )
                Text(
                    text = "${bucketApps.size} APPS · THUMB SCRUBBING",
                    color = NullColors.InkTertiary,
                    fontFamily = NullFonts.Mono,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.sp,
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(24.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(bucketApps, key = { it.key.stableId }) { app ->
                    var bmp by remember(app.key.stableId) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchApp(app.key) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        MonochromeCircleAppIcon(bitmap = bmp, fallbackLetter = app.displayLabel, size = 36.dp)
                        Text(
                            text = app.displayLabel,
                            color = NullColors.InkPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 19.sp,
                        )
                    }
                }
            }
        }

        // Right-edge Concave Wave Alphabet Rail
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.76f)
                .width(78.dp)
                .padding(end = 10.dp)
                .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(letters) {
                    detectTapGestures { offset ->
                        isScrubbing = true
                        updateFromY(offset.y)
                    }
                }
                .pointerInput(letters) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isScrubbing = true
                            updateFromY(offset.y)
                        },
                        onDragEnd = { isScrubbing = false },
                        onDragCancel = { isScrubbing = false },
                        onDrag = { change, _ ->
                            change.consume()
                            updateFromY(change.position.y)
                        },
                    )
                },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            val step = railHeightPx / letters.size.coerceAtLeast(1)
            val effectiveTouchY = touchY ?: ((activeIndex + 0.5f) * step)
            letters.forEachIndexed { idx, ch ->
                val centerY = (idx + 0.5f) * step
                val wave = WaveMath.compute(
                    touchY = effectiveTouchY,
                    itemCenterY = centerY,
                    engagement = engagement,
                    sigmaPx = sigmaPx,
                    maxShiftPx = maxShiftPx,
                )
                val isActive = idx == activeIndex
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = wave.translationX
                            scaleX = wave.scale
                            scaleY = wave.scale
                            alpha = wave.alpha
                        }
                        .then(
                            if (isActive) {
                                Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ch.toString(),
                        color = if (isActive) NullColors.PureWhite else NullColors.InkSecondary,
                        fontFamily = NullFonts.Mono,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        // Bottom Search Bar trigger to switch smoothly into typing mode (UX-08B)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .clip(CircleShape)
                .background(NullColors.Obsidian850)
                .border(1.dp, NullColors.BorderGlassStrong, CircleShape)
                .clickable(onClick = onOpenSearch)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(18.dp))
                Text(text = "Search apps or the web...", color = NullColors.InkTertiary, fontSize = 14.sp)
            }
            Text(text = "✕", color = NullColors.InkSecondary, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onDismiss))
        }
    }
}

/**
 * UX-08B · Hybrid Local App + Web Search Overlay.
 */
@Composable
fun HybridSearchOverlay(
    allApps: List<AppEntry>,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    onLaunchApp: (ComponentKey) -> Unit,
    onWebSearch: (String) -> Unit,
    onOpenNullSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val searchUseCase = remember { SearchAppsUseCase() }
    val result = remember(query, allApps) { searchUseCase(query, allApps) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.Obsidian950.copy(alpha = 0.88f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (query.isBlank()) "ALL APPS (${result.matchedApps.size})" else "SEARCH RESULTS",
                color = NullColors.InkTertiary,
                fontFamily = NullFonts.Mono,
                fontSize = 10.5.sp,
                letterSpacing = 1.sp,
            )

            if (result.openNullSettingsHint) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, NullColors.BorderGlassStrong, RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onOpenNullSettings()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(20.dp))
                    Text(text = "Open Null Settings Hub", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(result.matchedApps.take(30), key = { it.key.stableId }) { app ->
                    var bmp by remember(app.key.stableId) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onLaunchApp(app.key)
                                onDismiss()
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        MonochromeCircleAppIcon(bitmap = bmp, fallbackLetter = app.displayLabel, size = 34.dp)
                        Text(text = app.displayLabel, color = NullColors.InkPrimary, fontWeight = FontWeight.Medium, fontSize = 17.5.sp)
                    }
                }
            }

            // Hybrid Web Search suggestion card (triggers Browser Picker on first web search)
            result.webSearchQuery?.let { webQ ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(NullColors.Obsidian850)
                        .border(1.dp, NullColors.BorderGlassStrong, RoundedCornerShape(18.dp))
                        .clickable { onWebSearch(webQ) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Search web: “$webQ”",
                                color = NullColors.PureWhite,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NullColors.PureWhite)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(text = "Web ↵", color = NullColors.PureBlack, fontFamily = NullFonts.Mono, fontWeight = FontWeight.Medium, fontSize = 10.5.sp)
                        }
                    }
                    Text(
                        text = "Opens in your selected browser (prompts picker on first search)",
                        color = NullColors.InkTertiary,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }

        // Focused Bottom Search Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .clip(CircleShape)
                .background(NullColors.Obsidian850)
                .border(1.5.dp, Color.White.copy(alpha = 0.48f), CircleShape)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(18.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                cursorBrush = SolidColor(NullColors.PureWhite),
                textStyle = TextStyle(color = NullColors.PureWhite, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        val topApp = result.matchedApps.firstOrNull()
                        if (topApp != null && query.trim().length <= 14 && topApp.displayLabel.lowercase().startsWith(query.trim().lowercase())) {
                            onLaunchApp(topApp.key)
                            onDismiss()
                        } else if (query.isNotBlank()) {
                            onWebSearch(query.trim())
                        }
                    }
                ),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(text = "Search apps or the web...", color = NullColors.InkTertiary, fontSize = 15.sp)
                    }
                    inner()
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close search",
                tint = NullColors.InkSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onDismiss),
            )
        }
    }
}
