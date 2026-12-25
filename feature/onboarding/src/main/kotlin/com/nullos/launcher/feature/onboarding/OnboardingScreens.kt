package com.nullos.launcher.feature.onboarding

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nullos.launcher.core.designsystem.brand.OfficialNullSigil
import com.nullos.launcher.core.designsystem.brand.SplitVoidWordmark
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.component.NullPrimaryPillButton
import com.nullos.launcher.core.designsystem.component.NullSecondaryPillButton
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.designsystem.theme.NullRadii
import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.model.NullPreferences
import com.nullos.launcher.core.domain.usecase.BuildAlphabetIndexUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * UX-01 · Install & Set Null as Default Home (Flush Mobile Bottom Card Sheet).
 */
@Composable
fun DefaultHomeStepScreen(
    isAlreadyDefault: Boolean,
    onRequestDefaultHome: () -> Unit,
    onContinue: () -> Unit,
) {
    LaunchedEffect(isAlreadyDefault) {
        if (isAlreadyDefault) {
            delay(220)
            onContinue()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.Obsidian950),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 112.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OfficialNullSigil(size = 76.dp)
            SplitVoidWordmark(height = 56.dp)
            Text(
                text = "Set Null as your Home app",
                color = NullColors.InkSecondary,
                fontSize = 14.sp,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = NullRadii.sheetTop, topEnd = NullRadii.sheetTop))
                .background(NullColors.SheetSurface)
                .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(topStart = NullRadii.sheetTop, topEnd = NullRadii.sheetTop))
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            )
            Text(
                text = "Select Home app",
                color = NullColors.PureWhite,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onRequestDefaultHome)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NullColors.PureBlack)
                        .border(1.dp, NullColors.BorderGlassStrong, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    OfficialNullSigil(size = 24.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = "Null", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp)
                    Text(text = "Minimal monochrome launcher", color = NullColors.InkSecondary, fontSize = 12.sp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NullSecondaryPillButton(
                    text = "Later",
                    onClick = onContinue,
                    modifier = Modifier.weight(1f),
                )
                NullPrimaryPillButton(
                    text = "Set Default",
                    onClick = onRequestDefaultHome,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * UX-02 · Locked Welcome Cinema — "08 · Still Breath Aperture" at 1.5x speed (~2.4s).
 */
@Composable
fun StillBreathWelcomeScreen(
    onFinished: () -> Unit,
) {
    val speed = NullPreferences.WELCOME_SPEED_MULTIPLIER // 1.5f
    val easing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    var finishedOnce by remember { mutableStateOf(false) }
    var canTapSkip by remember { mutableStateOf(false) }

    fun finishSafely() {
        if (!finishedOnce) {
            finishedOnce = true
            onFinished()
        }
    }

    val breathProgress = remember { Animatable(0f) }
    val sigilAlpha = remember { Animatable(0f) }
    val sigilScale = remember { Animatable(0.90f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkScale = remember { Animatable(0.94f) }
    val copyAlpha = remember { Animatable(0f) }
    val copyShiftY = remember { Animatable(12f) }
    val progressBar = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            delay(550L)
            canTapSkip = true
        }
        launch {
            breathProgress.animateTo(1f, tween((2400 / speed).toInt(), easing = easing))
        }
        launch {
            delay((120 / speed).toLong())
            launch { sigilAlpha.animateTo(1f, tween((1050 / speed).toInt(), easing = easing)) }
            sigilScale.animateTo(1f, tween((1100 / speed).toInt(), easing = easing))
        }
        launch {
            delay((780 / speed).toLong())
            launch { wordmarkAlpha.animateTo(1f, tween((950 / speed).toInt(), easing = easing)) }
            wordmarkScale.animateTo(1f, tween((950 / speed).toInt(), easing = easing))
        }
        launch {
            delay((1350 / speed).toLong())
            launch { copyAlpha.animateTo(1f, tween((850 / speed).toInt(), easing = easing)) }
            copyShiftY.animateTo(0f, tween((850 / speed).toInt(), easing = easing))
        }
        launch {
            delay((500 / speed).toLong())
            progressBar.animateTo(1f, tween((2600 / speed).toInt(), easing = LinearEasing))
            delay(320)
            finishSafely()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.Obsidian950)
            .clickable(enabled = canTapSkip) { finishSafely() },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = breathProgress.value
            val radius = (size.minDimension * 0.24f) + (size.minDimension * 0.42f * p)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.12f * p),
                        Color.White.copy(alpha = 0.035f * p),
                        Color.Transparent,
                    ),
                    center = Offset(size.width / 2f, size.height * 0.42f),
                    radius = radius.coerceAtLeast(1f),
                ),
                center = Offset(size.width / 2f, size.height * 0.42f),
                radius = radius.coerceAtLeast(1f),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            OfficialNullSigil(
                size = 100.dp,
                modifier = Modifier.graphicsLayer {
                    alpha = sigilAlpha.value
                    scaleX = sigilScale.value
                    scaleY = sigilScale.value
                },
            )
            SplitVoidWordmark(
                height = 70.dp,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    scaleX = wordmarkScale.value
                    scaleY = wordmarkScale.value
                },
            )
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(1.5.dp)
                    .graphicsLayer {
                        alpha = copyAlpha.value
                        scaleX = copyAlpha.value
                    }
                    .background(Color.White.copy(alpha = 0.40f))
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = copyAlpha.value
                    translationY = copyShiftY.value
                },
            ) {
                Text(
                    text = "Null - Launcher,",
                    color = NullColors.PureWhite.copy(alpha = 0.94f),
                    fontFamily = NullFonts.Mono,
                    fontSize = 13.sp,
                    letterSpacing = 1.6.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "less colors and distraction\nfor your phone.",
                    color = NullColors.InkPrimary.copy(alpha = 0.86f),
                    fontWeight = FontWeight.Light,
                    fontSize = 20.sp,
                    lineHeight = 29.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressBar.value)
                        .fillMaxHeight()
                        .background(NullColors.PureWhite)
                )
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, NullColors.BorderGlass, CircleShape)
                    .clickable(enabled = canTapSkip) { finishSafely() }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = "Continue", color = NullColors.InkSecondary, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * UX-03 · Pick Favorites (A–Z Checklist · Max 6 · Keyboard-Aware Drag-to-Reorder Selected Tray).
 */
@Composable
fun PickFavoritesScreen(
    allApps: List<AppEntry>,
    initialSelectedKeys: List<ComponentKey>,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    onConfirmSelection: (List<ComponentKey>) -> Unit,
    onSkip: () -> Unit,
) {
    val view = LocalView.current
    val selected = remember {
        mutableStateListOf<ComponentKey>().apply {
            addAll(initialSelectedKeys.take(NullPreferences.MAX_FAVORITES))
        }
    }
    var filterQuery by remember { mutableStateOf("") }
    var isInteractive by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val trayListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var draggedTrayKey by remember { mutableStateOf<String?>(null) }
    var draggedTrayOffsetX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        delay(320L)
        isInteractive = true
    }

    val filtered = remember(allApps, filterQuery) {
        val q = filterQuery.trim().lowercase()
        val base = allApps.filter { !it.isHidden }
        if (q.isEmpty()) base else base.filter { it.displayLabel.lowercase().contains(q) }
    }
    val alphabetIndex = remember(filtered) { BuildAlphabetIndexUseCase()(filtered) }

    val sectionPositions = remember(alphabetIndex) {
        val map = mutableMapOf<Char, Int>()
        var idx = 0
        alphabetIndex.buckets.forEach { b ->
            map[b.letter] = idx
            idx += 1 + b.apps.size
        }
        map
    }

    val flatRows = remember(alphabetIndex) {
        buildList<Any> {
            alphabetIndex.buckets.forEach { bucket ->
                add(bucket.letter)
                addAll(bucket.apps)
            }
        }
    }

    val appByKey = remember(allApps) { allApps.associateBy { it.key.stableId } }
    val atCap = selected.size >= NullPreferences.MAX_FAVORITES

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.Obsidian900),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Sticky Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NullColors.PureWhite)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${selected.size} / ${NullPreferences.MAX_FAVORITES}",
                            color = NullColors.PureBlack,
                            fontFamily = NullFonts.Mono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                        )
                    }
                    Text(
                        text = "Skip",
                        color = NullColors.InkTertiary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        modifier = Modifier
                            .clickable(enabled = isInteractive, onClick = onSkip)
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                    )
                }

                Text(
                    text = "Pick your favorites",
                    color = NullColors.PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp,
                )

                // Inline Search Filter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = NullColors.InkTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                    BasicTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        singleLine = true,
                        cursorBrush = SolidColor(NullColors.PureWhite),
                        textStyle = TextStyle(color = NullColors.PureWhite, fontSize = 14.sp),
                        decorationBox = { inner ->
                            if (filterQuery.isEmpty()) {
                                Text(
                                    text = "Search apps...",
                                    color = NullColors.InkTertiary,
                                    fontSize = 14.sp,
                                )
                            }
                            inner()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (filterQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = NullColors.InkSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { filterQuery = "" },
                        )
                    }
                }
            }

            // Main Checklist + Right-Edge A-Z Quick Jump Rail
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 22.dp, end = 38.dp, top = 4.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = flatRows,
                        key = { item -> if (item is Char) "sec_$item" else (item as AppEntry).key.stableId },
                    ) { row ->
                        if (row is Char) {
                            Text(
                                text = row.toString(),
                                color = NullColors.InkTertiary,
                                fontFamily = NullFonts.Mono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp),
                            )
                        } else {
                            val app = row as AppEntry
                            val isChecked = selected.any { it.stableId == app.key.stableId }
                            val disabled = atCap && !isChecked
                            var iconBmp by remember(app.key.stableId) { mutableStateOf(getCachedIcon(app.key)) }
                            if (iconBmp == null) {
                                LaunchedEffect(app.key.stableId) { iconBmp = loadIcon(app.key) }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isChecked) Color.White.copy(alpha = 0.09f) else Color.Transparent)
                                    .border(
                                        width = 1.dp,
                                        color = if (isChecked) NullColors.BorderGlassStrong else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable(enabled = !disabled) {
                                        if (isChecked) {
                                            selected.removeAll { it.stableId == app.key.stableId }
                                        } else if (selected.size < NullPreferences.MAX_FAVORITES) {
                                            selected.add(app.key)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .graphicsLayer { alpha = if (disabled) 0.36f else 1f },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    MonochromeCircleAppIcon(
                                        bitmap = iconBmp,
                                        fallbackLetter = app.displayLabel,
                                        size = 38.dp,
                                    )
                                    Text(
                                        text = app.displayLabel,
                                        color = if (isChecked) NullColors.PureWhite else NullColors.InkSecondary,
                                        fontWeight = if (isChecked) FontWeight.Medium else FontWeight.Normal,
                                        fontSize = 16.5.sp,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isChecked) NullColors.PureWhite else Color.Transparent)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isChecked) NullColors.PureWhite else Color.White.copy(alpha = 0.28f),
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isChecked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = NullColors.PureBlack,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Right-edge mini A-Z jump rail
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    alphabetIndex.letters.forEach { letter ->
                        Text(
                            text = letter.toString(),
                            color = NullColors.InkTertiary,
                            fontFamily = NullFonts.Mono,
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.5.sp,
                            modifier = Modifier
                                .clickable {
                                    sectionPositions[letter]?.let { idx ->
                                        coroutineScope.launch { listState.scrollToItem(idx) }
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            // Sticky Selected Preview Tray + CTA (scaled-up icons · hold & drag horizontally to reorder!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NullColors.Obsidian950)
                    .border(1.dp, NullColors.BorderSubtle)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(
                    visible = selected.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Hold & drag to reorder · Tap to remove",
                            color = NullColors.InkTertiary,
                            fontSize = 11.sp,
                        )
                        LazyRow(
                            state = trayListState,
                            userScrollEnabled = draggedTrayKey == null,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(selected, key = { it.stableId }) { key ->
                                val entry = appByKey[key.stableId]
                                var bmp by remember(key.stableId) { mutableStateOf(getCachedIcon(key)) }
                                if (bmp == null) {
                                    LaunchedEffect(key.stableId) { bmp = loadIcon(key) }
                                }
                                val isDragged = draggedTrayKey == key.stableId
                                val dragScale by animateFloatAsState(
                                    targetValue = if (isDragged) 1.18f else 1f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 560f),
                                    label = "trayDragScale",
                                )

                                Box(
                                    modifier = Modifier
                                        .zIndex(if (isDragged) 10f else 0f)
                                        .then(
                                            if (!isDragged) {
                                                Modifier.animateItem(
                                                    placementSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
                                                )
                                            } else Modifier
                                        )
                                        .graphicsLayer {
                                            translationX = if (isDragged) draggedTrayOffsetX else 0f
                                            scaleX = dragScale
                                            scaleY = dragScale
                                        }
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(if (isDragged) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                                        .border(
                                            width = if (isDragged) 1.8.dp else 0.dp,
                                            color = if (isDragged) NullColors.PureWhite else Color.Transparent,
                                            shape = CircleShape,
                                        )
                                        .pointerInput(key.stableId) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedTrayKey = key.stableId
                                                    draggedTrayOffsetX = 0f
                                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    if (draggedTrayKey != key.stableId) return@detectDragGesturesAfterLongPress
                                                    change.consume()
                                                    draggedTrayOffsetX += dragAmount.x

                                                    val layoutInfo = trayListState.layoutInfo
                                                    val visible = layoutInfo.visibleItemsInfo
                                                    val curInfo = visible.firstOrNull { it.key == key.stableId }
                                                        ?: return@detectDragGesturesAfterLongPress
                                                    val curIdx = selected.indexOfFirst { it.stableId == key.stableId }
                                                    // Wait for LazyRow layout pass to commit any in-flight swap before swapping again
                                                    if (curIdx < 0 || curInfo.index != curIdx) return@detectDragGesturesAfterLongPress

                                                    val draggedCenter = curInfo.offset + (curInfo.size * 0.5f) + draggedTrayOffsetX
                                                    val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
                                                    if (draggedCenter > viewportEnd - 64f && dragAmount.x > 0f) {
                                                        coroutineScope.launch { trayListState.scrollBy(22f) }
                                                    } else if (draggedCenter < 64f && dragAmount.x < 0f) {
                                                        coroutineScope.launch { trayListState.scrollBy(-22f) }
                                                    }

                                                    val targetInfo = when {
                                                        dragAmount.x > 0f -> visible.firstOrNull { other ->
                                                            other.index == curIdx + 1 && draggedCenter > other.offset + other.size * 0.40f
                                                        }
                                                        dragAmount.x < 0f -> visible.firstOrNull { other ->
                                                            other.index == curIdx - 1 && draggedCenter < other.offset + other.size * 0.60f
                                                        }
                                                        else -> null
                                                    }
                                                    if (targetInfo != null) {
                                                        val targetIdx = targetInfo.index.coerceIn(0, selected.lastIndex)
                                                        if (targetIdx != curIdx) {
                                                            val moved = selected.removeAt(curIdx)
                                                            selected.add(targetIdx, moved)
                                                            draggedTrayOffsetX += (curInfo.offset - targetInfo.offset)
                                                            if (targetIdx == 0 || curIdx == 0) {
                                                                coroutineScope.launch { trayListState.scrollToItem(0) }
                                                            }
                                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (draggedTrayKey == key.stableId) {
                                                        draggedTrayKey = null
                                                        draggedTrayOffsetX = 0f
                                                    }
                                                },
                                                onDragCancel = {
                                                    if (draggedTrayKey == key.stableId) {
                                                        draggedTrayKey = null
                                                        draggedTrayOffsetX = 0f
                                                    }
                                                },
                                            )
                                        }
                                        .clickable(enabled = draggedTrayKey == null) {
                                            selected.removeAll { it.stableId == key.stableId }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MonochromeCircleAppIcon(
                                        bitmap = bmp,
                                        fallbackLetter = entry?.displayLabel ?: "?",
                                        size = 46.dp,
                                    )
                                }
                            }
                        }
                    }
                }

                NullPrimaryPillButton(
                    text = if (selected.isEmpty()) "Select favorites" else "Continue  (${selected.size} / ${NullPreferences.MAX_FAVORITES})",
                    enabled = isInteractive && selected.isNotEmpty(),
                    onClick = { onConfirmSelection(selected.toList()) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
