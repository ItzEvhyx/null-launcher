package com.nullos.launcher.feature.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.brand.OfficialNullSigil
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.designsystem.theme.NullSpacing
import com.nullos.launcher.core.domain.model.AlphabetIndex
import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.AppShortcutItem
import com.nullos.launcher.core.domain.model.BrowserApp
import com.nullos.launcher.core.domain.model.ClockStyle
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.model.ControlCenterState
import com.nullos.launcher.core.domain.model.InlineNotification
import com.nullos.launcher.core.domain.model.MediaState
import com.nullos.launcher.core.domain.model.NullPreferences
import com.nullos.launcher.core.domain.model.PermissionState
import com.nullos.launcher.core.domain.model.WeatherSnapshot
import com.nullos.launcher.core.domain.model.WebSearchPreview
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

enum class ActiveSheet { NONE, EDIT_QUOTE, CLOCK_STYLES, BROWSER_PICKER, PERMISSIONS }

/**
 * Null Launcher Home Screen:
 * - Pure neutral black/gray/white translucent glass over the user's live Android wallpaper
 * - Real RenderEffect blur + depth scaling behind every overlay (Wave Scrubber, Search, Shades, Sheets)
 * - Niagara-style single-gesture right-edge press & slide-left Wave Scrubber
 * - Full-screen top & body swipe-down (left = Notifications, right = Control Center) & swipe-up (Search)
 * - Smooth animated dropdown expansion on holding a favorite app (with chevrons & zero truncation)
 * - Tap Clock -> Open System Clock App; Hold Clock -> 8 Clock Styles Sheet
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NullHomeScreen(
    preferences: NullPreferences,
    allApps: List<AppEntry>,
    favorites: List<AppEntry>,
    alphabetIndex: AlphabetIndex,
    weather: WeatherSnapshot,
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    notifications: List<InlineNotification>,
    controlState: ControlCenterState,
    permissionState: PermissionState,
    browsers: List<BrowserApp>,
    unlockRippleNonce: Int,
    homeResetNonce: Int,
    externalSheetRequest: ActiveSheet,
    onClearExternalSheetRequest: () -> Unit,
    onOverlayBlurChanged: (Boolean) -> Unit,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    fetchWebPreview: suspend (String) -> WebSearchPreview,
    getShortcuts: (ComponentKey) -> List<AppShortcutItem>,
    onOpenClockApp: () -> Unit,
    onLaunchApp: (ComponentKey) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onUnpinFavorite: (ComponentKey) -> Unit,
    onMoveFavorite: (ComponentKey, Int) -> Unit,
    onOpenAppInfo: (ComponentKey) -> Unit,
    onUninstallApp: (ComponentKey) -> Unit,
    onSaveQuote: (String) -> Unit,
    onResetQuote: () -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onWebSearch: (query: String, browserPkg: String?, saveAlways: Boolean) -> Unit,
    onOpenNullSettings: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onSetBrightness: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleDnd: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleFocus: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenLocation: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onGrantLocation: () -> Unit,
    onGrantWriteSettings: () -> Unit,
) {
    val view = LocalView.current
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var pendingWebQuery by remember { mutableStateOf<String?>(null) }
    var showWaveScrubber by remember { mutableStateOf(false) }
    var edgeScrubRootY by remember { mutableStateOf<Float?>(null) }
    var showSearchOverlay by remember { mutableStateOf(false) }
    var activeShade by remember { mutableStateOf<ShadeMode?>(null) }
    var heldAppKey by remember { mutableStateOf<ComponentKey?>(null) }

    val defaultBrowser = remember(browsers, preferences.defaultBrowserPackage) {
        browsers.firstOrNull { it.packageName == preferences.defaultBrowserPackage }
    }

    LaunchedEffect(externalSheetRequest) {
        if (externalSheetRequest != ActiveSheet.NONE) {
            activeSheet = externalSheetRequest
            onClearExternalSheetRequest()
        }
    }

    LaunchedEffect(homeResetNonce) {
        if (homeResetNonce > 0) {
            showWaveScrubber = false
            edgeScrubRootY = null
            showSearchOverlay = false
            activeShade = null
            heldAppKey = null
            activeSheet = ActiveSheet.NONE
        }
    }

    val isOverlayOpen = showWaveScrubber || showSearchOverlay || activeShade != null || activeSheet != ActiveSheet.NONE
    LaunchedEffect(isOverlayOpen) {
        onOverlayBlurChanged(isOverlayOpen)
    }

    // Real Android 12+ RenderEffect blur + depth recession on Home behind ALL overlays
    val homeBlurDp by animateDpAsState(
        targetValue = if (isOverlayOpen) 24.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
        label = "homeBlur",
    )
    val homeScale by animateFloatAsState(
        targetValue = if (isOverlayOpen) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
        label = "homeScale",
    )
    val homeAlpha by animateFloatAsState(
        targetValue = when {
            showWaveScrubber || showSearchOverlay -> 0.10f
            activeShade != null -> 0.18f
            activeSheet != ActiveSheet.NONE -> 0.35f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
        label = "homeAlpha",
    )

    // Nested scroll connection so swiping down/up EVEN OVER the favorites list opens Shades / Search smoothly!
    var lastDownX by remember { mutableStateOf(0f) }
    var rootWidthPx by remember { mutableStateOf(1080f) }
    val homeNestedScroll = remember {
        var overscrollY = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && !isOverlayOpen) {
                    overscrollY += available.y
                    if (overscrollY > 95f) {
                        overscrollY = 0f
                        heldAppKey = null
                        activeShade = if (lastDownX < rootWidthPx * 0.5f) {
                            ShadeMode.NOTIFICATIONS
                        } else {
                            ShadeMode.CONTROL_CENTER
                        }
                    } else if (overscrollY < -95f) {
                        overscrollY = 0f
                        heldAppKey = null
                        showSearchOverlay = true
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                overscrollY = 0f
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.HomeWallpaperScrim)
            .onGloballyPositioned { rootWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
            // Global initial-pass tracker for top-edge / body swipes when no overlay is open
            .pointerInput(isOverlayOpen) {
                if (isOverlayOpen) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    lastDownX = down.position.x
                    val startX = down.position.x
                    val startY = down.position.y
                    val isNearRightEdge = startX > size.width - 115f
                    var triggered = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        val dx = change.position.x - startX
                        val dy = change.position.y - startY

                        if (!triggered && !isNearRightEdge && abs(dy) > 88f && abs(dy) > abs(dx) * 1.35f) {
                            triggered = true
                            heldAppKey = null
                            if (dy > 0f) {
                                activeShade = if (startX < size.width * 0.5f) {
                                    ShadeMode.NOTIFICATIONS
                                } else {
                                    ShadeMode.CONTROL_CENTER
                                }
                            } else {
                                showSearchOverlay = true
                            }
                            break
                        }
                    }
                }
            },
    ) {
        // HOME LAYER (blurred + scaled down behind overlays; swallows ALL touches whenever an overlay is active!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = homeScale
                    scaleY = homeScale
                    alpha = homeAlpha
                }
                .then(
                    if (homeBlurDp > 0.5.dp) {
                        Modifier.blur(homeBlurDp, BlurredEdgeTreatment.Unbounded)
                    } else Modifier
                )
                .then(
                    if (isOverlayOpen) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                }
                            }
                        }
                    } else Modifier
                )
                .nestedScroll(homeNestedScroll)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { heldAppKey = null },
                    onLongClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onOpenNullSettings()
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
            ) {
                // Minimal Linux-inspired monochrome status strip when immersive top-swipe override hides system status bar
                if (preferences.immersiveTopSwipeOverride) {
                    NullMinimalTopStrip(
                        notificationCount = notifications.size,
                        controlState = controlState,
                        onOpenNotifications = { activeShade = ShadeMode.NOTIFICATIONS },
                        onOpenControlCenter = { activeShade = ShadeMode.CONTROL_CENTER },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Zone 1: Top Widget Pager (8 Clock Styles <-> 50%-Covered Real Vinyl & Lyrics)
                TopWidgetPager(
                    clockStyle = preferences.clockStyle,
                    weather = weather,
                    mediaState = mediaState,
                    albumArt = albumArt,
                    onTapClock = onOpenClockApp,
                    onLongPressClock = { activeSheet = ActiveSheet.CLOCK_STYLES },
                    onToggleMediaPlay = onTogglePlayPause,
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Zone 2: Uncontained Auto-Quoted Times New Roman Editorial Quote
                Text(
                    text = "“${preferences.homeQuote}”",
                    color = NullColors.InkSecondary.copy(alpha = 0.90f),
                    fontFamily = NullFonts.Serif,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeSheet = ActiveSheet.EDIT_QUOTE }
                        .padding(vertical = 4.dp),
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Zone 3: Scaled-Down Favorites Waterfall (30dp circular monochrome logos · 16.5sp labels · 18dp gap)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(end = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(NullSpacing.homeFavoriteGap),
                ) {
                    items(favorites, key = { it.key.stableId }) { app ->
                        val isHeld = heldAppKey?.stableId == app.key.stableId
                        var bmp by remember(app.key.stableId) { mutableStateOf(getCachedIcon(app.key)) }
                        if (bmp == null) {
                            LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }
                        }
                        val badgeCount = notifications.count { it.packageName == app.key.packageName }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Stationary Favorite Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isHeld) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                                    .combinedClickable(
                                        onClick = {
                                            if (isHeld) {
                                                heldAppKey = null
                                            } else {
                                                heldAppKey = null
                                                onLaunchApp(app.key)
                                            }
                                        },
                                        onLongClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            heldAppKey = if (isHeld) null else app.key
                                        },
                                    )
                                    .padding(
                                        horizontal = if (isHeld) 10.dp else 2.dp,
                                        vertical = if (isHeld) 8.dp else 2.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    MonochromeCircleAppIcon(
                                        bitmap = bmp,
                                        fallbackLetter = app.displayLabel,
                                        size = 30.dp,
                                    )
                                    Text(
                                        text = app.displayLabel,
                                        color = NullColors.InkPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 16.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                if (isHeld) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = "Move up",
                                            tint = NullColors.InkSecondary,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .clickable { onMoveFavorite(app.key, -1) }
                                                .padding(2.dp),
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Move down",
                                            tint = NullColors.InkSecondary,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .clickable { onMoveFavorite(app.key, +1) }
                                                .padding(2.dp),
                                        )
                                    }
                                } else if (badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .border(1.dp, NullColors.BorderGlass, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = badgeCount.toString(),
                                            color = NullColors.PureWhite,
                                            fontFamily = NullFonts.Mono,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }

                            // Modern Smooth Animated Dropdown Expansion directly under the row!
                            AnimatedVisibility(
                                visible = isHeld,
                                enter = expandVertically(
                                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 460f),
                                    expandFrom = Alignment.Top,
                                ) + fadeIn(spring(stiffness = 500f)),
                                exit = shrinkVertically(
                                    animationSpec = spring(dampingRatio = 0.90f, stiffness = 500f),
                                    shrinkTowards = Alignment.Top,
                                ) + fadeOut(spring(stiffness = 500f)),
                            ) {
                                HoldAppDropdownPanel(
                                    shortcuts = remember(app.key.stableId) { getShortcuts(app.key) },
                                    onLaunchShortcut = {
                                        heldAppKey = null
                                        onLaunchShortcut(it)
                                    },
                                    onUnpin = {
                                        heldAppKey = null
                                        onUnpinFavorite(app.key)
                                    },
                                    onAppInfo = {
                                        heldAppKey = null
                                        onOpenAppInfo(app.key)
                                    },
                                    onUninstall = {
                                        heldAppKey = null
                                        onUninstallApp(app.key)
                                    },
                                )
                            }
                        }
                    }
                }

                // Zone 4: Clean Full-Width Bottom Search Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp, top = 8.dp)
                        .clip(CircleShape)
                        .background(NullColors.Obsidian850)
                        .border(1.dp, NullColors.BorderGlass, CircleShape)
                        .clickable {
                            heldAppKey = null
                            showSearchOverlay = true
                        }
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (defaultBrowser != null) "Search apps or ${defaultBrowser.label}..." else "Search",
                            color = NullColors.InkTertiary,
                            fontSize = 14.sp,
                        )
                    }
                    OfficialNullSigil(
                        size = 18.dp,
                        modifier = Modifier.clickable(onClick = onOpenNullSettings),
                    )
                }
            }
        }

        // NIAGARA-STYLE RIGHT-EDGE SINGLE-GESTURE WAVE SCRUBBER TRIGGER
        // Press on the right edge & slide left or up/down in ONE continuous finger motion — zero lift required!
        if (!showSearchOverlay && activeShade == null && activeSheet == ActiveSheet.NONE) {
            var edgeStripTopInRoot by remember { mutableStateOf(0f) }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.76f)
                    .width(42.dp)
                    .onGloballyPositioned { edgeStripTopInRoot = it.positionInRoot().y }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startX = down.position.x
                            val startY = down.position.y
                            var activated = false

                            // Immediate activation on slide-left OR vertical scrub along the right edge
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    edgeScrubRootY = null
                                    break
                                }
                                val dx = change.position.x - startX
                                val dy = change.position.y - startY
                                val rootY = edgeStripTopInRoot + change.position.y

                                if (!activated && (dx < -14f || abs(dy) > 12f || (change.uptimeMillis - down.uptimeMillis) > 110L)) {
                                    activated = true
                                    heldAppKey = null
                                    showWaveScrubber = true
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                if (activated) {
                                    change.consume()
                                    edgeScrubRootY = rootY
                                }
                            }
                            edgeScrubRootY = null
                        }
                    },
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (!showWaveScrubber) {
                    Box(
                        modifier = Modifier
                            .padding(end = 5.dp)
                            .width(2.5.dp)
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                    )
                }
            }
        }

        // Overlays: Wave Scrubber
        AnimatedVisibility(
            visible = showWaveScrubber,
            enter = fadeIn(spring(stiffness = 480f)),
            exit = fadeOut(spring(stiffness = 480f)),
        ) {
            WaveAlphabetScrubberOverlay(
                alphabetIndex = alphabetIndex,
                externalRootTouchY = edgeScrubRootY,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                onLaunchApp = {
                    showWaveScrubber = false
                    edgeScrubRootY = null
                    onLaunchApp(it)
                },
                onOpenSearch = {
                    showWaveScrubber = false
                    edgeScrubRootY = null
                    showSearchOverlay = true
                },
                onDismiss = {
                    showWaveScrubber = false
                    edgeScrubRootY = null
                },
            )
        }

        // Overlays: Hybrid Search with smooth vertical slide + fade
        AnimatedVisibility(
            visible = showSearchOverlay,
            enter = slideInVertically(spring(dampingRatio = 0.88f, stiffness = 460f)) { it / 8 } + fadeIn(spring(stiffness = 500f)),
            exit = slideOutVertically(spring(dampingRatio = 0.90f, stiffness = 500f)) { it / 8 } + fadeOut(spring(stiffness = 500f)),
        ) {
            HybridSearchOverlay(
                allApps = allApps,
                defaultBrowser = defaultBrowser,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                getCachedPackageIcon = getCachedPackageIcon,
                loadPackageIcon = loadPackageIcon,
                fetchWebPreview = fetchWebPreview,
                onLaunchApp = onLaunchApp,
                onWebSearch = { q ->
                    showSearchOverlay = false
                    if (preferences.defaultBrowserPackage.isNullOrBlank()) {
                        pendingWebQuery = q
                        activeSheet = ActiveSheet.BROWSER_PICKER
                    } else {
                        onWebSearch(q, preferences.defaultBrowserPackage, false)
                    }
                },
                onOpenNullSettings = onOpenNullSettings,
                onDismiss = { showSearchOverlay = false },
            )
        }

        // Overlays: Top-Anchored Notifications & Control Center with smooth top slide + fade
        AnimatedVisibility(
            visible = activeShade != null,
            enter = slideInVertically(spring(dampingRatio = 0.88f, stiffness = 440f)) { -it / 5 } + fadeIn(spring(stiffness = 480f)),
            exit = slideOutVertically(spring(dampingRatio = 0.90f, stiffness = 500f)) { -it / 5 } + fadeOut(spring(stiffness = 480f)),
        ) {
            activeShade?.let { shadeMode ->
                SystemShadeOverlay(
                    mode = shadeMode,
                    notifications = notifications,
                    hasNotificationAccess = permissionState.hasNotificationAccess,
                    controlState = controlState,
                    mediaState = mediaState,
                    albumArt = albumArt,
                    getCachedPackageIcon = getCachedPackageIcon,
                    loadPackageIcon = loadPackageIcon,
                    onSwitchMode = { activeShade = it },
                    onDismissNotification = onDismissNotification,
                    onClearAllNotifications = onClearAllNotifications,
                    onOpenPermissions = { activeSheet = ActiveSheet.PERMISSIONS },
                    onSetBrightness = onSetBrightness,
                    onSetVolume = onSetVolume,
                    onToggleFlashlight = onToggleFlashlight,
                    onToggleDnd = onToggleDnd,
                    onToggleSound = onToggleSound,
                    onToggleFocus = onToggleFocus,
                    onOpenWifi = onOpenWifi,
                    onOpenBluetooth = onOpenBluetooth,
                    onOpenBattery = onOpenBattery,
                    onOpenCast = onOpenCast,
                    onOpenLocation = onOpenLocation,
                    onOpenNullSettings = onOpenNullSettings,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrev = onSkipPrev,
                    onSkipNext = onSkipNext,
                    onDismissShade = { activeShade = null },
                )
            }
        }

        // Unlock Ripple Entrance Canvas
        if (preferences.unlockRippleEnabled) {
            UnlockRippleOverlay(triggerNonce = unlockRippleNonce)
        }
    }

    // Unified Flush Mobile Bottom Card Sheets (tap scrim or swipe down to close)
    when (activeSheet) {
        ActiveSheet.EDIT_QUOTE -> EditQuoteBottomSheet(
            currentQuote = preferences.homeQuote,
            onSave = onSaveQuote,
            onResetDefault = onResetQuote,
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )

        ActiveSheet.CLOCK_STYLES -> ClockStylePickerBottomSheet(
            activeStyle = preferences.clockStyle,
            weather = weather,
            onSelectStyle = onSelectClockStyle,
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )

        ActiveSheet.BROWSER_PICKER -> BrowserPickerBottomSheet(
            pendingQuery = pendingWebQuery,
            browsers = browsers,
            currentDefaultPkg = preferences.defaultBrowserPackage,
            getCachedPackageIcon = getCachedPackageIcon,
            loadPackageIcon = loadPackageIcon,
            onChoose = { pkg, always ->
                val q = pendingWebQuery
                pendingWebQuery = null
                if (q != null) {
                    onWebSearch(q, pkg, always)
                } else {
                    onWebSearch("", pkg, true)
                }
            },
            onDismiss = {
                pendingWebQuery = null
                activeSheet = ActiveSheet.NONE
            },
        )

        ActiveSheet.PERMISSIONS -> QuietPermissionsBottomSheet(
            permissionState = permissionState,
            onGrantNotificationAccess = onGrantNotificationAccess,
            onGrantLocation = onGrantLocation,
            onGrantWriteSettings = onGrantWriteSettings,
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )

        ActiveSheet.NONE -> Unit
    }
}

/**
 * Minimal monochrome Linux-style top status strip shown when Null overrides top system swipe on Home.
 */
@Composable
private fun NullMinimalTopStrip(
    notificationCount: Int,
    controlState: ControlCenterState,
    onOpenNotifications: () -> Unit,
    onOpenControlCenter: () -> Unit,
) {
    var timeLabel by remember { mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))) }
    LaunchedEffect(Unit) {
        while (true) {
            timeLabel = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            delay(15_000L)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenNotifications,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = timeLabel,
                color = NullColors.InkSecondary,
                fontFamily = NullFonts.Mono,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
            )
            if (notificationCount > 0) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(NullColors.PureWhite)
                )
            }
        }

        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenControlCenter,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (controlState.wifiEnabled) {
                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(13.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(Icons.Rounded.BatteryStd, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(14.dp))
                Text(
                    text = "${controlState.batteryPercent}%",
                    color = NullColors.InkSecondary,
                    fontFamily = NullFonts.Mono,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

/**
 * Modern sleek animated dropdown drawer underneath a held favorite row.
 * Zero label clipping ("Uninstall" fits cleanly), chevrons only, no "Shortcut" text spam.
 */
@Composable
private fun HoldAppDropdownPanel(
    shortcuts: List<AppShortcutItem>,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onUnpin: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(NullColors.Obsidian850)
            .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DropdownActionPill(Icons.Rounded.RemoveCircleOutline, "Unpin", onUnpin, Modifier.weight(1f))
            DropdownActionPill(Icons.Rounded.Info, "Info", onAppInfo, Modifier.weight(0.9f))
            DropdownActionPill(Icons.Rounded.DeleteOutline, "Uninstall", onUninstall, Modifier.weight(1.2f))
        }

        if (shortcuts.isNotEmpty()) {
            HorizontalDivider(color = NullColors.BorderSubtle)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                shortcuts.forEach { sc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onLaunchShortcut(sc) }
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = sc.shortLabel,
                            color = NullColors.InkPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = NullColors.InkTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DropdownActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(13.5.dp))
        Text(
            text = label,
            color = NullColors.PureWhite,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
