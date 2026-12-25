package com.nullos.launcher.feature.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

enum class ActiveSheet { NONE, EDIT_QUOTE, CLOCK_STYLES, BROWSER_PICKER, MUSIC_APP_PICKER, PERMISSIONS, EDIT_GITHUB }

data class NullHomeUiState(
    val preferences: NullPreferences,
    val allApps: List<AppEntry>,
    val favorites: List<AppEntry>,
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
    val homeResetNonce: Int,
    val externalSheetRequest: ActiveSheet,
)

data class NullHomeActions(
    val onClearExternalSheetRequest: () -> Unit,
    val onOverlayBlurChanged: (Boolean) -> Unit,
    val getCachedIcon: (ComponentKey) -> ImageBitmap?,
    val loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    val getCachedPackageIcon: (String) -> ImageBitmap?,
    val loadPackageIcon: suspend (String) -> ImageBitmap?,
    val fetchWebPreview: suspend (String) -> WebSearchPreview,
    val getShortcuts: (ComponentKey) -> List<AppShortcutItem>,
    val onOpenClockApp: () -> Unit,
    val onOpenGitHubApp: () -> Unit,
    val onSaveGitHubUsername: (String) -> Unit,
    val onOpenWeLife: () -> Unit,
    val onLaunchApp: (ComponentKey) -> Unit,
    val onLaunchShortcut: (AppShortcutItem) -> Unit,
    val onUnpinFavorite: (ComponentKey) -> Unit,
    val onMoveFavorite: (ComponentKey, Int) -> Unit,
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
    val onClearAllNotifications: () -> Unit,
    val controlActions: ControlCenterActions,
    val onGrantNotificationAccess: () -> Unit,
    val onGrantLocation: () -> Unit,
    val onGrantWriteSettings: () -> Unit,
    val onGrantWallpaperBlur: () -> Unit,
    val onGrantDndAccess: () -> Unit,
    val onGrantShizukuAccess: () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NullHomeScreen(
    state: NullHomeUiState,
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

    // Track the initial homeResetNonce so re-mounting Home after returning from Settings
    // NEVER wipes an incoming externalSheetRequest (e.g. Permissions, Clock Style, Edit Quote)!
    var lastHandledResetNonce by remember { mutableStateOf(state.homeResetNonce) }
    LaunchedEffect(state.homeResetNonce) {
        if (state.homeResetNonce > lastHandledResetNonce) {
            lastHandledResetNonce = state.homeResetNonce
            showWaveScrubber = false
            edgeScrubRootY = null
            showSearchOverlay = false
            activeShade = null
            heldAppKey = null
            activeSheet = ActiveSheet.NONE
        }
    }

    val isFullScreenOverlay = showWaveScrubber || showSearchOverlay || activeShade != null
    val isOverlayOpen = isFullScreenOverlay || activeSheet != ActiveSheet.NONE
    val shouldBlurWallpaper = isFullScreenOverlay
    LaunchedEffect(shouldBlurWallpaper) {
        actions.onOverlayBlurChanged(shouldBlurWallpaper)
    }

    // Keep Home 100% sharp & visible when a bottom sheet (e.g. Edit Quote) is open;
    // only softly blur/scale Home behind full-screen overlays (Shades, Search, Wave Scrubber).
    val homeScale by animateFloatAsState(
        targetValue = if (isFullScreenOverlay) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f),
        label = "homeScale",
    )
    val homeAlpha by animateFloatAsState(
        targetValue = when {
            showWaveScrubber || showSearchOverlay -> 0.16f
            activeShade != null -> 0.20f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f),
        label = "homeAlpha",
    )
    val liveWallpaperBlurAlpha by animateFloatAsState(
        targetValue = if (isFullScreenOverlay) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f),
        label = "liveWallpaperBlurAlpha",
    )

    var lastDownX by remember { mutableStateOf(0f) }
    var rootWidthPx by remember { mutableStateOf(1080f) }
    val homeNestedScroll = remember {
        var overscrollY = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && !isOverlayOpen) {
                    overscrollY += available.y
                    if (overscrollY > 82f) {
                        overscrollY = 0f
                        heldAppKey = null
                        activeShade = if (lastDownX < rootWidthPx * 0.5f) {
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
            .onGloballyPositioned { rootWidthPx = it.size.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (isOverlayOpenState.value) return@awaitEachGesture
                    lastDownX = down.position.x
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
                        if (isOverlayOpenState.value) break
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
        // Optional Live Blurred Wallpaper behind full-screen overlays (when Wallpaper Glass Blur is granted)
        val liveWall = state.blurredWallpaper
        if (liveWall != null && liveWallpaperBlurAlpha > 0.01f) {
            Image(
                bitmap = liveWall,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = liveWallpaperBlurAlpha
                        scaleX = 1.06f
                        scaleY = 1.06f
                    }
                    .blur(28.dp, BlurredEdgeTreatment.Unbounded),
            )
        }

        // HOME LAYER — Stays 100% sharp & visible behind bottom sheets (Edit Quote, Clock Styles, etc.);
        // only blurs + touch-locks behind full-screen Shades / Search / Wave Scrubber!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = homeScale
                    scaleY = homeScale
                    alpha = homeAlpha
                }
                .then(
                    if (isFullScreenOverlay) {
                        Modifier
                            .blur(22.dp, BlurredEdgeTreatment.Unbounded)
                            .pointerInput(Unit) {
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
                        actions.onOpenNullSettings()
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                // Flush right inside the top 36dp cutout status band; yield to system bar while a ModalBottomSheet dialog is open
                if (state.preferences.immersiveTopSwipeOverride && activeSheet == ActiveSheet.NONE) {
                    NullMinimalTopStrip(
                        use24HourClock = state.preferences.use24HourClock,
                        notifications = state.notifications,
                        smallIcons = state.notificationSmallIcons,
                        controlState = state.controlState,
                        onOpenNotifications = { activeShade = ShadeMode.NOTIFICATIONS },
                        onOpenControlCenter = { activeShade = ShadeMode.CONTROL_CENTER },
                    )
                } else {
                    Spacer(modifier = Modifier.height(36.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                // Zone 1: 3-Page Swipeable Top Widget Pager (Clock · Vinyl & Lyrics · GitHub Contributions)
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
                    onTapGitHub = actions.onOpenGitHubApp,
                    onLongPressGitHub = { activeSheet = ActiveSheet.EDIT_GITHUB },
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Zone 2: Uncontained Auto-Quoted Times New Roman Quote
                Text(
                    text = "“${state.preferences.homeQuote}”",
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

                Spacer(modifier = Modifier.height(14.dp))

                // Zone 3: Scaled Favorites Waterfall (up to 9 apps · tap hit area strictly limited to app logo/icon!)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(end = 34.dp),
                    verticalArrangement = Arrangement.spacedBy(NullSpacing.homeFavoriteGap),
                ) {
                    items(state.favorites, key = { it.key.stableId }) { app ->
                        val isHeld = heldAppKey?.stableId == app.key.stableId
                        var bmp by remember(app.key.stableId) { mutableStateOf(actions.getCachedIcon(app.key)) }
                        if (bmp == null) {
                            LaunchedEffect(app.key.stableId) { bmp = actions.loadIcon(app.key) }
                        }
                        val badgeCount = state.notifications.count { it.packageName == app.key.packageName && !it.isOngoing }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isHeld) Color.White.copy(alpha = 0.09f) else Color.Transparent)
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
                                    // Strict Icon-Only Tap Hit Area — only tapping the circular app logo opens the app!
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                onClick = {
                                                    if (isHeld) {
                                                        heldAppKey = null
                                                    } else {
                                                        heldAppKey = null
                                                        actions.onLaunchApp(app.key)
                                                    }
                                                },
                                                onLongClick = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                    heldAppKey = if (isHeld) null else app.key
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        MonochromeCircleAppIcon(
                                            bitmap = bmp,
                                            fallbackLetter = app.displayLabel,
                                            size = 30.dp,
                                        )
                                    }

                                    // Label does NOT launch the app on tap (long-press still toggles quick options)
                                    Text(
                                        text = app.displayLabel,
                                        color = NullColors.InkPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 16.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { heldAppKey = null },
                                            onLongClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                heldAppKey = if (isHeld) null else app.key
                                            },
                                        ),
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
                                                .clickable { actions.onMoveFavorite(app.key, -1) }
                                                .padding(2.dp),
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Move down",
                                            tint = NullColors.InkSecondary,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .clickable { actions.onMoveFavorite(app.key, +1) }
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

                            AnimatedVisibility(
                                visible = isHeld,
                                enter = expandVertically(
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f),
                                    expandFrom = Alignment.Top,
                                ) + fadeIn(spring(stiffness = 700f)),
                                exit = shrinkVertically(
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 680f),
                                    shrinkTowards = Alignment.Top,
                                ) + fadeOut(spring(stiffness = 700f)),
                            ) {
                                HoldAppDropdownPanel(
                                    shortcuts = remember(app.key.stableId) { actions.getShortcuts(app.key) },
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
                                )
                            }
                        }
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
            var edgeStripTopInRoot by remember { mutableStateOf(0f) }
            var edgeStripHeightPx by remember { mutableStateOf(1f) }
            val lettersCountState = rememberUpdatedState(state.alphabetIndex.letters.size)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.76f)
                    .width(42.dp)
                    .onGloballyPositioned { coords ->
                        edgeStripTopInRoot = coords.positionInRoot().y
                        edgeStripHeightPx = coords.size.height.toFloat().coerceAtLeast(1f)
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val initialRootY = edgeStripTopInRoot + down.position.y
                            val count = lettersCountState.value.coerceAtLeast(1)
                            val idx = ((down.position.y / edgeStripHeightPx) * count).toInt().coerceIn(0, count - 1)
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
                                edgeScrubRootY = edgeStripTopInRoot + change.position.y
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
                            .padding(end = 10.dp),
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
    AnimatedVisibility(
        visible = showWaveScrubber,
        enter = fadeIn(spring(stiffness = 700f)),
        exit = fadeOut(spring(stiffness = 700f)),
    ) {
        WaveAlphabetScrubberOverlay(
            alphabetIndex = state.alphabetIndex,
            initialActiveIndex = waveInitialIndex,
            externalRootTouchY = edgeScrubRootY,
            getCachedIcon = actions.getCachedIcon,
            loadIcon = actions.loadIcon,
            onLaunchApp = {
                onCloseScrubber()
                actions.onLaunchApp(it)
            },
            onOpenSearch = onOpenSearchFromScrubber,
            onDismiss = onCloseScrubber,
        )
    }

    AnimatedVisibility(
        visible = showSearchOverlay,
        enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 680f)) { it / 10 } + fadeIn(spring(stiffness = 700f)),
        exit = slideOutVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 720f)) { it / 10 } + fadeOut(spring(stiffness = 700f)),
    ) {
        HybridSearchOverlay(
            allApps = state.allApps,
            defaultBrowser = defaultBrowser,
            getCachedIcon = actions.getCachedIcon,
            loadIcon = actions.loadIcon,
            getCachedPackageIcon = actions.getCachedPackageIcon,
            loadPackageIcon = actions.loadPackageIcon,
            fetchWebPreview = actions.fetchWebPreview,
            onLaunchApp = actions.onLaunchApp,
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
        enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 650f)) { -it / 8 } + fadeIn(spring(stiffness = 700f)),
        exit = slideOutVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 720f)) { -it / 8 } + fadeOut(spring(stiffness = 700f)),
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
