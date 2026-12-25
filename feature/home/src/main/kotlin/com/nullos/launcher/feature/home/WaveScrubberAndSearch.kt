package com.nullos.launcher.feature.home

import android.graphics.Rect
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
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
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Niagara-style 120Hz Concave Gaussian Wave Scrubber Overlay.
 */
@Composable
fun WaveAlphabetScrubberOverlay(
    alphabetIndex: AlphabetIndex,
    pinnedDockApps: List<AppEntry>,
    initialActiveIndex: Int = 0,
    externalRootTouchY: Float?,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    onLaunchApp: (ComponentKey, View?, Rect?) -> Unit,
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
    val railTopInRootState = remember { mutableFloatStateOf(0f) }
    val railHeightPxState = remember { mutableFloatStateOf(1f) }
    val localTouchYState = remember { mutableStateOf<Float?>(null) }
    var internalScrubbing by remember { mutableStateOf(false) }
    var activeIndex by remember(letters, initialActiveIndex) {
        mutableIntStateOf(initialActiveIndex.coerceIn(0, letters.lastIndex))
    }

    LaunchedEffect(externalRootTouchY, letters) {
        val h = railHeightPxState.floatValue
        if (externalRootTouchY != null && h > 1f) {
            val localY = (externalRootTouchY - railTopInRootState.floatValue).coerceIn(0f, h)
            localTouchYState.value = localY
            val step = (h / letters.size.coerceAtLeast(1)).coerceAtLeast(1f)
            val idx = (localY / step).toInt().coerceIn(0, letters.lastIndex)
            if (idx != activeIndex) {
                activeIndex = idx
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    val isActivelyScrubbing = externalRootTouchY != null || internalScrubbing
    // Deferred State<Float> read ONLY inside graphicsLayer{} -> ZERO recompositions across all 26 letters at 120Hz!
    val engagementState = animateFloatAsState(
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
        val h = railHeightPxState.floatValue
        val clamped = y.coerceIn(0f, h)
        localTouchYState.value = clamped
        val step = (h / letters.size.coerceAtLeast(1)).coerceAtLeast(1f)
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
                .padding(top = 12.dp, bottom = 84.dp),
        ) {
            // Dedicated Top Pinned Dock Row (Camera · AI Gallery · Phone · Messages) spanning full width above letter!
            if (pinnedDockApps.isNotEmpty()) {
                PinnedDockAppsRow(
                    apps = pinnedDockApps,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                    onLaunchApp = onLaunchApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 18.dp),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 96.dp),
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
                        TactileLaunchAppRow(
                            app = app,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunch = { anchorView, bounds -> onLaunchApp(app.key, anchorView, bounds) },
                        )
                    }
                }
            }
        }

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
                    .graphicsLayer {
                        val step = railHeightPxState.floatValue / letters.size.coerceAtLeast(1)
                        val touchY = localTouchYState.value ?: ((activeIndex + 0.5f) * step)
                        translationY = (railTopInRootState.floatValue + touchY - 120f).coerceAtLeast(100f)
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
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(72.dp)
                .padding(top = if (pinnedDockApps.isNotEmpty()) 104.dp else 44.dp, bottom = 86.dp, end = 10.dp)
                .onGloballyPositioned { coords ->
                    railTopInRootState.floatValue = coords.positionInRoot().y
                    railHeightPxState.floatValue = coords.size.height.toFloat().coerceAtLeast(1f)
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
                val isActive = idx == activeIndex
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val step = railHeightPxState.floatValue / letters.size.coerceAtLeast(1)
                            val touchY = localTouchYState.value ?: ((activeIndex + 0.5f) * step)
                            val centerY = (idx + 0.5f) * step
                            val wave = WaveMath.compute(
                                touchY = touchY,
                                itemCenterY = centerY,
                                engagement = engagementState.value,
                                sigmaPx = sigmaPx,
                                maxShiftPx = maxShiftPx,
                            )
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
    pinnedDockApps: List<AppEntry>,
    defaultBrowser: BrowserApp?,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    fetchWebPreview: suspend (String) -> WebSearchPreview,
    onLaunchApp: (ComponentKey, View?, Rect?) -> Unit,
    onWebSearch: (String) -> Unit,
    onOpenNullSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var webPreview by remember { mutableStateOf<WebSearchPreview?>(null) }
    var pullDownOffset by remember { mutableFloatStateOf(0f) }
    val animatedPullYState = animateFloatAsState(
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
        // Let the search slide-in transition glide cleanly before requesting IME focus
        delay(85L)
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
                val pullY = animatedPullYState.value
                translationY = pullY * 0.55f
                alpha = (1f - (pullY / 420f)).coerceIn(0.45f, 1f)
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
            if (query.isBlank() && pinnedDockApps.isNotEmpty()) {
                PinnedDockAppsRow(
                    apps = pinnedDockApps,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                    onLaunchApp = onLaunchApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                )
            }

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
                    TactileLaunchAppRow(
                        app = app,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onLaunch = { anchorView, bounds -> onLaunchApp(app.key, anchorView, bounds) },
                    )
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
                            onLaunchApp(topApp.key, null, null)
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

/**
 * Scaled-up 4-icon horizontal Pinned Dock Row (Camera · AI Gallery · Phone · Messages)
 * spanning full width above the active letter / search results with generous balanced gaps
 * and tactile press/pop + ClipReveal launch feedback.
 */
@Composable
private fun PinnedDockAppsRow(
    apps: List<AppEntry>,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    onLaunchApp: (ComponentKey, View?, Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        apps.take(4).forEach { app ->
            PinnedDockIconButton(
                app = app,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                onLaunch = { anchorView, bounds -> onLaunchApp(app.key, anchorView, bounds) },
            )
        }
    }
}

@Composable
private fun PinnedDockIconButton(
    app: AppEntry,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    onLaunch: (View, Rect?) -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var bmp by remember(app.key.stableId) { mutableStateOf(getCachedIcon(app.key)) }
    if (bmp == null) {
        LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }
    }
    var iconBounds by remember(app.key.stableId) { mutableStateOf<Rect?>(null) }

    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val pressProgressState = animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 780f),
        label = "dockPressProg",
    )
    val iconScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 780f),
        label = "dockIconPress",
    )
    val launchPop = remember { Animatable(1f) }
    val highlightAlpha = remember { Animatable(0f) }

    Box(
        modifier = Modifier
            .size(66.dp)
            .onGloballyPositioned { coords ->
                val win = coords.boundsInWindow()
                val loc = IntArray(2)
                view.getLocationOnScreen(loc)
                iconBounds = Rect(
                    (win.left + loc[0]).roundToInt(),
                    (win.top + loc[1]).roundToInt(),
                    (win.right + loc[0]).roundToInt(),
                    (win.bottom + loc[1]).roundToInt(),
                )
            }
            .graphicsLayer {
                val s = iconScaleState.value * launchPop.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(Color(0x9E141416))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .drawWithContent {
                val p = pressProgressState.value
                val h = highlightAlpha.value
                val fillAlpha = (p * 0.22f + h * 0.28f).coerceIn(0f, 0.42f)
                if (fillAlpha > 0.004f) {
                    drawCircle(Color.White.copy(alpha = fillAlpha))
                }
                drawContent()
                val ringAlpha = (p * 0.80f).coerceAtLeast(h * 0.94f)
                if (ringAlpha > 0.01f) {
                    val strokePx = 1.8.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = ringAlpha),
                        radius = (size.minDimension - strokePx) * 0.5f,
                        style = Stroke(width = strokePx),
                    )
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                scope.launch {
                    launchPop.snapTo(1.15f)
                    launchPop.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 620f))
                }
                scope.launch {
                    highlightAlpha.snapTo(1f)
                    highlightAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    delay(28L)
                    onLaunch(view, iconBounds)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        MonochromeCircleAppIcon(
            bitmap = bmp,
            fallbackLetter = app.displayLabel,
            size = 54.dp,
        )
    }
}

/**
 * Tactile app launch row shared across Wave Scrubber and Hybrid Search:
 * press-down squish + soft highlight + launch pop + exact screen-rect capture for smooth OS ClipReveal!
 */
@Composable
private fun TactileLaunchAppRow(
    app: AppEntry,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    onLaunch: (View, Rect?) -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var bmp by remember(app.key.stableId) { mutableStateOf(getCachedIcon(app.key)) }
    if (bmp == null) {
        LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }
    }
    var iconBounds by remember(app.key.stableId) { mutableStateOf<Rect?>(null) }

    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val pressProgressState = animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 780f),
        label = "launchPressProg",
    )
    val rowScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 720f),
        label = "launchRowPress",
    )
    val iconScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 780f),
        label = "launchIconPress",
    )
    val launchPop = remember { Animatable(1f) }
    val highlightAlpha = remember { Animatable(0f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val rs = rowScaleState.value
                scaleX = rs
                scaleY = rs
            }
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                val alpha = (pressProgressState.value * 0.11f).coerceAtLeast(highlightAlpha.value * 0.16f)
                if (alpha > 0.002f) {
                    drawRect(Color.White.copy(alpha = alpha))
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                scope.launch {
                    launchPop.snapTo(1.15f)
                    launchPop.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 620f))
                }
                scope.launch {
                    highlightAlpha.snapTo(1f)
                    highlightAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    delay(28L)
                    onLaunch(view, iconBounds)
                }
            }
            .padding(vertical = 5.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .onGloballyPositioned { coords ->
                    val win = coords.boundsInWindow()
                    val loc = IntArray(2)
                    view.getLocationOnScreen(loc)
                    iconBounds = Rect(
                        (win.left + loc[0]).roundToInt(),
                        (win.top + loc[1]).roundToInt(),
                        (win.right + loc[0]).roundToInt(),
                        (win.bottom + loc[1]).roundToInt(),
                    )
                }
                .graphicsLayer {
                    val s = iconScaleState.value * launchPop.value
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .drawWithContent {
                    val p = pressProgressState.value
                    val h = highlightAlpha.value
                    val fillAlpha = (p * 0.22f + h * 0.28f).coerceIn(0f, 0.42f)
                    if (fillAlpha > 0.004f) {
                        drawCircle(Color.White.copy(alpha = fillAlpha))
                    }
                    drawContent()
                    val ringAlpha = (p * 0.78f).coerceAtLeast(h * 0.92f)
                    if (ringAlpha > 0.01f) {
                        val strokePx = 1.5.dp.toPx()
                        drawCircle(
                            color = Color.White.copy(alpha = ringAlpha),
                            radius = (size.minDimension - strokePx) * 0.5f,
                            style = Stroke(width = strokePx),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            MonochromeCircleAppIcon(bitmap = bmp, fallbackLetter = app.displayLabel, size = 30.dp)
        }
        Text(
            text = app.displayLabel,
            color = if (isPressed) NullColors.PureWhite else NullColors.InkPrimary,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
