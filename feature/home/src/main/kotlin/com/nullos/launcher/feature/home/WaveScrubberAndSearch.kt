package com.nullos.launcher.feature.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.domain.model.AlphabetIndex
import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.BrowserApp
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.model.WebSearchPreview
import com.nullos.launcher.core.domain.physics.WaveMath
import com.nullos.launcher.core.domain.usecase.SearchAppsUseCase
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Niagara-style 120Hz Concave Gaussian Wave Scrubber Overlay.
 */
@Composable
fun WaveAlphabetScrubberOverlay(
    alphabetIndex: AlphabetIndex,
    initialActiveIndex: Int = 0,
    externalRootTouchY: Float?,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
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
    var railTopInRoot by remember { mutableFloatStateOf(0f) }
    var railHeightPx by remember { mutableFloatStateOf(1f) }
    var localTouchY by remember { mutableStateOf<Float?>(null) }
    var internalScrubbing by remember { mutableStateOf(false) }
    var activeIndex by remember(letters, initialActiveIndex) {
        mutableIntStateOf(initialActiveIndex.coerceIn(0, letters.lastIndex))
    }

    LaunchedEffect(externalRootTouchY, railTopInRoot, railHeightPx, letters) {
        if (externalRootTouchY != null && railHeightPx > 1f) {
            val localY = (externalRootTouchY - railTopInRoot).coerceIn(0f, railHeightPx)
            localTouchY = localY
            val step = (railHeightPx / letters.size.coerceAtLeast(1)).coerceAtLeast(1f)
            val idx = (localY / step).toInt().coerceIn(0, letters.lastIndex)
            if (idx != activeIndex) {
                activeIndex = idx
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    val isActivelyScrubbing = externalRootTouchY != null || internalScrubbing
    val engagement by animateFloatAsState(
        targetValue = if (isActivelyScrubbing) 1f else 0.45f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f),
        label = "waveEngagement",
    )

    val sigmaPx = with(density) { 74.dp.toPx() }
    val maxShiftPx = with(density) { 64.dp.toPx() }

    val activeLetter = letters.getOrElse(activeIndex) { letters.first() }
    val bucketApps = remember(alphabetIndex, activeLetter) {
        alphabetIndex.buckets.firstOrNull { it.letter == activeLetter }?.apps.orEmpty()
    }

    fun updateFromLocalY(y: Float) {
        val clamped = y.coerceIn(0f, railHeightPx)
        localTouchY = clamped
        val step = (railHeightPx / letters.size.coerceAtLeast(1)).coerceAtLeast(1f)
        val idx = (clamped / step).toInt().coerceIn(0, letters.lastIndex)
        if (idx != activeIndex) {
            activeIndex = idx
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xBA050505), Color(0xC6040404), Color(0xBE050505))
                )
            )
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .pointerInput(Unit) {
                var totalX = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalX = 0f },
                    onHorizontalDrag = { _, drag -> totalX += drag },
                    onDragEnd = { if (totalX > 100f) onDismiss() },
                )
            }
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.dp, end = 96.dp, top = 26.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = activeLetter.toString(),
                color = NullColors.PureWhite,
                fontWeight = FontWeight.Light,
                fontSize = 46.sp,
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(bucketApps, key = { it.key.stableId }) { app ->
                    var bmp by remember(app.key.stableId) { mutableStateOf(getCachedIcon(app.key)) }
                    if (bmp == null) {
                        LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchApp(app.key) }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        MonochromeCircleAppIcon(bitmap = bmp, fallbackLetter = app.displayLabel, size = 30.dp)
                        Text(
                            text = app.displayLabel,
                            color = NullColors.InkPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        val step = railHeightPx / letters.size.coerceAtLeast(1)
        val effectiveTouchY = localTouchY ?: ((activeIndex + 0.5f) * step)
        AnimatedVisibility(
            visible = isActivelyScrubbing,
            enter = fadeIn(spring(stiffness = 700f)),
            exit = fadeOut(spring(stiffness = 650f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 96.dp),
        ) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = 0,
                            y = (railTopInRoot + effectiveTouchY - 120f).roundToInt().coerceAtLeast(24),
                        )
                    }
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, NullColors.BorderGlassStrong, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeLetter.toString(),
                    color = NullColors.PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.76f)
                .width(72.dp)
                .padding(end = 10.dp)
                .onGloballyPositioned { coords ->
                    railTopInRoot = coords.positionInRoot().y
                    railHeightPx = coords.size.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(letters) {
                    detectTapGestures { offset ->
                        internalScrubbing = true
                        updateFromLocalY(offset.y)
                        internalScrubbing = false
                    }
                }
                .pointerInput(letters) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            internalScrubbing = true
                            updateFromLocalY(offset.y)
                        },
                        onDragEnd = { internalScrubbing = false },
                        onDragCancel = { internalScrubbing = false },
                        onDrag = { change, _ ->
                            change.consume()
                            updateFromLocalY(change.position.y)
                        },
                    )
                },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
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
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.dp, NullColors.BorderGlassStrong, CircleShape)
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ch.toString(),
                        color = if (isActive) NullColors.PureWhite else NullColors.InkSecondary,
                        fontFamily = NullFonts.Mono,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .clip(CircleShape)
                .background(NullColors.Obsidian850)
                .border(1.dp, NullColors.BorderGlassStrong, CircleShape)
                .clickable(onClick = onOpenSearch)
                .padding(horizontal = 18.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(18.dp))
                Text(text = "Search", color = NullColors.InkTertiary, fontSize = 14.sp)
            }
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = NullColors.InkSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onDismiss),
            )
        }
    }
}

/**
 * Hybrid Local App + Chosen Browser Search Overlay with:
 * - Live Wikipedia instant preview & Google autocomplete suggestions
 * - Smooth interactive top-to-down pull-to-close gesture (works even over the app list!)
 * - Tap outside to close
 */
@Composable
fun HybridSearchOverlay(
    allApps: List<AppEntry>,
    defaultBrowser: BrowserApp?,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    fetchWebPreview: suspend (String) -> WebSearchPreview,
    onLaunchApp: (ComponentKey) -> Unit,
    onWebSearch: (String) -> Unit,
    onOpenNullSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var webPreview by remember { mutableStateOf<WebSearchPreview?>(null) }
    var pullDownOffset by remember { mutableFloatStateOf(0f) }
    val animatedPullY by animateFloatAsState(
        targetValue = pullDownOffset,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 700f),
        label = "searchPullY",
    )

    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val searchUseCase = remember { SearchAppsUseCase() }
    val result = remember(query, allApps) { searchUseCase(query, allApps) }

    val browserName = defaultBrowser?.label ?: "Browser"
    var browserIcon by remember(defaultBrowser?.packageName) {
        mutableStateOf(defaultBrowser?.packageName?.let { getCachedPackageIcon(it) })
    }
    LaunchedEffect(defaultBrowser?.packageName) {
        val pkg = defaultBrowser?.packageName
        if (pkg != null && browserIcon == null) {
            browserIcon = loadPackageIcon(pkg)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            webPreview = null
            return@LaunchedEffect
        }
        delay(200L)
        webPreview = fetchWebPreview(trimmed)
    }

    // Nested scroll connection so dragging downward from top of the app list glides & closes Search cleanly!
    val pullDownNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    pullDownOffset = (pullDownOffset + available.y).coerceAtLeast(0f)
                    if (pullDownOffset > 145f) {
                        pullDownOffset = 0f
                        onDismiss()
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDownOffset > 80f || (available.y > 1400f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0)) {
                    pullDownOffset = 0f
                    onDismiss()
                } else {
                    pullDownOffset = 0f
                }
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xBC050505), Color(0xC8040404), Color(0xC0050505))
                )
            )
            .graphicsLayer {
                translationY = animatedPullY * 0.55f
                alpha = (1f - (animatedPullY / 420f)).coerceIn(0.45f, 1f)
            }
            .nestedScroll(pullDownNestedScroll)
            // Also catch direct top-to-down swipe anywhere outside scrolled list
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val startX = down.position.x
                    val startY = down.position.y
                    val startedNearTop = startY < 340f
                    var dismissed = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            if (!dismissed) pullDownOffset = 0f
                            break
                        }
                        val dx = change.position.x - startX
                        val dy = change.position.y - startY
                        if (startedNearTop && dy > 110f && dy > abs(dx) * 1.4f && !dismissed) {
                            dismissed = true
                            pullDownOffset = 0f
                            onDismiss()
                            break
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Subtle top pull-down handle indicator
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 8.dp)
                .width(38.dp)
                .height(3.5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.24f))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(19.dp))
                        Text(text = "Null Settings", color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(18.dp))
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(result.matchedApps.take(40), key = { it.key.stableId }) { app ->
                    var bmp by remember(app.key.stableId) { mutableStateOf(getCachedIcon(app.key)) }
                    if (bmp == null) {
                        LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onLaunchApp(app.key)
                                onDismiss()
                            }
                            .padding(vertical = 3.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        MonochromeCircleAppIcon(bitmap = bmp, fallbackLetter = app.displayLabel, size = 30.dp)
                        Text(
                            text = app.displayLabel,
                            color = NullColors.InkPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                result.webSearchQuery?.let { webQ ->
                    item(key = "browser_search_card") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(NullColors.Obsidian850)
                                .border(1.dp, NullColors.BorderGlassStrong, RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onWebSearch(webQ) },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (browserIcon != null) {
                                        MonochromeCircleAppIcon(bitmap = browserIcon, fallbackLetter = browserName, size = 26.dp)
                                    } else {
                                        Icon(Icons.Rounded.Language, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = "“$webQ”",
                                        color = NullColors.PureWhite,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(NullColors.PureWhite)
                                        .padding(start = 11.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = browserName,
                                        color = NullColors.PureBlack,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NullColors.PureBlack, modifier = Modifier.size(14.dp))
                                }
                            }

                            val preview = webPreview?.takeIf { it.query.equals(webQ, ignoreCase = true) }
                            val snippetText = preview?.snippet
                            if (snippetText != null) {
                                HorizontalDivider(color = NullColors.BorderSubtle)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onWebSearch(preview.heading ?: webQ) },
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    preview.heading?.let { heading ->
                                        Text(
                                            text = heading,
                                            color = NullColors.PureWhite,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = snippetText,
                                        color = NullColors.InkSecondary,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            val suggestionItems = preview?.suggestions.orEmpty()
                            if (suggestionItems.isNotEmpty()) {
                                HorizontalDivider(color = NullColors.BorderSubtle)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    suggestionItems.forEach { suggestion ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onWebSearch(suggestion) }
                                                .padding(vertical = 5.dp, horizontal = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Search, contentDescription = null, tint = NullColors.InkTertiary, modifier = Modifier.size(15.dp))
                                                Text(
                                                    text = suggestion,
                                                    color = NullColors.InkPrimary,
                                                    fontSize = 13.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NullColors.InkTertiary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .clip(CircleShape)
                .background(NullColors.Obsidian850)
                .border(1.5.dp, Color.White.copy(alpha = 0.42f), CircleShape)
                .padding(horizontal = 18.dp, vertical = 13.dp),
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
                        Text(
                            text = if (defaultBrowser != null) "Search apps or ${defaultBrowser.label}..." else "Search apps or browser...",
                            color = NullColors.InkTertiary,
                            fontSize = 14.5.sp,
                        )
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
                    .clickable {
                        if (query.isNotEmpty()) query = "" else onDismiss()
                    },
            )
        }
    }
}
