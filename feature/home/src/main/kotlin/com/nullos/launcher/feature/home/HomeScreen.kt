package com.nullos.launcher.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

enum class ActiveSheet { NONE, EDIT_QUOTE, CLOCK_STYLES, BROWSER_PICKER, PERMISSIONS }

/**
 * UX-04 · Null Launcher Home Screen Hub rendered transparently over the user's live system wallpaper.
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
    externalSheetRequest: ActiveSheet,
    onClearExternalSheetRequest: () -> Unit,
    loadIcon: suspend (ComponentKey) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    getShortcuts: (ComponentKey) -> List<AppShortcutItem>,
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
    onDismissGestureTip: () -> Unit,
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
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var pendingWebQuery by remember { mutableStateOf<String?>(null) }
    var showWaveScrubber by remember { mutableStateOf(false) }
    var showSearchOverlay by remember { mutableStateOf(false) }
    var activeShade by remember { mutableStateOf<ShadeMode?>(null) }
    var heldAppKey by remember { mutableStateOf<ComponentKey?>(null) }

    LaunchedEffect(externalSheetRequest) {
        if (externalSheetRequest != ActiveSheet.NONE) {
            activeSheet = externalSheetRequest
            onClearExternalSheetRequest()
        }
    }

    // Transparent over the user's live system wallpaper with a gentle readability scrim
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.HomeWallpaperScrim)
            .pointerInput(Unit) {
                var totalDragY = 0f
                var startX = 0f
                detectVerticalDragGestures(
                    onDragStart = { pos ->
                        totalDragY = 0f
                        startX = pos.x
                    },
                    onVerticalDrag = { _, dragAmount ->
                        totalDragY += dragAmount
                    },
                    onDragEnd = {
                        if (totalDragY > 90f) {
                            activeShade = if (startX < size.width * 0.5f) {
                                ShadeMode.NOTIFICATIONS
                            } else {
                                ShadeMode.CONTROL_CENTER
                            }
                        } else if (totalDragY < -90f) {
                            showSearchOverlay = true
                        }
                    },
                )
            }
            .combinedClickable(
                onClick = { heldAppKey = null },
                onLongClick = { onOpenNullSettings() },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Zone 1: Swipeable Top Widget Pager (8 Clock Styles <-> 50%-Covered Real Vinyl & Lyrics)
            TopWidgetPager(
                clockStyle = preferences.clockStyle,
                weather = weather,
                mediaState = mediaState,
                albumArt = albumArt,
                onLongPressClock = { activeSheet = ActiveSheet.CLOCK_STYLES },
                onToggleMediaPlay = onTogglePlayPause,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Zone 2: Uncontained Auto-Quoted Editorial Quote ("Edit your quote here")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { activeSheet = ActiveSheet.EDIT_QUOTE }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "“${preferences.homeQuote}”",
                    color = NullColors.InkSecondary.copy(alpha = 0.88f),
                    fontFamily = NullFonts.Serif,
                    fontSize = 18.5.sp,
                    lineHeight = 24.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (preferences.homeQuote == NullPreferences.DEFAULT_QUOTE) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit quote",
                        tint = NullColors.InkTertiary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Zone 3: Scaled-Up Favorites Waterfall (36dp circular monochrome logos · 19sp labels · 26dp spacing)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(end = 26.dp),
                verticalArrangement = Arrangement.spacedBy(NullSpacing.homeFavoriteGap),
            ) {
                items(favorites, key = { it.key.stableId }) { app ->
                    val isHeld = heldAppKey?.stableId == app.key.stableId
                    var bmp by remember(app.key.stableId) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(app.key.stableId) { bmp = loadIcon(app.key) }

                    if (isHeld) {
                        InPlaceHoldAppQuickCard(
                            app = app,
                            bitmap = bmp,
                            shortcuts = remember(app.key.stableId) { getShortcuts(app.key) },
                            onLaunchShortcut = {
                                heldAppKey = null
                                onLaunchShortcut(it)
                            },
                            onUnpin = {
                                heldAppKey = null
                                onUnpinFavorite(app.key)
                            },
                            onMoveUp = { onMoveFavorite(app.key, -1) },
                            onMoveDown = { onMoveFavorite(app.key, +1) },
                            onAppInfo = {
                                heldAppKey = null
                                onOpenAppInfo(app.key)
                            },
                            onUninstall = {
                                heldAppKey = null
                                onUninstallApp(app.key)
                            },
                        )
                    } else {
                        val badgeCount = notifications.count { it.packageName == app.key.packageName }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        heldAppKey = null
                                        onLaunchApp(app.key)
                                    },
                                    onLongClick = { heldAppKey = app.key },
                                )
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                MonochromeCircleAppIcon(
                                    bitmap = bmp,
                                    fallbackLetter = app.displayLabel,
                                    size = 36.dp,
                                )
                                Text(
                                    text = app.displayLabel,
                                    color = NullColors.InkPrimary,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 19.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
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
                    }
                }
            }

            // Dismissible first-run quiet gesture tip
            if (preferences.showGestureTip) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NullColors.Obsidian800)
                        .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismissGestureTip)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Slide right edge for A–Z · Hold clock to style · Hold space for Settings",
                        color = NullColors.InkSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(text = "×", color = NullColors.InkTertiary, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }

            // Zone 4: Full-Width Bottom Search Bar (opens Wave Scrubber / Hybrid Search)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .clip(CircleShape)
                    .background(NullColors.Obsidian850)
                    .border(1.dp, NullColors.BorderGlass, CircleShape)
                    .clickable { showSearchOverlay = true }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(18.dp))
                    Text(text = "Search apps or the web...", color = NullColors.InkTertiary, fontSize = 14.sp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "A-Z",
                        color = NullColors.InkSecondary,
                        fontFamily = NullFonts.Mono,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { showWaveScrubber = true },
                    )
                    OfficialNullSigil(
                        size = 18.dp,
                        modifier = Modifier.clickable(onClick = onOpenNullSettings),
                    )
                }
            }
        }

        // Right-Edge Wave Scrubber Handle Strip
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.55f)
                .width(34.dp)
                .clickable { showWaveScrubber = true },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .width(3.dp)
                    .height(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f))
            )
        }

        // Overlays: Wave Scrubber (UX-08A)
        AnimatedVisibility(visible = showWaveScrubber, enter = fadeIn(), exit = fadeOut()) {
            WaveAlphabetScrubberOverlay(
                alphabetIndex = alphabetIndex,
                initialLetter = null,
                loadIcon = loadIcon,
                onLaunchApp = {
                    showWaveScrubber = false
                    onLaunchApp(it)
                },
                onOpenSearch = {
                    showWaveScrubber = false
                    showSearchOverlay = true
                },
                onDismiss = { showWaveScrubber = false },
            )
        }

        // Overlays: Hybrid Search (UX-08B)
        AnimatedVisibility(visible = showSearchOverlay, enter = fadeIn(), exit = fadeOut()) {
            HybridSearchOverlay(
                allApps = allApps,
                loadIcon = loadIcon,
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

        // Overlays: Notifications & Control Center Shades (UX-13 & UX-14)
        AnimatedVisibility(visible = activeShade != null, enter = fadeIn(), exit = fadeOut()) {
            activeShade?.let { shadeMode ->
                SystemShadeOverlay(
                    mode = shadeMode,
                    notifications = notifications,
                    hasNotificationAccess = permissionState.hasNotificationAccess,
                    controlState = controlState,
                    mediaState = mediaState,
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

        // Unlock Ripple Entrance Canvas (UX-12)
        if (preferences.unlockRippleEnabled) {
            UnlockRippleOverlay(triggerNonce = unlockRippleNonce)
        }
    }

    // Unified Flush Mobile Bottom Card Sheets
    when (activeSheet) {
        ActiveSheet.EDIT_QUOTE -> EditQuoteBottomSheet(
            currentQuote = preferences.homeQuote,
            onSave = onSaveQuote,
            onResetDefault = onResetQuote,
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )

        ActiveSheet.CLOCK_STYLES -> ClockStylePickerBottomSheet(
            activeStyle = preferences.clockStyle,
            onSelectStyle = onSelectClockStyle,
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )

        ActiveSheet.BROWSER_PICKER -> BrowserPickerBottomSheet(
            pendingQuery = pendingWebQuery,
            browsers = browsers,
            currentDefaultPkg = preferences.defaultBrowserPackage,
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
 * UX-10 · In-Place Morphed Favorite Row Quick Actions Card.
 */
@Composable
private fun InPlaceHoldAppQuickCard(
    app: AppEntry,
    bitmap: ImageBitmap?,
    shortcuts: List<AppShortcutItem>,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onUnpin: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(NullColors.SheetSurface)
            .border(1.dp, NullColors.BorderGlassStrong, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MonochromeCircleAppIcon(bitmap = bitmap, fallbackLetter = app.displayLabel, size = 36.dp)
                Text(text = app.displayLabel, color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = NullColors.InkSecondary, modifier = Modifier.size(20.dp).clickable(onClick = onMoveUp))
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = NullColors.InkSecondary, modifier = Modifier.size(20.dp).clickable(onClick = onMoveDown))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickCardChip(Icons.Rounded.RemoveCircleOutline, "Unpin", onUnpin, Modifier.weight(1f))
            QuickCardChip(Icons.Rounded.Info, "App info", onAppInfo, Modifier.weight(1f))
            QuickCardChip(Icons.Rounded.DeleteOutline, "Uninstall", onUninstall, Modifier.weight(1f))
        }

        if (shortcuts.isNotEmpty()) {
            HorizontalDivider(color = NullColors.BorderSubtle)
            shortcuts.forEach { sc ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunchShortcut(sc) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = sc.shortLabel, color = NullColors.InkPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(text = "Shortcut", color = NullColors.InkTertiary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun QuickCardChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(14.dp))
        Text(text = label, color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, maxLines = 1)
    }
}
