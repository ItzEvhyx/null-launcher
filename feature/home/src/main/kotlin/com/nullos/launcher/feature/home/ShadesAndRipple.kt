package com.nullos.launcher.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.component.NullSecondaryPillButton
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.domain.model.ControlCenterState
import com.nullos.launcher.core.domain.model.InlineNotification
import com.nullos.launcher.core.domain.model.MediaState
import kotlin.math.hypot

/**
 * UX-12 · 420ms Monochrome Concentric Unlock Ripple Entrance Overlay.
 * Fires whenever the user unlocks their untouched native Android lock screen (ACTION_USER_PRESENT).
 */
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
            animationSpec = tween(durationMillis = 520, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)),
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

/**
 * UX-13A/13B · Calm Notification Shade + UX-14A/14B · Upgraded Tall-Slider Control Center.
 */
@Composable
fun SystemShadeOverlay(
    mode: ShadeMode,
    notifications: List<InlineNotification>,
    hasNotificationAccess: Boolean,
    controlState: ControlCenterState,
    mediaState: MediaState,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onSwitchMode: (ShadeMode) -> Unit,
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
    onTogglePlayPause: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onDismissShade: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.Obsidian950.copy(alpha = 0.86f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Segmented Switcher: Notifications | Control Center
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, NullColors.BorderGlass, CircleShape)
                .padding(4.dp),
        ) {
            listOf(
                ShadeMode.NOTIFICATIONS to "Notifications",
                ShadeMode.CONTROL_CENTER to "Control Center",
            ).forEach { (tab, label) ->
                val active = mode == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (active) NullColors.PureWhite else Color.Transparent)
                        .clickable { onSwitchMode(tab) },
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

        if (mode == ShadeMode.NOTIFICATIONS) {
            NotificationShadeContent(
                notifications = notifications,
                hasAccess = hasNotificationAccess,
                loadPackageIcon = loadPackageIcon,
                onDismissOne = onDismissNotification,
                onClearAll = onClearAllNotifications,
                onOpenPermissions = onOpenPermissions,
                onReturnHome = onDismissShade,
                modifier = Modifier.weight(1f),
            )
        } else {
            UpgradedControlCenterContent(
                state = controlState,
                mediaState = mediaState,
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
                onTogglePlayPause = onTogglePlayPause,
                onSkipPrev = onSkipPrev,
                onSkipNext = onSkipNext,
                onDismiss = onDismissShade,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NotificationShadeContent(
    notifications: List<InlineNotification>,
    hasAccess: Boolean,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onDismissOne: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenPermissions: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val priority = remember(notifications) { notifications.filter { !it.isSilent } }
    val silent = remember(notifications) { notifications.filter { it.isSilent } }

    Box(modifier = modifier.fillMaxWidth()) {
        if (!hasAccess) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = "Calm Notifications", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
                Text(
                    text = "Grant Notification Access to view, group & clear alerts here.",
                    color = NullColors.InkSecondary,
                    fontSize = 13.sp,
                )
                NullSecondaryPillButton(text = "Enable Notification Access", onClick = onOpenPermissions)
            }
        } else if (notifications.isEmpty()) {
            // UX-13B · All Clear Stillness State
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, NullColors.BorderGlassStrong, CircleShape),
                )
                Text(text = "All quiet.", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                Text(text = "Zero unread notifications · Stay present", color = NullColors.InkSecondary, fontSize = 13.5.sp)
                NullSecondaryPillButton(text = "Return to Home", onClick = onReturnHome)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(priority, key = { it.key }) { item ->
                    var iconBmp by remember(item.packageName) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(item.packageName) { iconBmp = loadPackageIcon(item.packageName) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(NullColors.Obsidian850)
                            .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(20.dp))
                            .clickable { onDismissOne(item.key) }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MonochromeCircleAppIcon(bitmap = iconBmp, fallbackLetter = item.appName, size = 24.dp)
                            Text(text = item.appName, color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                        if (item.title.isNotBlank() && item.title != item.appName) {
                            Text(text = item.title, color = NullColors.InkPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }
                        if (item.text.isNotBlank()) {
                            Text(text = item.text, color = NullColors.InkSecondary, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (silent.isNotEmpty()) {
                    item {
                        Text(
                            text = "SILENT DIGEST · ${silent.size} BUNDLED",
                            color = NullColors.InkTertiary,
                            fontFamily = NullFonts.Mono,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(silent, key = { it.key }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(NullColors.Obsidian800)
                                .border(1.dp, NullColors.BorderSubtle, RoundedCornerShape(16.dp))
                                .clickable { onDismissOne(item.key) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${item.appName} · ${item.text.ifBlank { item.title }}",
                                color = NullColors.InkSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Thumb-reachable bottom Clear All button
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, NullColors.BorderGlassStrong, CircleShape)
                    .clickable(onClick = onClearAll)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(16.dp))
                Text(text = "Clear all", color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            }
        }
    }
}

/**
 * UX-14A/14B · Top-Anchored Compact Control Center:
 * - Full-height 156dp vertical rising liquid-white Brightness & Media Volume sliders inside 84x180dp matte capsules
 * - Moon (DND) & Volume (Sound) 84dp circles directly below Focus Mode (replacing NULL & ZEN)
 */
@Composable
private fun UpgradedControlCenterContent(
    state: ControlCenterState,
    mediaState: MediaState,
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
    onTogglePlayPause: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Row 1: Two full-height vertical sliders (Brightness + Volume) + 2x2 Connectivity circles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TallVerticalLiquidSlider(
                fraction = state.brightnessFraction,
                icon = Icons.Rounded.WbSunny,
                onValueChange = onSetBrightness,
                modifier = Modifier.weight(1f),
            )
            TallVerticalLiquidSlider(
                fraction = state.volumeFraction,
                icon = Icons.Rounded.MusicNote,
                onValueChange = onSetVolume,
                modifier = Modifier.weight(1f),
            )

            // 2x2 Connectivity circles
            Column(
                modifier = Modifier.weight(2.1f),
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

        // Row 2: Left (Focus Mode pill + Moon DND & Volume Sound circles) + Right (2x2 Utility Folder)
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
                        .height(68.dp)
                        .clip(CircleShape)
                        .background(if (state.focusModeEnabled) NullColors.PureWhite else NullColors.ControlMatte)
                        .border(1.dp, NullColors.BorderSubtle, CircleShape)
                        .clickable(onClick = onToggleFocus)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = if (state.focusModeEnabled) NullColors.PureBlack else NullColors.PureWhite,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Focus Mode",
                        color = if (state.focusModeEnabled) NullColors.PureBlack else NullColors.PureWhite,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                    )
                }

                // Moon (DND) & Volume (Sound) replacing NULL & ZEN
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

            // 2x2 Utility Folder (Data, Cast, Null Settings, Location)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(164.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(NullColors.ControlMatte)
                    .border(1.dp, NullColors.BorderSubtle, RoundedCornerShape(32.dp))
                    .padding(16.dp),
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

        // Row 3: Compact Media Player Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(NullColors.ControlMatte)
                .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(28.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = mediaState.title, color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = mediaState.artist, color = NullColors.InkSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(mediaState.progressFraction.coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .background(NullColors.PureWhite)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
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

        Spacer(modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDismiss)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "Tap to close", color = NullColors.InkTertiary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TallVerticalLiquidSlider(
    fraction: Float,
    icon: ImageVector,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    Box(
        modifier = modifier
            .height(180.dp)
            .clip(RoundedCornerShape(42.dp))
            .background(NullColors.ControlMatte)
            .border(1.dp, NullColors.BorderSubtle, RoundedCornerShape(42.dp))
            .padding(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(30.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val next = (1f - (change.position.y / heightPx)).coerceIn(0.05f, 1f)
                        onValueChange(next)
                    }
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0.12f, 1f))
                    .background(NullColors.PureWhite)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NullColors.PureBlack,
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .size(22.dp),
            )
        }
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
            .height(84.dp)
            .clip(CircleShape)
            .background(if (active) NullColors.PureWhite else NullColors.ControlMatte)
            .border(1.dp, NullColors.BorderSubtle, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) NullColors.PureBlack else NullColors.PureWhite,
            modifier = Modifier.size(26.dp),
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
            .size(56.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (highlighted) 0.18f else 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(21.dp))
    }
}
