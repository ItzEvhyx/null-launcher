package com.nullos.launcher.feature.home

import android.graphics.Rect
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.nullos.launcher.core.domain.model.ControlInlineNotice
import com.nullos.launcher.core.domain.model.GitHubContributions
import com.nullos.launcher.core.domain.model.InlineNotification
import com.nullos.launcher.core.domain.model.MediaState
import com.nullos.launcher.core.domain.model.MusicApp
import com.nullos.launcher.core.domain.model.NullPreferences
import com.nullos.launcher.core.domain.model.PermissionState
import com.nullos.launcher.core.domain.model.WeatherSnapshot
import com.nullos.launcher.core.domain.model.WebSearchPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

enum class ActiveSheet { NONE, EDIT_QUOTE, CLOCK_STYLES, BROWSER_PICKER, MUSIC_APP_PICKER, PERMISSIONS, EDIT_GITHUB }

@Stable
data class NullHomeUiState(
    val preferences: NullPreferences,
    val allApps: List<AppEntry>,
    val favorites: List<AppEntry>,
    val pinnedDockApps: List<AppEntry>,
    val alphabetIndex: AlphabetIndex,
    val weather: WeatherSnapshot,
    val mediaState: MediaState,
    val albumArt: ImageBitmap?,
    val blurredWallpaper: ImageBitmap?,
    val wallpaperPalette: List<Int>,
    val githubContributions: GitHubContributions,
    val notifications: List<InlineNotification>,
    val notificationSmallIcons: Map<String, ImageBitmap>,
    val notificationLargeIcons: Map<String, ImageBitmap>,
    val notificationPictures: Map<String, ImageBitmap>,
    val controlState: ControlCenterState,
    val controlNotice: ControlInlineNotice?,
    val permissionState: PermissionState,
    val browsers: List<BrowserApp>,
    val musicApps: List<MusicApp>,
    val weLifePackage: String,
    val unlockRippleNonce: Int,
    val systemStatusBarAnimating: Boolean = false,
    val externalSheetRequest: ActiveSheet,
)

@Immutable
data class NullHomeActions(
    val onClearExternalSheetRequest: () -> Unit,
    val onOverlayBlurChanged: (Boolean) -> Unit,
    val getCachedIcon: (ComponentKey) -> ImageBitmap?,
    val loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    val getCachedPackageIcon: (String) -> ImageBitmap?,
    val loadPackageIcon: suspend (String) -> ImageBitmap?,
    val fetchWebPreview: suspend (String) -> WebSearchPreview,
    val loadShortcuts: suspend (ComponentKey) -> List<AppShortcutItem>,
    val onOpenClockApp: () -> Unit,
    val onOpenGitHubApp: () -> Unit,
    val onSaveGitHubUsername: (String) -> Unit,
    val onOpenWeLife: () -> Unit,
    val onLaunchApp: (ComponentKey, View?, Rect?) -> Unit,
    val onLaunchShortcut: (AppShortcutItem) -> Unit,
    val onUnpinFavorite: (ComponentKey) -> Unit,
    val onMoveFavorite: (ComponentKey, Int) -> Unit,
    val onReorderFavorites: (List<ComponentKey>) -> Unit,
    val onOpenAppInfo: (ComponentKey) -> Unit,
    val onUninstallApp: (ComponentKey) -> Unit,
    val onSaveQuote: (String) -> Unit,
    val onResetQuote: () -> Unit,
    val onSelectClockStyle: (ClockStyle) -> Unit,
    val onWebSearch: (query: String, browserPkg: String?, saveAlways: Boolean) -> Unit,
    val onOpenMusicApp: (packageName: String, saveAlways: Boolean) -> Unit,
    val onOpenActiveOrDefaultMusicApp: () -> Boolean,
    val onDismissControlNotice: () -> Unit,
    val onOpenNullSettings: () -> Unit,
    val onOpenNotification: (String) -> Unit,
    val onTriggerNotificationAction: (key: String, actionIndex: Int, replyText: String?) -> Unit,
    val onDismissNotification: (String) -> Unit,
    val onForceCloseNotification: (key: String, packageName: String) -> Unit,
    val onClearAllNotifications: () -> Unit,
    val controlActions: ControlCenterActions,
    val onGrantNotificationAccess: () -> Unit,
    val onGrantLocation: () -> Unit,
    val onGrantWriteSettings: () -> Unit,
    val onGrantWallpaperBlur: () -> Unit,
    val onGrantDndAccess: () -> Unit,
    val onGrantUsageAccess: () -> Unit,
    val onGrantShizukuAccess: () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NullHomeScreen(
    state: NullHomeUiState,
    homeResetEvents: SharedFlow<Unit>,
    actions: NullHomeActions,
) {
    val view = LocalView.current
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var pendingWebQuery by remember { mutableStateOf<String?>(null) }
    var showWaveScrubber by remember { mutableStateOf(false) }
    var waveInitialIndex by remember { mutableStateOf(0) }
    var edgeScrubRootY by remember { mutableStateOf<Float?>(null) }
    var showSearchOverlay by remember { mutableStateOf(false) }
    var activeShade by remember { mutableStateOf<ShadeMode?>(null) }
    var heldAppKey by remember { mutableStateOf<ComponentKey?>(null) }

    val defaultBrowser = remember(state.browsers, state.preferences.defaultBrowserPackage) {
        state.browsers.firstOrNull { it.packageName == state.preferences.defaultBrowserPackage }
    }

    LaunchedEffect(state.externalSheetRequest) {
        if (state.externalSheetRequest != ActiveSheet.NONE) {
            activeSheet = state.externalSheetRequest
            actions.onClearExternalSheetRequest()
        }
    }

    // Event-driven Home reset: ONLY mutates state if an overlay/sheet is actually open (ZERO recompositions on idle Home return!)
    LaunchedEffect(homeResetEvents) {
        homeResetEvents.collect {
            if (showWaveScrubber) showWaveScrubber = false
            if (edgeScrubRootY != null) edgeScrubRootY = null
            if (showSearchOverlay) showSearchOverlay = false
            if (activeShade != null) activeShade = null
            if (heldAppKey != null) heldAppKey = null
            if (activeSheet != ActiveSheet.NONE) activeSheet = ActiveSheet.NONE
        }
    }

    val isFullScreenOverlay = showWaveScrubber || showSearchOverlay || activeShade != null
    val isOverlayOpen = isFullScreenOverlay || activeSheet != ActiveSheet.NONE
    // Only invoke WindowManager blur fallback when pre-blurred wallpaper texture is unavailable
    val shouldUseWindowBlur = isFullScreenOverlay && state.blurredWallpaper == null
    LaunchedEffect(shouldUseWindowBlur) {
        actions.onOverlayBlurChanged(shouldUseWindowBlur)
    }

    // Deferred State<Float> transforms read ONLY inside graphicsLayer{} -> ZERO full-screen recompositions at 120Hz!
    val homeScaleState = animateFloatAsState(
        targetValue = if (isFullScreenOverlay) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f),
        label = "homeScale",
    )
    val homeAlphaState = animateFloatAsState(
        targetValue = when {
            showWaveScrubber || showSearchOverlay -> 0.14f
            activeShade != null -> 0.18f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "homeAlpha",
    )
    val liveWallpaperBlurAlphaState = animateFloatAsState(
        targetValue = if (isFullScreenOverlay) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "liveWallpaperBlurAlpha",
    )

    // Non-snapshot coordinate holders: updated in onGloballyPositioned / pointerInput without triggering recomposition!
    val homeCoords = remember {
        object {
            var lastDownX = 0f
            var rootWidthPx = 1080f
        }
    }
    val isTouchingFavoritesList = remember { mutableStateOf(false) }
    var draggedFavKey by remember { mutableStateOf<String?>(null) }
    var draggedFavOffsetY by remember { mutableFloatStateOf(0f) }
    val isDraggingFavoriteState = rememberUpdatedState(draggedFavKey != null)
    val homeNestedScroll = remember {
        var overscrollY = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && !isOverlayOpen && !isDraggingFavoriteState.value) {
                    overscrollY += available.y
                    if (overscrollY > 82f) {
                        overscrollY = 0f
                        heldAppKey = null
                        activeShade = if (homeCoords.lastDownX < homeCoords.rootWidthPx * 0.5f) {
                            ShadeMode.NOTIFICATIONS
                        } else {
                            ShadeMode.CONTROL_CENTER
                        }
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

    val isOverlayOpenState = rememberUpdatedState(isOverlayOpen)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.HomeWallpaperScrim)
            .onGloballyPositioned { homeCoords.rootWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (isOverlayOpenState.value || isDraggingFavoriteState.value) return@awaitEachGesture
                    // Never interfere with Android's bottom gesture navigation / Recents swipe-up zone
                    if (down.position.y > size.height - 150f) return@awaitEachGesture
                    homeCoords.lastDownX = down.position.x
                    val startX = down.position.x
                    val startY = down.position.y
                    val isNearRightEdge = startX > size.width - 115f
                    var triggered = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            if (triggered) change.consume()
                            break
                        }
                        if (triggered) {
                            change.consume()
                            continue
                        }
                        if (isOverlayOpenState.value || isDraggingFavoriteState.value) break
                        val dx = change.position.x - startX
                        val dy = change.position.y - startY

                        // Downward swipe opens Notifications (left) or Control Center (right).
                        // Upward swipe intentionally does NOT open Search/All Apps (only pressing Search bar opens it).
                        if (!isNearRightEdge && dy > 68f && dy > abs(dx) * 1.25f) {
                            triggered = true
                            change.consume()
                            heldAppKey = null
                            activeShade = if (startX < size.width * 0.5f) {
                                ShadeMode.NOTIFICATIONS
                            } else {
                                ShadeMode.CONTROL_CENTER
                            }
                        }
                    }
                }
            },
    ) {
        // Pre-blurred wallpaper bitmap (blurred ONCE off-thread in WallpaperBlurBridge -> 0ms GPU blur cost per frame!)
        val liveWall = state.blurredWallpaper
        if (liveWall != null) {
            Image(
                bitmap = liveWall,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = liveWallpaperBlurAlphaState.value
                        scaleX = 1.04f
                        scaleY = 1.04f
                    },
            )
        }

        // HOME LAYER — Smooth depth push-back with ModulateAlpha (ZERO offscreen FBO, ZERO resume frame churn!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    val s = homeScaleState.value
                    scaleX = s
                    scaleY = s
                    alpha = homeAlphaState.value
                }
                .then(
                    if (isFullScreenOverlay) {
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
                        if (!isTouchingFavoritesList.value) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            actions.onOpenNullSettings()
                        }
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                // Flush right inside the top 36dp cutout status band; yield while OS status bar animates out (zero double-clock!)
                if (state.preferences.immersiveTopSwipeOverride && activeSheet == ActiveSheet.NONE) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = if (state.systemStatusBarAnimating) 0f else 1f
                        },
                    ) {
                        NullMinimalTopStrip(
                            use24HourClock = state.preferences.use24HourClock,
                            notifications = state.notifications,
                            smallIcons = state.notificationSmallIcons,
                            controlState = state.controlState,
                            onOpenNotifications = { activeShade = ShadeMode.NOTIFICATIONS },
                            onOpenControlCenter = { activeShade = ShadeMode.CONTROL_CENTER },
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(36.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    Spacer(modifier = Modifier.height(18.dp))

                // Zone 1: 3-Page Swipeable Top Widget Pager (Scaled-Up Clock · Compact Vinyl & Lyrics · Compact GitHub)
                TopWidgetPager(
                    clockStyle = state.preferences.clockStyle,
                    use24HourClock = state.preferences.use24HourClock,
                    weather = state.weather,
                    mediaState = state.mediaState,
                    albumArt = state.albumArt,
                    githubContributions = state.githubContributions,
                    onTapClock = actions.onOpenClockApp,
                    onLongPressClock = { activeSheet = ActiveSheet.CLOCK_STYLES },
                    onToggleMediaPlay = {
                        val idle = !state.mediaState.isPlaying &&
                            !state.mediaState.hasActiveSession &&
                            state.mediaState.title.isBlank()
                        if (idle) {
                            if (!actions.onOpenActiveOrDefaultMusicApp()) {
                                activeSheet = ActiveSheet.MUSIC_APP_PICKER
                            }
                        } else {
                            actions.controlActions.onTogglePlayPause()
                        }
                    },
                    onTapGitHub = {
                        if (state.preferences.githubUsername.isBlank()) {
                            activeSheet = ActiveSheet.EDIT_GITHUB
                        } else {
                            actions.onOpenGitHubApp()
                        }
                    },
                    onLongPressGitHub = { activeSheet = ActiveSheet.EDIT_GITHUB },
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Zone 2: Uncontained Auto-Quoted Pure-White Times New Roman Quote
                Text(
                    text = "“${state.preferences.homeQuote}”",
                    color = NullColors.PureWhite,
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

                // Zone 3: Scaled Favorites Waterfall (capped at 6 apps · pushed comfortably down by Clock widget!)
                val notifCountsByPkg = remember(state.notifications) {
                    state.notifications
                        .filter { !it.isOngoing }
                        .groupingBy { it.packageName }
                        .eachCount()
                }
                val favListState = rememberLazyListState()
                val favScope = rememberCoroutineScope()
                val displayedFavorites = remember { mutableStateListOf<AppEntry>() }

                LaunchedEffect(state.favorites, draggedFavKey) {
                    if (draggedFavKey == null) {
                        displayedFavorites.clear()
                        displayedFavorites.addAll(state.favorites)
                    }
                }

                LazyColumn(
                    state = favListState,
                    userScrollEnabled = draggedFavKey == null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(end = 34.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                isTouchingFavoritesList.value = true
                                try {
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        if (ev.changes.none { it.pressed }) break
                                    }
                                } finally {
                                    isTouchingFavoritesList.value = false
                                }
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(NullSpacing.homeFavoriteGap),
                ) {
                    items(displayedFavorites, key = { it.key.stableId }) { app ->
                        val isHeld = heldAppKey?.stableId == app.key.stableId && draggedFavKey == null
                        val isDraggingThis = draggedFavKey == app.key.stableId
                        val dragScaleState = animateFloatAsState(
                            targetValue = if (isDraggingThis) 1.04f else 1f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 540f),
                            label = "favRowDragScale",
                        )
                        FavoriteAppRow(
                            app = app,
                            isHeld = isHeld,
                            isDragging = isDraggingThis,
                            badgeCount = notifCountsByPkg[app.key.packageName] ?: 0,
                            getCachedIcon = actions.getCachedIcon,
                            loadIcon = actions.loadIcon,
                            loadShortcuts = actions.loadShortcuts,
                            onLaunchApp = { anchorView, bounds ->
                                heldAppKey = null
                                actions.onLaunchApp(app.key, anchorView, bounds)
                            },
                            onToggleHold = {
                                heldAppKey = if (isHeld) null else app.key
                            },
                            onClearHold = { heldAppKey = null },
                            onStartRowDrag = {
                                heldAppKey = null
                                draggedFavKey = app.key.stableId
                                draggedFavOffsetY = 0f
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            },
                            onRowDragDelta = { deltaY ->
                                if (draggedFavKey != app.key.stableId) return@FavoriteAppRow
                                draggedFavOffsetY += deltaY
                                val layoutInfo = favListState.layoutInfo
                                val visible = layoutInfo.visibleItemsInfo
                                val curInfo = visible.firstOrNull { it.key == app.key.stableId } ?: return@FavoriteAppRow
                                val curIdx = displayedFavorites.indexOfFirst { it.key.stableId == app.key.stableId }
                                // Wait for LazyColumn layout pass to commit any in-flight swap before swapping again
                                if (curIdx < 0 || curInfo.index != curIdx) return@FavoriteAppRow

                                val draggedCenter = curInfo.offset + (curInfo.size * 0.5f) + draggedFavOffsetY
                                val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
                                if (draggedCenter > viewportEnd - 72f && deltaY > 0f) {
                                    favScope.launch { favListState.scrollBy(20f) }
                                } else if (draggedCenter < 72f && deltaY < 0f) {
                                    favScope.launch { favListState.scrollBy(-20f) }
                                }

                                val targetInfo = when {
                                    deltaY > 0f -> visible.firstOrNull { other ->
                                        other.index == curIdx + 1 && draggedCenter > other.offset + other.size * 0.40f
                                    }
                                    deltaY < 0f -> visible.firstOrNull { other ->
                                        other.index == curIdx - 1 && draggedCenter < other.offset + other.size * 0.60f
                                    }
                                    else -> null
                                }
                                if (targetInfo != null) {
                                    val targetIdx = targetInfo.index.coerceIn(0, displayedFavorites.lastIndex)
                                    if (targetIdx != curIdx) {
                                        val moved = displayedFavorites.removeAt(curIdx)
                                        displayedFavorites.add(targetIdx, moved)
                                        draggedFavOffsetY += (curInfo.offset - targetInfo.offset)
                                        if (targetIdx == 0 || curIdx == 0) {
                                            favScope.launch { favListState.scrollToItem(0) }
                                        }
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                }
                            },
                            onRowDragEnd = { commit ->
                                if (draggedFavKey == app.key.stableId) {
                                    val finalOrder = displayedFavorites.map { it.key }
                                    draggedFavKey = null
                                    draggedFavOffsetY = 0f
                                    if (commit) actions.onReorderFavorites(finalOrder)
                                }
                            },
                            onMoveFavorite = { delta -> actions.onMoveFavorite(app.key, delta) },
                            onLaunchShortcut = {
                                heldAppKey = null
                                actions.onLaunchShortcut(it)
                            },
                            onUnpin = {
                                heldAppKey = null
                                actions.onUnpinFavorite(app.key)
                            },
                            onAppInfo = {
                                heldAppKey = null
                                actions.onOpenAppInfo(app.key)
                            },
                            onUninstall = {
                                heldAppKey = null
                                actions.onUninstallApp(app.key)
                            },
                            modifier = Modifier
                                .zIndex(if (isDraggingThis) 10f else 0f)
                                .then(
                                    if (!isDraggingThis) {
                                        Modifier.animateItem(
                                            placementSpec = spring(dampingRatio = 0.84f, stiffness = 460f),
                                        )
                                    } else Modifier
                                )
                                .graphicsLayer {
                                    translationY = if (isDraggingThis) draggedFavOffsetY else 0f
                                    val ds = dragScaleState.value
                                    scaleX = ds
                                    scaleY = ds
                                },
                        )
                    }
                }

                // Zone 4: Full-Width Bottom Search Pill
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
                        modifier = Modifier.clickable(onClick = actions.onOpenNullSettings),
                    )
                }
                }
            }
        }

        // Visible Idle Right-Edge Wave Scrubber Alphabet Column — tap or slide any letter to activate immediately!
        if (!showSearchOverlay && activeShade == null && activeSheet == ActiveSheet.NONE) {
            val edgeStripMetrics = remember {
                object {
                    var topInRoot = 0f
                    var heightPx = 1f
                }
            }
            val lettersCountState = rememberUpdatedState(state.alphabetIndex.letters.size)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.76f)
                    .width(48.dp)
                    .systemGestureExclusion()
                    .onGloballyPositioned { coords ->
                        edgeStripMetrics.topInRoot = coords.positionInRoot().y
                        edgeStripMetrics.heightPx = coords.size.height.toFloat().coerceAtLeast(1f)
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val initialRootY = edgeStripMetrics.topInRoot + down.position.y
                            val count = lettersCountState.value.coerceAtLeast(1)
                            val idx = ((down.position.y / edgeStripMetrics.heightPx) * count).toInt().coerceIn(0, count - 1)
                            down.consume()
                            heldAppKey = null
                            waveInitialIndex = idx
                            showWaveScrubber = true
                            edgeScrubRootY = initialRootY
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    edgeScrubRootY = null
                                    break
                                }
                                change.consume()
                                edgeScrubRootY = edgeStripMetrics.topInRoot + change.position.y
                            }
                            edgeScrubRootY = null
                        }
                    },
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (!showWaveScrubber && state.alphabetIndex.letters.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(end = 13.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        state.alphabetIndex.letters.forEach { ch ->
                            Text(
                                text = ch.toString(),
                                color = Color.White.copy(alpha = 0.46f),
                                fontFamily = NullFonts.Mono,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }

        NullHomeOverlaysHost(
            state = state,
            actions = actions,
            defaultBrowser = defaultBrowser,
            showWaveScrubber = showWaveScrubber,
            waveInitialIndex = waveInitialIndex,
            edgeScrubRootY = edgeScrubRootY,
            showSearchOverlay = showSearchOverlay,
            activeShade = activeShade,
            onCloseScrubber = {
                showWaveScrubber = false
                edgeScrubRootY = null
            },
            onOpenSearchFromScrubber = {
                showWaveScrubber = false
                edgeScrubRootY = null
                showSearchOverlay = true
            },
            onCloseSearch = { showSearchOverlay = false },
            onRequestBrowserPicker = { q ->
                showSearchOverlay = false
                pendingWebQuery = q
                activeSheet = ActiveSheet.BROWSER_PICKER
            },
            onShadeChanged = { activeShade = it },
            onOpenPermissions = { activeSheet = ActiveSheet.PERMISSIONS },
            onRequestMusicPicker = {
                activeShade = null
                activeSheet = ActiveSheet.MUSIC_APP_PICKER
            },
        )
    }

    NullHomeSheetsHost(
        state = state,
        actions = actions,
        activeSheet = activeSheet,
        pendingWebQuery = pendingWebQuery,
        onClearPendingWebQuery = { pendingWebQuery = null },
        onDismissSheet = { activeSheet = ActiveSheet.NONE },
    )
}

@Composable
private fun NullHomeOverlaysHost(
    state: NullHomeUiState,
    actions: NullHomeActions,
    defaultBrowser: BrowserApp?,
    showWaveScrubber: Boolean,
    waveInitialIndex: Int,
    edgeScrubRootY: Float?,
    showSearchOverlay: Boolean,
    activeShade: ShadeMode?,
    onCloseScrubber: () -> Unit,
    onOpenSearchFromScrubber: () -> Unit,
    onCloseSearch: () -> Unit,
    onRequestBrowserPicker: (String) -> Unit,
    onShadeChanged: (ShadeMode?) -> Unit,
    onOpenPermissions: () -> Unit,
    onRequestMusicPicker: () -> Unit,
) {
    val overlayScope = rememberCoroutineScope()

    AnimatedVisibility(
        visible = showWaveScrubber,
        enter = fadeIn(tween(170, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(145, easing = FastOutSlowInEasing)),
    ) {
        WaveAlphabetScrubberOverlay(
            alphabetIndex = state.alphabetIndex,
            pinnedDockApps = state.pinnedDockApps,
            initialActiveIndex = waveInitialIndex,
            externalRootTouchY = edgeScrubRootY,
            getCachedIcon = actions.getCachedIcon,
            loadIcon = actions.loadIcon,
            onLaunchApp = { key, anchorView, bounds ->
                actions.onLaunchApp(key, anchorView, bounds)
                // Dismiss smoothly after the OS app-reveal transition has covered the screen (zero Home flash!)
                overlayScope.launch {
                    delay(260L)
                    onCloseScrubber()
                }
            },
            onOpenSearch = onOpenSearchFromScrubber,
            onDismiss = onCloseScrubber,
        )
    }

    AnimatedVisibility(
        visible = showSearchOverlay,
        enter = slideInVertically(spring(dampingRatio = 0.90f, stiffness = 360f)) { it / 14 } +
            fadeIn(tween(180, easing = FastOutSlowInEasing)),
        exit = slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { it / 14 } +
            fadeOut(tween(145, easing = FastOutSlowInEasing)),
    ) {
        HybridSearchOverlay(
            allApps = state.allApps,
            pinnedDockApps = state.pinnedDockApps,
            defaultBrowser = defaultBrowser,
            getCachedIcon = actions.getCachedIcon,
            loadIcon = actions.loadIcon,
            getCachedPackageIcon = actions.getCachedPackageIcon,
            loadPackageIcon = actions.loadPackageIcon,
            fetchWebPreview = actions.fetchWebPreview,
            onLaunchApp = { key, anchorView, bounds ->
                actions.onLaunchApp(key, anchorView, bounds)
                overlayScope.launch {
                    delay(260L)
                    onCloseSearch()
                }
            },
            onWebSearch = { q ->
                if (state.preferences.defaultBrowserPackage.isNullOrBlank()) {
                    onRequestBrowserPicker(q)
                } else {
                    onCloseSearch()
                    actions.onWebSearch(q, state.preferences.defaultBrowserPackage, false)
                }
            },
            onOpenNullSettings = actions.onOpenNullSettings,
            onDismiss = onCloseSearch,
        )
    }

    AnimatedVisibility(
        visible = activeShade != null,
        enter = slideInVertically(spring(dampingRatio = 0.90f, stiffness = 340f)) { -it / 12 } +
            fadeIn(tween(180, easing = FastOutSlowInEasing)),
        exit = slideOutVertically(tween(165, easing = FastOutSlowInEasing)) { -it / 14 } +
            fadeOut(tween(150, easing = FastOutSlowInEasing)),
    ) {
        activeShade?.let { shadeMode ->
            SystemShadeOverlay(
                mode = shadeMode,
                notifications = state.notifications,
                notificationSmallIcons = state.notificationSmallIcons,
                notificationLargeIcons = state.notificationLargeIcons,
                notificationPictures = state.notificationPictures,
                hasNotificationAccess = state.permissionState.hasNotificationAccess,
                controlState = state.controlState,
                controlNotice = state.controlNotice,
                mediaState = state.mediaState,
                albumArt = state.albumArt,
                weLifePackage = state.weLifePackage,
                getCachedPackageIcon = actions.getCachedPackageIcon,
                loadPackageIcon = actions.loadPackageIcon,
                onSwitchMode = onShadeChanged,
                onOpenNotification = actions.onOpenNotification,
                onTriggerNotificationAction = actions.onTriggerNotificationAction,
                onDismissNotification = actions.onDismissNotification,
                onForceCloseNotification = actions.onForceCloseNotification,
                onClearAllNotifications = actions.onClearAllNotifications,
                onOpenPermissions = onOpenPermissions,
                onDismissNotice = actions.onDismissControlNotice,
                onNoticeAction = { notice ->
                    when {
                        notice.isDndAction -> actions.onGrantDndAccess()
                        notice.isShizukuAction -> actions.onGrantShizukuAccess()
                        else -> onOpenPermissions()
                    }
                },
                controlActions = actions.controlActions.copy(
                    onTapMusicPlayer = {
                        if (!actions.onOpenActiveOrDefaultMusicApp()) {
                            onRequestMusicPicker()
                        }
                    },
                ),
                onDismissShade = { onShadeChanged(null) },
            )
        }
    }

    if (state.preferences.unlockRippleEnabled) {
        UnlockRippleOverlay(triggerNonce = state.unlockRippleNonce)
    }
}

@Composable
private fun NullHomeSheetsHost(
    state: NullHomeUiState,
    actions: NullHomeActions,
    activeSheet: ActiveSheet,
    pendingWebQuery: String?,
    onClearPendingWebQuery: () -> Unit,
    onDismissSheet: () -> Unit,
) {
    when (activeSheet) {
        ActiveSheet.EDIT_QUOTE -> EditQuoteBottomSheet(
            currentQuote = state.preferences.homeQuote,
            onSave = actions.onSaveQuote,
            onResetDefault = actions.onResetQuote,
            onDismiss = onDismissSheet,
        )

        ActiveSheet.EDIT_GITHUB -> EditGitHubUserBottomSheet(
            currentUsername = state.preferences.githubUsername,
            onSave = actions.onSaveGitHubUsername,
            onDismiss = onDismissSheet,
        )

        ActiveSheet.CLOCK_STYLES -> ClockStylePickerBottomSheet(
            activeStyle = state.preferences.clockStyle,
            use24HourClock = state.preferences.use24HourClock,
            weather = state.weather,
            onSelectStyle = actions.onSelectClockStyle,
            onDismiss = onDismissSheet,
        )

        ActiveSheet.BROWSER_PICKER -> BrowserPickerBottomSheet(
            pendingQuery = pendingWebQuery,
            browsers = state.browsers,
            currentDefaultPkg = state.preferences.defaultBrowserPackage,
            getCachedPackageIcon = actions.getCachedPackageIcon,
            loadPackageIcon = actions.loadPackageIcon,
            onChoose = { pkg, always ->
                val q = pendingWebQuery
                onClearPendingWebQuery()
                if (q != null) {
                    actions.onWebSearch(q, pkg, always)
                } else {
                    actions.onWebSearch("", pkg, true)
                }
            },
            onDismiss = {
                onClearPendingWebQuery()
                onDismissSheet()
            },
        )

        ActiveSheet.MUSIC_APP_PICKER -> MusicAppPickerBottomSheet(
            musicApps = state.musicApps,
            allApps = state.allApps,
            currentDefaultPkg = state.preferences.defaultMusicAppPackage,
            getCachedPackageIcon = actions.getCachedPackageIcon,
            loadPackageIcon = actions.loadPackageIcon,
            onChoose = { pkg, always ->
                actions.onOpenMusicApp(pkg, always)
            },
            onDismiss = onDismissSheet,
        )

        ActiveSheet.PERMISSIONS -> QuietPermissionsBottomSheet(
            permissionState = state.permissionState,
            onGrantNotificationAccess = actions.onGrantNotificationAccess,
            onGrantLocation = actions.onGrantLocation,
            onGrantWriteSettings = actions.onGrantWriteSettings,
            onGrantWallpaperBlur = actions.onGrantWallpaperBlur,
            onGrantDndAccess = actions.onGrantDndAccess,
            onGrantUsageAccess = actions.onGrantUsageAccess,
            onGrantShizukuAccess = actions.onGrantShizukuAccess,
            onDismiss = onDismissSheet,
        )

        ActiveSheet.NONE -> Unit
    }
}

/**
 * Monochrome Top Status Strip mirroring native Android status bar cleanly:
 * Left: 12hr/24hr time + live monochrome notification icons
 * Right: Wi-Fi + VoLTE pill + 4G/5G signal bars + Battery pill
 */
@Composable
private fun NullMinimalTopStrip(
    use24HourClock: Boolean,
    notifications: List<InlineNotification>,
    smallIcons: Map<String, ImageBitmap>,
    controlState: ControlCenterState,
    onOpenNotifications: () -> Unit,
    onOpenControlCenter: () -> Unit,
) {
    val pattern = if (use24HourClock) "HH:mm" else "h:mm"
    var timeLabel by remember(pattern) { mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern(pattern))) }
    LaunchedEffect(pattern) {
        while (true) {
            timeLabel = LocalTime.now().format(DateTimeFormatter.ofPattern(pattern))
            delay(15_000L)
        }
    }

    val distinctNotifIcons = remember(notifications, smallIcons) {
        notifications
            .distinctBy { it.packageName }
            .mapNotNull { smallIcons[it.key] }
            .take(3)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Time + live monochrome notification icons
        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenNotifications,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = timeLabel,
                color = NullColors.InkPrimary,
                fontFamily = NullFonts.Sans,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
            )
            if (distinctNotifIcons.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    distinctNotifIcons.forEach { bmp ->
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(NullColors.InkPrimary.copy(alpha = 0.88f)),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    if (notifications.distinctBy { it.packageName }.size > 3) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(NullColors.InkSecondary)
                        )
                    }
                }
            } else if (notifications.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(NullColors.PureWhite)
                )
            }
        }

        // Right: Wi-Fi + VoLTE pill + 4G/Signal Bars + Battery Pill
        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenControlCenter,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (controlState.wifiEnabled) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = NullColors.InkPrimary,
                    modifier = Modifier.size(13.5.dp),
                )
            }

            if (controlState.volteActive) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.5.dp))
                        .background(NullColors.PureWhite)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "VoLTE",
                        color = NullColors.PureBlack,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 7.5.sp,
                        lineHeight = 8.sp,
                    )
                }
            }

            // Network type + 4 ascending signal bars
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (controlState.networkTypeLabel.isNotBlank()) {
                    Text(
                        text = controlState.networkTypeLabel,
                        color = NullColors.InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        modifier = Modifier.padding(bottom = 1.dp),
                    )
                }
                SignalBarsGlyph(bars = controlState.signalBars)
            }

            // Crisp monochrome Battery pill (matches native status bar pill)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(NullColors.PureWhite)
                        .padding(horizontal = 4.5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${controlState.batteryPercent}",
                        color = NullColors.PureBlack,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(topEnd = 1.5.dp, bottomEnd = 1.5.dp))
                        .background(NullColors.PureWhite.copy(alpha = 0.85f))
                )
            }
        }
    }
}

@Composable
private fun SignalBarsGlyph(bars: Int) {
    val activeBars = bars.coerceIn(0, 4)
    Canvas(modifier = Modifier.width(14.dp).height(10.dp)) {
        val barCount = 4
        val gap = 1.6.dp.toPx()
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val hFrac = (i + 1) / barCount.toFloat()
            val h = size.height * (0.28f + 0.72f * hFrac)
            val lit = i < activeBars
            drawRoundRect(
                color = if (lit) Color.White else Color.White.copy(alpha = 0.25f),
                topLeft = Offset(i * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteAppRow(
    app: AppEntry,
    isHeld: Boolean,
    isDragging: Boolean,
    badgeCount: Int,
    getCachedIcon: (ComponentKey) -> ImageBitmap?,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    loadShortcuts: suspend (ComponentKey) -> List<AppShortcutItem>,
    onLaunchApp: (View, Rect?) -> Unit,
    onToggleHold: () -> Unit,
    onClearHold: () -> Unit,
    onStartRowDrag: () -> Unit,
    onRowDragDelta: (Float) -> Unit,
    onRowDragEnd: (Boolean) -> Unit,
    onMoveFavorite: (Int) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onUnpin: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var bmp by remember(app.key.stableId) { mutableStateOf(getCachedIcon(app.key)) }
    if (bmp == null) {
        LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }
    }

    // Load shortcuts lazily off the Main Thread ONLY when the user holds this app!
    var shortcuts by remember(app.key.stableId) { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
    LaunchedEffect(isHeld, app.key.stableId) {
        if (isHeld) {
            shortcuts = loadShortcuts(app.key)
        }
    }

    // Non-snapshot screen Rect holder so onGloballyPositioned NEVER causes recomposition on resume!
    val iconBoundsHolder = remember(app.key.stableId) {
        object { var rect: Rect? = null }
    }

    // Crisp tactile press-down squish + luminous white ring on ACTION_DOWN;
    // zero post-launch Animatable loops so SurfaceFlinger's open transition NEVER stalls DequeueBuffer!
    val iconInteraction = remember { MutableInteractionSource() }
    val isPressed by iconInteraction.collectIsPressedAsState()
    val pressProgressState = animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing),
        label = "favIconPressProg",
    )
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1f,
        animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing),
        label = "favIconPress",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 430f),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .drawBehind {
                    val rowBgAlpha = when {
                        isDragging -> 0.16f
                        isHeld -> 0.09f
                        else -> pressProgressState.value * 0.10f
                    }
                    if (rowBgAlpha > 0.002f) {
                        drawRect(Color.White.copy(alpha = rowBgAlpha))
                    }
                }
                .then(
                    if (isDragging) {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    } else Modifier
                )
                .padding(
                    horizontal = if (isHeld || isDragging) 10.dp else 2.dp,
                    vertical = if (isHeld || isDragging) 7.dp else 2.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(15.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Strict Icon-Only Tap Hit Area with press squish, glow halo, and icon-origin app launch reveal!
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .onGloballyPositioned { coords ->
                            val win = coords.boundsInWindow()
                            val loc = IntArray(2)
                            view.getLocationOnScreen(loc)
                            iconBoundsHolder.rect = Rect(
                                (win.left + loc[0]).roundToInt(),
                                (win.top + loc[1]).roundToInt(),
                                (win.right + loc[0]).roundToInt(),
                                (win.bottom + loc[1]).roundToInt(),
                            )
                        }
                        .graphicsLayer {
                            val s = pressScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                        .clip(CircleShape)
                        .drawWithContent {
                            val p = pressProgressState.value
                            val fillAlpha = (p * 0.28f).coerceIn(0f, 0.35f)
                            if (fillAlpha > 0.004f) {
                                drawCircle(Color.White.copy(alpha = fillAlpha))
                            }
                            drawContent()
                            val ringAlpha = p * 0.90f
                            if (ringAlpha > 0.01f) {
                                val strokePx = 1.6.dp.toPx()
                                drawCircle(
                                    color = Color.White.copy(alpha = ringAlpha),
                                    radius = (size.minDimension - strokePx) * 0.5f,
                                    style = Stroke(width = strokePx),
                                )
                            }
                        }
                        .combinedClickable(
                            interactionSource = iconInteraction,
                            indication = null,
                            onClick = {
                                if (isHeld) {
                                    onClearHold()
                                } else {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    // Instant 0ms launch — zero post-click animation frames fighting OS transition!
                                    onLaunchApp(view, iconBoundsHolder.rect)
                                }
                            },
                            onLongClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onToggleHold()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    MonochromeCircleAppIcon(
                        bitmap = bmp,
                        fallbackLetter = app.displayLabel,
                        size = 34.dp,
                    )
                }

                // Label does NOT launch the app on tap; holding & dragging on the label/row reorders vertically!
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .pointerInput(app.key.stableId) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { onStartRowDrag() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onRowDragDelta(dragAmount.y)
                                },
                                onDragEnd = { onRowDragEnd(true) },
                                onDragCancel = { onRowDragEnd(false) },
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClearHold,
                        )
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = app.displayLabel,
                        color = if (isPressed || isDragging) NullColors.PureWhite else NullColors.InkPrimary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 17.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
                            .clickable { onMoveFavorite(-1) }
                            .padding(2.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Move down",
                        tint = NullColors.InkSecondary,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { onMoveFavorite(+1) }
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

        if (isHeld) {
            HoldAppDropdownPanel(
                shortcuts = shortcuts,
                onLaunchShortcut = onLaunchShortcut,
                onUnpin = onUnpin,
                onAppInfo = onAppInfo,
                onUninstall = onUninstall,
            )
        }
    }
}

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
            .background(Color(0xE6141414))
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
