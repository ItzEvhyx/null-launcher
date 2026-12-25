package com.nullos.launcher.feature.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.R
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.component.NullMonochromeColorFilter
import com.nullos.launcher.core.designsystem.component.NullSecondaryPillButton
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.designsystem.theme.NullRadii
import com.nullos.launcher.core.domain.model.ControlCenterState
import com.nullos.launcher.core.domain.model.InlineNotification
import com.nullos.launcher.core.domain.model.MediaState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun UnlockRippleOverlay(
    triggerNonce: Int,
    onAnimationComplete: () -> Unit = {},
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerNonce) {
        if (triggerNonce <= 0) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)),
        )
        onAnimationComplete()
    }

    val p = progress.value
    if (p > 0.001f && p < 0.999f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val origin = Offset(size.width * 0.5f, size.height * 0.80f)
            val maxR = hypot(size.width, size.height) * 1.05f
            for (i in 0 until 4) {
                val local = ((p - i * 0.09f) / (1f - i * 0.09f)).coerceIn(0f, 1f)
                if (local <= 0f) continue
                val radius = 24f + local * maxR
                val alpha = (1f - local) * (0.76f - i * 0.14f)
                drawCircle(
                    color = Color.White.copy(alpha = alpha.coerceAtLeast(0f)),
                    radius = radius,
                    center = origin,
                    style = Stroke(width = ((3.5f - i * 0.5f) * (1f - local)).coerceAtLeast(0.8f)),
                )
            }
        }
    }
}

enum class ShadeMode { NOTIFICATIONS, CONTROL_CENTER }

@Composable
fun SystemShadeOverlay(
    mode: ShadeMode,
    notifications: List<InlineNotification>,
    notificationSmallIcons: Map<String, ImageBitmap>,
    hasNotificationAccess: Boolean,
    controlState: ControlCenterState,
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    weLifePackage: String,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onSwitchMode: (ShadeMode) -> Unit,
    onOpenNotification: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onOpenPermissions: () -> Unit,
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
    onOpenNullSettings: () -> Unit,
    onOpenWeLife: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onDismissShade: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = if (mode == ShadeMode.NOTIFICATIONS) 0 else 1,
        pageCount = { 2 },
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        val next = if (pagerState.currentPage == 0) ShadeMode.NOTIFICATIONS else ShadeMode.CONTROL_CENTER
        if (next != mode) onSwitchMode(next)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xE80A0A0A), Color(0xF0080808), Color(0xEA0A0A0A))
                )
            )
            .pointerInput(Unit) {
                detectTapGestures { onDismissShade() }
            }
            .pointerInput(Unit) {
                var dragY = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onVerticalDrag = { _, d -> dragY += d },
                    onDragEnd = { if (dragY < -85f) onDismissShade() },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, NullColors.BorderGlass, CircleShape)
                    .padding(3.dp),
            ) {
                listOf(
                    0 to "Notifications",
                    1 to "Controls",
                ).forEach { (idx, label) ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (active) NullColors.PureWhite else Color.Transparent)
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (active) NullColors.PureBlack else NullColors.InkSecondary,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                pageSpacing = 18.dp,
            ) { page ->
                if (page == 0) {
                    NotificationShadeContent(
                        notifications = notifications,
                        smallIcons = notificationSmallIcons,
                        hasAccess = hasNotificationAccess,
                        getCachedPackageIcon = getCachedPackageIcon,
                        loadPackageIcon = loadPackageIcon,
                        onOpenNotification = {
                            onDismissShade()
                            onOpenNotification(it)
                        },
                        onDismissOne = onDismissNotification,
                        onClearAll = onClearAllNotifications,
                        onOpenPermissions = onOpenPermissions,
                        onDismissShade = onDismissShade,
                    )
                } else {
                    UpgradedControlCenterContent(
                        state = controlState,
                        mediaState = mediaState,
                        albumArt = albumArt,
                        weLifePackage = weLifePackage,
                        getCachedPackageIcon = getCachedPackageIcon,
                        loadPackageIcon = loadPackageIcon,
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
                        onOpenNullSettings = {
                            onDismissShade()
                            onOpenNullSettings()
                        },
                        onOpenWeLife = {
                            onDismissShade()
                            onOpenWeLife()
                        },
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipPrev = onSkipPrev,
                        onSkipNext = onSkipNext,
                        onDismissShade = onDismissShade,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationShadeContent(
    notifications: List<InlineNotification>,
    smallIcons: Map<String, ImageBitmap>,
    hasAccess: Boolean,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onOpenNotification: (String) -> Unit,
    onDismissOne: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenPermissions: () -> Unit,
    onDismissShade: () -> Unit,
) {
    val activeList = remember(notifications) { notifications.filter { !it.isSilent } }
    val silentList = remember(notifications) { notifications.filter { it.isSilent } }
    val hasClearable = remember(notifications) { notifications.any { it.isClearable } }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!hasAccess) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = "Notifications", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
                Text(
                    text = "Allow Notification Access to mirror system alerts here.",
                    color = NullColors.InkSecondary,
                    fontSize = 13.sp,
                )
                NullSecondaryPillButton(text = "Enable Access", onClick = onOpenPermissions)
            }
        } else if (notifications.isEmpty()) {
            // Custom crisp white monochrome Cat + ...ZZZ illustration
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissShade,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_quiet_zzz),
                    contentDescription = "All quiet",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.width(126.dp),
                )
                Text(text = "All quiet.", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (hasClearable) 64.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(activeList, key = { it.key }) { item ->
                    NotificationCardItem(
                        item = item,
                        smallIcon = smallIcons[item.key],
                        getCachedPackageIcon = getCachedPackageIcon,
                        loadPackageIcon = loadPackageIcon,
                        onOpen = { onOpenNotification(item.key) },
                        onDismiss = { onDismissOne(item.key) },
                    )
                }

                if (silentList.isNotEmpty()) {
                    item(key = "silent_header") {
                        Text(
                            text = "SILENT · ${silentList.size}",
                            color = NullColors.InkTertiary,
                            fontFamily = NullFonts.Mono,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        )
                    }
                    items(silentList, key = { it.key }) { item ->
                        NotificationCardItem(
                            item = item,
                            smallIcon = smallIcons[item.key],
                            getCachedPackageIcon = getCachedPackageIcon,
                            loadPackageIcon = loadPackageIcon,
                            onOpen = { onOpenNotification(item.key) },
                            onDismiss = { onDismissOne(item.key) },
                            compact = true,
                        )
                    }
                }
            }

            if (hasClearable) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, NullColors.BorderGlassStrong, CircleShape)
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(16.dp))
                    Text(text = "Clear all", color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun NotificationCardItem(
    item: InlineNotification,
    smallIcon: ImageBitmap?,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    compact: Boolean = false,
) {
    var pkgIcon by remember(item.packageName) { mutableStateOf(getCachedPackageIcon(item.packageName)) }
    if (pkgIcon == null && smallIcon == null) {
        LaunchedEffect(item.packageName) { pkgIcon = loadPackageIcon(item.packageName) }
    }
    var swipeOffsetX by remember(item.key) { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = swipeOffsetX
                alpha = (1f - (abs(swipeOffsetX) / 420f)).coerceIn(0.25f, 1f)
            }
            .clip(RoundedCornerShape(if (compact) 15.dp else 18.dp))
            .background(if (compact) NullColors.Obsidian800 else NullColors.Obsidian850)
            .border(1.dp, if (compact) NullColors.BorderSubtle else NullColors.BorderGlass, RoundedCornerShape(if (compact) 15.dp else 18.dp))
            .then(
                if (item.isClearable) {
                    Modifier.pointerInput(item.key) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (abs(swipeOffsetX) > 150f) onDismiss() else swipeOffsetX = 0f
                            },
                            onDragCancel = { swipeOffsetX = 0f },
                            onHorizontalDrag = { _, drag -> swipeOffsetX += drag },
                        )
                    }
                } else Modifier
            )
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = if (compact) 11.dp else 13.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (smallIcon != null) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = smallIcon,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(NullColors.PureWhite),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                } else {
                    MonochromeCircleAppIcon(bitmap = pkgIcon, fallbackLetter = item.appName, size = 22.dp)
                }
                Text(
                    text = item.appName,
                    color = NullColors.InkSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.isClearable) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = NullColors.InkTertiary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onDismiss),
                )
            }
        }
        if (item.title.isNotBlank() && item.title != item.appName) {
            Text(
                text = item.title,
                color = NullColors.PureWhite,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.text.isNotBlank()) {
            Text(
                text = item.text,
                color = NullColors.InkSecondary,
                fontSize = 12.5.sp,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UpgradedControlCenterContent(
    state: ControlCenterState,
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    weLifePackage: String,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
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
    onOpenNullSettings: () -> Unit,
    onOpenWeLife: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onDismissShade: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Row 1: Two STANDALONE vertical liquid sliders + 2x2 Connectivity circles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StandaloneVerticalLiquidSlider(
                fraction = state.brightnessFraction,
                icon = Icons.Rounded.WbSunny,
                onValueChange = onSetBrightness,
                modifier = Modifier.weight(1f),
            )
            StandaloneVerticalLiquidSlider(
                fraction = state.volumeFraction,
                icon = Icons.Rounded.MusicNote,
                onValueChange = onSetVolume,
                modifier = Modifier.weight(1f),
            )

            Column(
                modifier = Modifier.weight(2.05f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MatteCircleToggle(
                        icon = Icons.Rounded.Wifi,
                        active = state.wifiEnabled,
                        onClick = onOpenWifi,
                        modifier = Modifier.weight(1f),
                    )
                    MatteCircleToggle(
                        icon = Icons.Rounded.Bluetooth,
                        active = state.bluetoothEnabled,
                        onClick = onOpenBluetooth,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MatteCircleToggle(
                        icon = Icons.Rounded.BatterySaver,
                        active = state.batterySaverEnabled,
                        onClick = onOpenBattery,
                        modifier = Modifier.weight(1f),
                    )
                    MatteCircleToggle(
                        icon = Icons.Rounded.FlashlightOn,
                        active = state.flashlightEnabled,
                        onClick = onToggleFlashlight,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Row 2: Focus + Moon (DND) & Volume (Sound) + 2x2 Utility Folder
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(CircleShape)
                        .background(if (state.focusModeEnabled) NullColors.PureWhite else NullColors.ControlMatte)
                        .border(1.dp, NullColors.BorderGlass, CircleShape)
                        .clickable(onClick = onToggleFocus)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = if (state.focusModeEnabled) NullColors.PureBlack else NullColors.PureWhite,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = "Focus",
                        color = if (state.focusModeEnabled) NullColors.PureBlack else NullColors.PureWhite,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MatteCircleToggle(
                        icon = Icons.Rounded.NightsStay,
                        active = state.dndEnabled,
                        onClick = onToggleDnd,
                        modifier = Modifier.weight(1f),
                    )
                    MatteCircleToggle(
                        icon = if (state.soundOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        active = state.soundOn,
                        onClick = onToggleSound,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(158.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(NullColors.ControlMatte)
                    .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(28.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MiniFolderButton(Icons.Rounded.SwapVert, onOpenWifi)
                    MiniFolderButton(Icons.Rounded.Cast, onOpenCast)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MiniFolderButton(Icons.Rounded.Settings, onOpenNullSettings, highlighted = true)
                    MiniFolderButton(Icons.Rounded.LocationOn, onOpenLocation)
                }
            }
        }

        // Row 3: Media Player Card WITH Real Album Cover Image
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(NullColors.ControlMatte)
                .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(26.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (albumArt != null) {
                        Image(
                            bitmap = albumArt,
                            contentDescription = mediaState.title,
                            contentScale = ContentScale.Crop,
                            colorFilter = NullMonochromeColorFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = NullColors.InkSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = mediaState.title,
                        color = NullColors.PureWhite,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = mediaState.artist,
                        color = NullColors.InkSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(mediaState.progressFraction.coerceIn(0.04f, 1f))
                        .fillMaxHeight()
                        .background(NullColors.PureWhite)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(30.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = NullColors.PureWhite, modifier = Modifier.size(24.dp).clickable(onClick = onSkipPrev))
                Icon(
                    imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = NullColors.PureWhite,
                    modifier = Modifier.size(26.dp).clickable(onClick = onTogglePlayPause),
                )
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = NullColors.PureWhite, modifier = Modifier.size(24.dp).clickable(onClick = onSkipNext))
            }
        }

        // Row 4: Quick Shortcut to WeLife Smart Remote App (below Music Player)
        if (state.hasWeLifeApp) {
            var weLifeIcon by remember(weLifePackage) { mutableStateOf(getCachedPackageIcon(weLifePackage)) }
            if (weLifeIcon == null) {
                LaunchedEffect(weLifePackage) { weLifeIcon = loadPackageIcon(weLifePackage) }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(NullColors.ControlMatte)
                    .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenWeLife)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (weLifeIcon != null) {
                        MonochromeCircleAppIcon(bitmap = weLifeIcon, fallbackLetter = "W", size = 34.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.SettingsRemote, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(text = "WeLife", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(text = "Smart devices & remote", color = NullColors.InkTertiary, fontSize = 11.5.sp)
                    }
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NullColors.InkSecondary, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissShade,
                )
        )
    }
}

@Composable
private fun StandaloneVerticalLiquidSlider(
    fraction: Float,
    icon: ImageVector,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    val view = LocalView.current
    val clamped = fraction.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(176.dp)
            .clip(RoundedCornerShape(NullRadii.controlSlider))
            .background(NullColors.ControlTrack)
            .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(NullRadii.controlSlider))
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = (1f - (offset.y / heightPx)).coerceIn(0.04f, 1f)
                    onValueChange(next)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val next = (1f - (change.position.y / heightPx)).coerceIn(0.04f, 1f)
                    onValueChange(next)
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(clamped.coerceIn(0.04f, 1f))
                .background(NullColors.PureWhite)
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (clamped >= 0.24f) NullColors.PureBlack else NullColors.PureWhite,
            modifier = Modifier
                .padding(bottom = 16.dp)
                .size(22.dp),
        )
    }
}

@Composable
private fun MatteCircleToggle(
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(82.dp)
            .clip(CircleShape)
            .background(if (active) NullColors.PureWhite else NullColors.ControlMatte)
            .border(1.dp, NullColors.BorderGlass, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) NullColors.PureBlack else NullColors.PureWhite,
            modifier = Modifier.size(25.dp),
        )
    }
}

@Composable
private fun MiniFolderButton(
    icon: ImageVector,
    onClick: () -> Unit,
    highlighted: Boolean = false,
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (highlighted) 0.16f else 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(20.dp))
    }
}
