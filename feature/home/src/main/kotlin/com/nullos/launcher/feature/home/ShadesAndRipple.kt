package com.nullos.launcher.feature.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.R
import com.nullos.launcher.core.designsystem.brand.OfficialNullSigil
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.component.NullMonochromeColorFilter
import com.nullos.launcher.core.designsystem.component.NullSecondaryPillButton
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.designsystem.theme.NullRadii
import com.nullos.launcher.core.domain.model.ControlCenterState
import com.nullos.launcher.core.domain.model.ControlInlineNotice
import com.nullos.launcher.core.domain.model.InlineNotification
import com.nullos.launcher.core.domain.model.MediaState
import com.nullos.launcher.core.domain.model.SimCardInfo
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

// Sleek darker neutral glass cards + crisp top-sheen hairline border
private val GlassCardBg = Color(0xA8101010)
private val GlassCardCompactBg = Color(0x8F111111)
private val GlassBorderBrush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.19f), Color.White.copy(alpha = 0.05f))
)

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

@Immutable
data class ControlCenterActions(
    val onSetBrightness: (Float) -> Unit,
    val onToggleAutoBrightness: () -> Unit,
    val onSetVolume: (Float) -> Unit,
    val onToggleFlashlight: () -> Unit,
    val onToggleDnd: () -> Unit,
    val onToggleSound: () -> Unit,
    val onHoldSound: () -> Unit,
    val onToggleFocus: () -> Unit,
    val onHoldFocus: () -> Unit,
    val onToggleAutoRotate: () -> Unit,
    val onHoldAutoRotate: () -> Unit,
    val onToggleWifi: () -> Unit,
    val onHoldWifi: () -> Unit,
    val onToggleBluetooth: () -> Unit,
    val onHoldBluetooth: () -> Unit,
    val onToggleMobileData: () -> Boolean,
    val onHoldMobileData: () -> Unit,
    val onGrantUsageAccess: () -> Unit,
    val onRequestPhoneStatePermission: () -> Unit,
    val onToggleBatterySaver: () -> Unit,
    val onHoldBatterySaver: () -> Unit,
    val onToggleAirplaneMode: () -> Unit,
    val onHoldAirplaneMode: () -> Unit,
    val onToggleHotspot: () -> Unit,
    val onHoldHotspot: () -> Unit,
    val onToggleScreenRecorder: () -> Unit,
    val onHoldScreenRecorder: () -> Unit,
    val onOpenQrScanner: () -> Unit,
    val onHoldQrScanner: () -> Unit,
    val onOpenCast: () -> Unit,
    val onToggleLocation: () -> Unit,
    val onHoldLocation: () -> Unit,
    val onOpenNullSettings: () -> Unit,
    val onOpenSystemSettings: () -> Unit,
    val onOpenWeLife: () -> Unit,
    val onHoldWeLife: () -> Unit,
    val onTapMusicPlayer: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onSkipPrev: () -> Unit,
    val onSkipNext: () -> Unit,
)

@Composable
fun SystemShadeOverlay(
    mode: ShadeMode,
    notifications: List<InlineNotification>,
    notificationSmallIcons: Map<String, ImageBitmap>,
    notificationLargeIcons: Map<String, ImageBitmap>,
    notificationPictures: Map<String, ImageBitmap>,
    hasNotificationAccess: Boolean,
    controlState: ControlCenterState,
    controlNotice: ControlInlineNotice?,
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    weLifePackage: String,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onSwitchMode: (ShadeMode) -> Unit,
    onOpenNotification: (String) -> Unit,
    onTriggerNotificationAction: (key: String, actionIndex: Int, replyText: String?) -> Unit,
    onDismissNotification: (String) -> Unit,
    onForceCloseNotification: (key: String, packageName: String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onOpenPermissions: () -> Unit,
    onDismissNotice: () -> Unit,
    onNoticeAction: (ControlInlineNotice) -> Unit,
    controlActions: ControlCenterActions,
    onDismissShade: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = if (mode == ShadeMode.NOTIFICATIONS) 0 else 1,
        pageCount = { 2 },
    )
    val coroutineScope = rememberCoroutineScope()
    var showMobileDataPopup by remember { mutableStateOf(false) }
    var isForceCloseDragging by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        val next = if (pagerState.currentPage == 0) ShadeMode.NOTIFICATIONS else ShadeMode.CONTROL_CENTER
        if (next != mode) onSwitchMode(next)
    }

    val shadeNestedScroll = remember {
        var overscrollUp = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (available.y < 0f) {
                        overscrollUp += available.y
                        if (overscrollUp < -95f) {
                            overscrollUp = 0f
                            onDismissShade()
                        }
                    } else if (available.y > 0f) {
                        overscrollUp = 0f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                overscrollUp = 0f
                return Velocity.Zero
            }
        }
    }

    // Sleek darker translucent dark-glass backdrop (zero milky gray haze)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xBA050505), Color(0xC6040404), Color(0xBE050505))
                )
            )
            .nestedScroll(shadeNestedScroll)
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
            // Isolated segmented header: reads pagerState.currentPageOffsetFraction ONLY here so swiping NEVER recomposes pages!
            ShadeSegmentedHeader(
                pagerState = pagerState,
                onSelectPage = { idx ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(
                            page = idx,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                        )
                    }
                },
            )

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isForceCloseDragging,
                modifier = Modifier.weight(1f),
                pageSpacing = 22.dp,
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = abs(pagerState.currentPage - page + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
                            alpha = 1f - (pageOffset * 0.45f)
                            scaleX = 1f - (pageOffset * 0.03f)
                            scaleY = 1f - (pageOffset * 0.03f)
                        },
                ) {
                    if (page == 0) {
                        NotificationShadeContent(
                            notifications = notifications,
                            smallIcons = notificationSmallIcons,
                            largeIcons = notificationLargeIcons,
                            pictures = notificationPictures,
                            hasAccess = hasNotificationAccess,
                            getCachedPackageIcon = getCachedPackageIcon,
                            loadPackageIcon = loadPackageIcon,
                            onOpenNotification = {
                                onDismissShade()
                                onOpenNotification(it)
                            },
                            onTriggerAction = onTriggerNotificationAction,
                            onDismissOne = onDismissNotification,
                            onForceCloseOne = onForceCloseNotification,
                            onForceCloseDraggingChanged = { isForceCloseDragging = it },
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
                            actions = controlActions,
                            onShowMobileDataPopup = { showMobileDataPopup = true },
                            onDismissShade = onDismissShade,
                        )
                    }
                }
            }
        }

        // Auto-dismiss inline Control Center hint after 4.2s
        LaunchedEffect(controlNotice?.nonce) {
            if (controlNotice != null) {
                delay(4_200L)
                onDismissNotice()
            }
        }

        // Sleek in-shade monochrome notice pill (when Android 15 requires Shizuku / DND grant for 1-tap toggle)
        AnimatedVisibility(
            visible = controlNotice != null && mode == ShadeMode.CONTROL_CENTER && !showMobileDataPopup,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.95f, animationSpec = spring(stiffness = 700f)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.95f, animationSpec = spring(stiffness = 700f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            controlNotice?.let { notice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xEB151517))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                        .clickable { onDismissNotice() }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = notice.message,
                        color = NullColors.PureWhite,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                    )
                    if (notice.actionLabel != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NullColors.PureWhite)
                                .clickable {
                                    onDismissNotice()
                                    onNoticeAction(notice)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = notice.actionLabel!!,
                                color = NullColors.PureBlack,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Mobile Data & Dual-SIM Floating Popup Modal
        AnimatedVisibility(
            visible = showMobileDataPopup,
            enter = fadeIn(spring(stiffness = 650f)) + scaleIn(
                initialScale = 0.93f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 560f),
            ),
            exit = fadeOut(spring(stiffness = 700f)) + scaleOut(
                targetScale = 0.94f,
                animationSpec = spring(stiffness = 700f),
            ),
        ) {
            MobileDataPopupModal(
                state = controlState,
                onToggleMobileData = {
                    val toggledDirectly = controlActions.onToggleMobileData()
                    if (!toggledDirectly) showMobileDataPopup = false
                },
                onSelectSim = {
                    if (!controlState.hasPhoneStatePermission) {
                        controlActions.onRequestPhoneStatePermission()
                    } else {
                        val toggledDirectly = controlActions.onToggleMobileData()
                        if (!toggledDirectly) showMobileDataPopup = false
                    }
                },
                onMoreSettings = {
                    showMobileDataPopup = false
                    onDismissShade()
                    controlActions.onHoldMobileData()
                },
                onGrantUsageAccess = {
                    showMobileDataPopup = false
                    onDismissShade()
                    controlActions.onGrantUsageAccess()
                },
                onDismiss = { showMobileDataPopup = false },
            )
        }
    }
}

@Composable
private fun ShadeSegmentedHeader(
    pagerState: PagerState,
    onSelectPage: (Int) -> Unit,
) {
    val slideFraction = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
    var trackWidthPx by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(Color(0xA6101010))
            .border(1.dp, GlassBorderBrush, CircleShape)
            .padding(3.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = slideFraction * (trackWidthPx * 0.5f)
                }
                .clip(CircleShape)
                .background(NullColors.PureWhite)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            listOf(0 to "Notifications", 1 to "Controls").forEach { (idx, label) ->
                val activeAmount = (1f - abs(slideFraction - idx)).coerceIn(0f, 1f)
                val textColor = Color(
                    red = 0.66f * (1f - activeAmount),
                    green = 0.66f * (1f - activeAmount),
                    blue = 0.66f * (1f - activeAmount),
                    alpha = 1f,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectPage(idx) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontWeight = if (activeAmount > 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.5.sp,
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
    largeIcons: Map<String, ImageBitmap>,
    pictures: Map<String, ImageBitmap>,
    hasAccess: Boolean,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onOpenNotification: (String) -> Unit,
    onTriggerAction: (key: String, actionIndex: Int, replyText: String?) -> Unit,
    onDismissOne: (String) -> Unit,
    onForceCloseOne: (key: String, packageName: String) -> Unit,
    onForceCloseDraggingChanged: (Boolean) -> Unit,
    onClearAll: () -> Unit,
    onOpenPermissions: () -> Unit,
    onDismissShade: () -> Unit,
) {
    val activeList = remember(notifications) { notifications.filter { !it.isSilent } }
    val silentList = remember(notifications) { notifications.filter { it.isSilent } }
    val hasClearable = remember(notifications) { notifications.any { it.isClearable } }
    var silentExpanded by remember { mutableStateOf(true) }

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
                        largeIcon = largeIcons[item.key],
                        pictureBitmap = pictures[item.key],
                        getCachedPackageIcon = getCachedPackageIcon,
                        loadPackageIcon = loadPackageIcon,
                        onOpen = { onOpenNotification(item.key) },
                        onTriggerAction = { actionIdx, reply -> onTriggerAction(item.key, actionIdx, reply) },
                        onDismiss = { onDismissOne(item.key) },
                        onForceClose = { onForceCloseOne(item.key, item.packageName) },
                        onForceCloseDraggingChanged = onForceCloseDraggingChanged,
                        isSilentCard = false,
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(180),
                            fadeOutSpec = tween(140),
                            placementSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                        ),
                    )
                }

                if (silentList.isNotEmpty()) {
                    item(key = "silent_header") {
                        val silentChevronDeg by animateFloatAsState(
                            targetValue = if (silentExpanded) 180f else 0f,
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f),
                            label = "silentChevronDeg",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    placementSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { silentExpanded = !silentExpanded }
                                .padding(top = 8.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Silent",
                                    color = NullColors.PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = silentList.size.toString(),
                                        color = NullColors.PureWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (silentExpanded) "Collapse silent" else "Expand silent",
                                tint = NullColors.PureWhite,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = silentChevronDeg },
                            )
                        }
                    }

                    if (silentExpanded) {
                        items(silentList, key = { it.key }) { item ->
                            NotificationCardItem(
                                item = item,
                                smallIcon = smallIcons[item.key],
                                largeIcon = largeIcons[item.key],
                                pictureBitmap = pictures[item.key],
                                getCachedPackageIcon = getCachedPackageIcon,
                                loadPackageIcon = loadPackageIcon,
                                onOpen = { onOpenNotification(item.key) },
                                onTriggerAction = { actionIdx, reply -> onTriggerAction(item.key, actionIdx, reply) },
                                onDismiss = { onDismissOne(item.key) },
                                onForceClose = { onForceCloseOne(item.key, item.packageName) },
                                onForceCloseDraggingChanged = onForceCloseDraggingChanged,
                                isSilentCard = true,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(180),
                                    fadeOutSpec = tween(140),
                                    placementSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                                ),
                            )
                        }
                    }
                }
            }

            if (hasClearable) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clip(CircleShape)
                        .background(Color(0xC8141414))
                        .border(1.dp, GlassBorderBrush, CircleShape)
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(16.dp))
                    Text(text = "Clear all", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationCardItem(
    item: InlineNotification,
    smallIcon: ImageBitmap?,
    largeIcon: ImageBitmap?,
    pictureBitmap: ImageBitmap?,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onOpen: () -> Unit,
    onTriggerAction: (actionIndex: Int, replyText: String?) -> Unit,
    onDismiss: () -> Unit,
    onForceClose: () -> Unit,
    onForceCloseDraggingChanged: (Boolean) -> Unit,
    isSilentCard: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var pkgIcon by remember(item.packageName) { mutableStateOf(getCachedPackageIcon(item.packageName)) }
    if (pkgIcon == null) {
        LaunchedEffect(item.packageName) { pkgIcon = loadPackageIcon(item.packageName) }
    }

    val swipeOffsetX = remember(item.key) { Animatable(0f) }
    var isForceCloseArmed by remember(item.key) { mutableStateOf(false) }
    var forceCloseThresholdHit by remember(item.key) { mutableStateOf(false) }
    val forceCloseThresholdPx = with(density) { 100.dp.toPx() }
    val armedScaleState = animateFloatAsState(
        targetValue = if (isForceCloseArmed) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "notifForceScale",
    )

    var expanded by remember(item.key) { mutableStateOf(false) }
    var activeReplyActionIdx by remember(item.key) { mutableStateOf<Int?>(null) }
    var replyDraft by remember(item.key) { mutableStateOf("") }

    val contextLines = remember(item.expandedLines, item.text) {
        item.expandedLines.ifEmpty { listOfNotNull(item.text.takeIf { it.isNotBlank() }) }
    }
    val hasExpandableDetail = contextLines.size > 1 ||
        item.text.length > 48 ||
        item.actions.isNotEmpty() ||
        pictureBitmap != null

    val relativeTime = remember(item.timestampMillis) {
        formatRelativeNotifTime(item.timestampMillis)
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 460f),
        label = "notifChevronRot",
    )

    val cardShape = RoundedCornerShape(20.dp)
    val primaryHeading = item.title.takeIf { it.isNotBlank() } ?: item.appName
    val showAppSubLabel = !primaryHeading.equals(item.appName, ignoreCase = true)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = swipeOffsetX.value
                val s = armedScaleState.value
                scaleX = s
                scaleY = s
                alpha = (1f - (abs(swipeOffsetX.value) / 460f)).coerceIn(0.22f, 1f)
            }
            .clip(cardShape)
            .background(
                when {
                    isForceCloseArmed && forceCloseThresholdHit -> Color(0xDC222226)
                    isForceCloseArmed -> Color(0xD418181B)
                    isSilentCard -> Color(0xB4121214)
                    else -> GlassCardBg
                }
            )
            .border(
                width = if (isForceCloseArmed) 1.4.dp else 1.dp,
                brush = when {
                    isForceCloseArmed && forceCloseThresholdHit -> Brush.verticalGradient(
                        listOf(NullColors.PureWhite, Color.White.copy(alpha = 0.55f))
                    )
                    isForceCloseArmed -> Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.25f))
                    )
                    isSilentCard -> Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.08f))
                    )
                    else -> GlassBorderBrush
                },
                shape = cardShape,
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 430f,
                ),
            )
            // Hold & swipe horizontally on ANY notification (including ongoing/non-clearable) to force-close notif + app!
            // Holding and releasing without dragging preserves hold-to-expand seamlessly.
            .pointerInput(item.key) {
                var totalAbsDragX = 0f
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        isForceCloseArmed = true
                        forceCloseThresholdHit = false
                        totalAbsDragX = 0f
                        onForceCloseDraggingChanged(true)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalAbsDragX += abs(dragAmount.x)
                        val nextX = swipeOffsetX.value + dragAmount.x
                        scope.launch { swipeOffsetX.snapTo(nextX) }
                        val hit = abs(nextX) >= forceCloseThresholdPx
                        if (hit && !forceCloseThresholdHit) {
                            forceCloseThresholdHit = true
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        } else if (!hit && forceCloseThresholdHit) {
                            forceCloseThresholdHit = false
                        }
                    },
                    onDragEnd = {
                        val finalX = swipeOffsetX.value
                        val triggeredForceClose = abs(finalX) >= forceCloseThresholdPx
                        val wasTapHoldExpand = totalAbsDragX < 28f
                        isForceCloseArmed = false
                        forceCloseThresholdHit = false
                        onForceCloseDraggingChanged(false)
                        if (triggeredForceClose) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            scope.launch {
                                val exitTarget = if (finalX >= 0f) 1150f else -1150f
                                swipeOffsetX.animateTo(exitTarget, tween(130))
                                onForceClose()
                            }
                        } else {
                            if (wasTapHoldExpand) {
                                expanded = !expanded
                                if (!expanded) activeReplyActionIdx = null
                            }
                            scope.launch {
                                swipeOffsetX.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.78f, stiffness = 520f),
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        isForceCloseArmed = false
                        forceCloseThresholdHit = false
                        onForceCloseDraggingChanged(false)
                        scope.launch {
                            swipeOffsetX.animateTo(
                                0f,
                                spring(dampingRatio = 0.78f, stiffness = 520f),
                            )
                        }
                    },
                )
            }
            // Quick horizontal swipe (without holding) dismisses clearable notifications normally
            .then(
                if (item.isClearable) {
                    Modifier.pointerInput(item.key, "quickSwipe") {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (!isForceCloseArmed) {
                                    if (abs(swipeOffsetX.value) > 150f) {
                                        onDismiss()
                                    } else {
                                        scope.launch {
                                            swipeOffsetX.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.78f, stiffness = 520f),
                                            )
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                if (!isForceCloseArmed) {
                                    scope.launch {
                                        swipeOffsetX.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.78f, stiffness = 520f),
                                        )
                                    }
                                }
                            },
                            onHorizontalDrag = { _, drag ->
                                if (!isForceCloseArmed) {
                                    scope.launch { swipeOffsetX.snapTo(swipeOffsetX.value + drag) }
                                }
                            },
                        )
                    }
                } else Modifier
            )
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Live monochrome hold-swipe force-close cue banner
        if (isForceCloseArmed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (forceCloseThresholdHit) NullColors.PureWhite else Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (forceCloseThresholdHit) NullColors.PureBlack else NullColors.PureWhite,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (forceCloseThresholdHit) {
                        "Release to force close ${item.appName}"
                    } else {
                        "Slide to force close ${item.appName}"
                    },
                    color = if (forceCloseThresholdHit) NullColors.PureBlack else NullColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // Main Horizontal Row: Sender Avatar / App Badge on Left · Context & Smooth Expanding Body on Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            NotificationAvatarBadge(
                largeIcon = largeIcon,
                smallIcon = smallIcon,
                pkgIcon = pkgIcon,
                appName = item.appName,
                isSilentCard = isSilentCard,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                // Header Row: Full-width Bold Sender/Title + compact Time + spacious Expand Chevron (swipe to dismiss!)
                if (largeIcon == null && showAppSubLabel) {
                    Text(
                        text = "${item.appName} · $relativeTime",
                        color = if (isSilentCard) NullColors.PureWhite.copy(alpha = 0.78f) else NullColors.InkSecondary,
                        fontWeight = if (isSilentCard) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = primaryHeading,
                            color = NullColors.PureWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (largeIcon != null || !showAppSubLabel) {
                            Text(
                                text = relativeTime,
                                color = if (isSilentCard) NullColors.PureWhite.copy(alpha = 0.74f) else NullColors.InkSecondary,
                                fontWeight = if (isSilentCard) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    if (hasExpandableDetail) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    expanded = !expanded
                                    if (!expanded) activeReplyActionIdx = null
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = if (isSilentCard) NullColors.PureWhite else NullColors.InkSecondary,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer { rotationZ = chevronRotation },
                            )
                        }
                    }
                }

                // Body Area — single continuous layout inside animateContentSize (zero frame-0 collapse stagger!)
                if (!expanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.text.isNotBlank()) {
                            Text(
                                text = item.text,
                                color = if (isSilentCard) NullColors.PureWhite.copy(alpha = 0.92f) else NullColors.InkPrimary.copy(alpha = 0.86f),
                                fontWeight = if (isSilentCard) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pictureBitmap != null) {
                            Image(
                                bitmap = pictureBitmap,
                                contentDescription = "Attachment preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        contextLines.forEach { line ->
                            Text(
                                text = line,
                                color = if (isSilentCard) NullColors.PureWhite else NullColors.InkPrimary.copy(alpha = 0.92f),
                                fontWeight = if (isSilentCard) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                            )
                        }

                        if (pictureBitmap != null) {
                            Image(
                                bitmap = pictureBitmap,
                                contentDescription = "Notification image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(168.dp)
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                            )
                        }

                        // Real notification actions row (Like · Reply · Mute / Start · Reset)
                        if (item.actions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                item.actions.take(4).forEach { act ->
                                    val isReplySelected = activeReplyActionIdx == act.index
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isReplySelected) NullColors.PureWhite
                                                else Color.White.copy(alpha = 0.12f)
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                if (act.supportsDirectReply) {
                                                    activeReplyActionIdx = if (isReplySelected) null else act.index
                                                } else {
                                                    onTriggerAction(act.index, null)
                                                }
                                            }
                                            .padding(horizontal = 13.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = act.title,
                                            color = if (isReplySelected) NullColors.PureBlack else NullColors.PureWhite,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        // Inline Direct Reply field when a RemoteInput action (e.g. "Reply") is selected
                        val replyIdx = activeReplyActionIdx
                        if (replyIdx != null) {
                            val replyAction = item.actions.firstOrNull { it.index == replyIdx }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xB80A0A0C))
                                    .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    if (replyDraft.isEmpty()) {
                                        Text(
                                            text = replyAction?.replyHint ?: "Reply…",
                                            color = NullColors.InkTertiary,
                                            fontSize = 13.sp,
                                        )
                                    }
                                    BasicTextField(
                                        value = replyDraft,
                                        onValueChange = { replyDraft = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = NullColors.PureWhite, fontSize = 13.sp),
                                        cursorBrush = SolidColor(NullColors.PureWhite),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                if (replyDraft.isNotBlank()) {
                                                    onTriggerAction(replyIdx, replyDraft)
                                                    replyDraft = ""
                                                    activeReplyActionIdx = null
                                                }
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (replyDraft.isNotBlank()) NullColors.PureWhite else Color.White.copy(alpha = 0.14f))
                                        .clickable(enabled = replyDraft.isNotBlank()) {
                                            onTriggerAction(replyIdx, replyDraft)
                                            replyDraft = ""
                                            activeReplyActionIdx = null
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send reply",
                                        tint = if (replyDraft.isNotBlank()) NullColors.PureBlack else NullColors.InkTertiary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationAvatarBadge(
    largeIcon: ImageBitmap?,
    smallIcon: ImageBitmap?,
    pkgIcon: ImageBitmap?,
    appName: String,
    isSilentCard: Boolean,
) {
    if (largeIcon != null) {
        // Sender portrait / group avatar with crisp nested monochrome app icon badge in bottom-right
        Box(modifier = Modifier.size(44.dp)) {
            Image(
                bitmap = largeIcon,
                contentDescription = appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .align(Alignment.TopStart)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape),
            )
            if (smallIcon != null || pkgIcon != null) {
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF101012))
                        .border(1.5.dp, Color(0xFF101012), CircleShape)
                        .padding(1.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF222226)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (smallIcon != null) {
                        Image(
                            bitmap = smallIcon,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(NullColors.PureWhite),
                            modifier = Modifier.size(11.dp),
                        )
                    } else {
                        MonochromeCircleAppIcon(bitmap = pkgIcon, fallbackLetter = appName, size = 16.dp)
                    }
                }
            }
        }
    } else if (smallIcon != null) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isSilentCard) 0.18f else 0.13f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = smallIcon,
                contentDescription = appName,
                colorFilter = ColorFilter.tint(NullColors.PureWhite),
                modifier = Modifier.size(20.dp),
            )
        }
    } else {
        MonochromeCircleAppIcon(bitmap = pkgIcon, fallbackLetter = appName, size = 38.dp)
    }
}

private fun formatRelativeNotifTime(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "now"
    val diffSec = ((System.currentTimeMillis() - timestampMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "now"
        diffSec < 3600L -> "${diffSec / 60L} min"
        diffSec < 86400L -> "${diffSec / 3600L} hr"
        else -> "${diffSec / 86400L}d"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UpgradedControlCenterContent(
    state: ControlCenterState,
    mediaState: MediaState,
    albumArt: ImageBitmap?,
    weLifePackage: String,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    actions: ControlCenterActions,
    onShowMobileDataPopup: () -> Unit,
    onDismissShade: () -> Unit,
) {
    val view = LocalView.current
    val vinylRotationState = if (mediaState.isPlaying) {
        val infinite = rememberInfiniteTransition(label = "ccVinylSpin")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(8_500, easing = LinearEasing), RepeatMode.Restart),
            label = "ccVinylDeg",
        )
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Row 1: Two STANDALONE vertical liquid sliders (Brightness & Volume) + 2x2 Connectivity (Wi-Fi, Bluetooth, Mobile Data, Flashlight)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StandaloneVerticalLiquidSlider(
                fraction = state.brightnessFraction,
                icon = if (state.autoBrightnessEnabled) Icons.Rounded.BrightnessAuto else Icons.Rounded.WbSunny,
                onValueChange = actions.onSetBrightness,
                onLongPress = actions.onToggleAutoBrightness,
                height = 162.dp,
                modifier = Modifier.weight(1f),
            )
            StandaloneVerticalLiquidSlider(
                fraction = state.volumeFraction,
                icon = Icons.Rounded.MusicNote,
                onValueChange = actions.onSetVolume,
                onLongPress = {
                    onDismissShade()
                    actions.onHoldSound()
                },
                height = 162.dp,
                modifier = Modifier.weight(1f),
            )

            Column(
                modifier = Modifier.weight(2.05f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MatteCircleToggle(
                        icon = Icons.Rounded.Wifi,
                        active = state.wifiEnabled,
                        onClick = actions.onToggleWifi,
                        onLongClick = {
                            onDismissShade()
                            actions.onHoldWifi()
                        },
                        height = 76.dp,
                        modifier = Modifier.weight(1f),
                    )
                    MatteCircleToggle(
                        icon = Icons.Rounded.Bluetooth,
                        active = state.bluetoothEnabled,
                        onClick = actions.onToggleBluetooth,
                        onLongClick = {
                            onDismissShade()
                            actions.onHoldBluetooth()
                        },
                        height = 76.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MatteCirclePainterToggle(
                        painter = painterResource(id = R.drawable.ic_cc_mobile_data),
                        active = state.mobileDataEnabled,
                        onClick = onShowMobileDataPopup,
                        onLongClick = {
                            onDismissShade()
                            actions.onHoldMobileData()
                        },
                        height = 76.dp,
                        iconSize = 23.dp,
                        modifier = Modifier.weight(1f),
                    )
                    MatteCircleToggle(
                        icon = Icons.Rounded.FlashlightOn,
                        active = state.flashlightEnabled,
                        onClick = actions.onToggleFlashlight,
                        height = 76.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Row 2: Mobile Data Usage Preview Pill (LEFT) + Focus Pill (RIGHT) — Tap toggles, Hold opens Settings!
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedTactilePill(
                active = false,
                onClick = onShowMobileDataPopup,
                onLongClick = {
                    onDismissShade()
                    actions.onHoldMobileData()
                },
                height = 60.dp,
                horizontalPadding = 12.dp,
                modifier = Modifier.weight(1f),
            ) { iconScale, iconRot, _ ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.mobileDataEnabled) Color.White.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.10f)
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = "Mobile Data Usage",
                            tint = NullColors.PureWhite,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    rotationZ = iconRot
                                },
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = state.mobileDataUsageLabel,
                            color = NullColors.PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Used today",
                            color = NullColors.InkSecondary,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            AnimatedTactilePill(
                active = state.focusModeEnabled,
                onClick = actions.onToggleFocus,
                onLongClick = {
                    onDismissShade()
                    actions.onHoldFocus()
                },
                height = 60.dp,
                horizontalPadding = 16.dp,
                modifier = Modifier.weight(1f),
            ) { iconScale, iconRot, contentTint ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = "Focus",
                        tint = contentTint,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                                rotationZ = iconRot
                            },
                    )
                    Text(
                        text = "Focus",
                        color = contentTint,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        maxLines = 1,
                    )
                }
            }
        }

        // Row 3: Battery Saver · Sound/Mute · Auto-Rotate (custom tilted-phone icon!) · Airplane Mode
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MatteCirclePainterToggle(
                painter = painterResource(id = R.drawable.ic_cc_battery_saver),
                active = state.batterySaverEnabled,
                onClick = actions.onToggleBatterySaver,
                onLongClick = {
                    onDismissShade()
                    actions.onHoldBatterySaver()
                },
                height = 64.dp,
                iconSize = 24.dp,
                modifier = Modifier.weight(1f),
            )
            MatteCircleToggle(
                icon = if (state.soundOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                active = state.soundOn,
                onClick = actions.onToggleSound,
                onLongClick = {
                    onDismissShade()
                    actions.onHoldSound()
                },
                height = 64.dp,
                iconSize = 23.dp,
                modifier = Modifier.weight(1f),
            )
            MatteCirclePainterToggle(
                painter = painterResource(id = R.drawable.ic_cc_auto_rotate),
                active = state.autoRotateEnabled,
                onClick = actions.onToggleAutoRotate,
                onLongClick = {
                    onDismissShade()
                    actions.onHoldAutoRotate()
                },
                height = 64.dp,
                iconSize = 24.dp,
                modifier = Modifier.weight(1f),
            )
            MatteCircleToggle(
                icon = Icons.Rounded.AirplanemodeActive,
                active = state.airplaneModeEnabled,
                onClick = actions.onToggleAirplaneMode,
                onLongClick = {
                    onDismissShade()
                    actions.onHoldAirplaneMode()
                },
                height = 64.dp,
                iconSize = 23.dp,
                modifier = Modifier.weight(1f),
            )
        }

        // Row 4: Hotspot · Screen Record (built-in native recorder!) · QR Scanner · Location
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MatteCirclePainterToggle(
                painter = painterResource(id = R.drawable.ic_cc_hotspot),
                active = state.hotspotEnabled,
                onClick = actions.onToggleHotspot,
                onLongClick = {
                    onDismissShade()
                    actions.onHoldHotspot()
                },
                height = 64.dp,
                iconSize = 23.dp,
                modifier = Modifier.weight(1f),
            )
            MatteCircleToggle(
                icon = Icons.Rounded.Videocam,
                active = state.screenRecording,
                showPulseDot = state.screenRecording,
                onClick = {
                    if (!state.screenRecording) onDismissShade()
                    actions.onToggleScreenRecorder()
                },
                onLongClick = {
                    onDismissShade()
                    actions.onHoldScreenRecorder()
                },
                height = 64.dp,
                iconSize = 23.dp,
                modifier = Modifier.weight(1f),
            )
            MatteCircleToggle(
                icon = Icons.Rounded.QrCodeScanner,
                active = false,
                onClick = {
                    onDismissShade()
                    actions.onOpenQrScanner()
                },
                onLongClick = {
                    onDismissShade()
                    actions.onHoldQrScanner()
                },
                height = 64.dp,
                iconSize = 22.dp,
                modifier = Modifier.weight(1f),
            )
            MatteCirclePainterToggle(
                painter = painterResource(id = R.drawable.ic_cc_location),
                active = state.locationEnabled,
                onClick = actions.onToggleLocation,
                onLongClick = {
                    onDismissShade()
                    actions.onHoldLocation()
                },
                height = 64.dp,
                iconSize = 23.dp,
                modifier = Modifier.weight(1f),
            )
        }

        // Row 5 (Exact Equal Width!): Cast + Phone Settings (tap -> System Settings, hold -> Null Settings) | 2-Wide WeLife Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MatteCircleToggle(
                    icon = Icons.Rounded.Cast,
                    active = false,
                    onClick = {
                        onDismissShade()
                        actions.onOpenCast()
                    },
                    onLongClick = {
                        onDismissShade()
                        actions.onOpenCast()
                    },
                    height = 64.dp,
                    iconSize = 22.dp,
                    modifier = Modifier.weight(1f),
                )
                MatteCircleToggle(
                    icon = Icons.Rounded.Settings,
                    active = false,
                    onClick = {
                        onDismissShade()
                        actions.onOpenSystemSettings()
                    },
                    onLongClick = {
                        onDismissShade()
                        actions.onOpenNullSettings()
                    },
                    height = 64.dp,
                    iconSize = 22.dp,
                    modifier = Modifier.weight(1f),
                )
            }

            // 2-Button-Width Smart Shortcut Pill: WeLife when installed, or Null Settings on friends' phones!
            if (state.hasWeLifeApp) {
                var weLifeIcon by remember(weLifePackage) { mutableStateOf(getCachedPackageIcon(weLifePackage)) }
                if (weLifeIcon == null) {
                    LaunchedEffect(weLifePackage) { weLifeIcon = loadPackageIcon(weLifePackage) }
                }
                AnimatedTactilePill(
                    active = false,
                    onClick = {
                        onDismissShade()
                        actions.onOpenWeLife()
                    },
                    onLongClick = {
                        onDismissShade()
                        actions.onHoldWeLife()
                    },
                    height = 64.dp,
                    horizontalPadding = 14.dp,
                    modifier = Modifier.weight(1f),
                ) { iconScale, iconRot, _ ->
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
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    rotationZ = iconRot
                                }
                            ) {
                                if (weLifeIcon != null) {
                                    MonochromeCircleAppIcon(bitmap = weLifeIcon, fallbackLetter = "W", size = 32.dp)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.SettingsRemote, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                            Text(
                                text = "WeLife",
                                color = NullColors.PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = NullColors.InkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                AnimatedTactilePill(
                    active = false,
                    onClick = {
                        onDismissShade()
                        actions.onOpenNullSettings()
                    },
                    height = 64.dp,
                    horizontalPadding = 14.dp,
                    modifier = Modifier.weight(1f),
                ) { iconScale, iconRot, _ ->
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
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        rotationZ = iconRot
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                OfficialNullSigil(size = 18.dp)
                            }
                            Text(
                                text = "Null",
                                color = NullColors.PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = NullColors.InkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Row 6: Rotating Vinyl Music Player Card (Tap opens preferred/active Music App!)
        val isNothingPlaying = !mediaState.isPlaying && !mediaState.hasActiveSession && mediaState.title.isBlank()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(GlassCardBg)
                .border(1.dp, GlassBorderBrush, RoundedCornerShape(26.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        onDismissShade()
                        actions.onTapMusicPlayer()
                    },
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Rotating Grooved Vinyl with circular album cover label in the center (only when playing)
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .graphicsLayer { rotationZ = vinylRotationState?.value ?: 0f },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.vinyl_record_disc),
                    contentDescription = "Vinyl Record",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                if ((mediaState.isPlaying || mediaState.hasActiveSession) && albumArt != null) {
                    Image(
                        bitmap = albumArt,
                        contentDescription = mediaState.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = NullMonochromeColorFilter,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    )
                    // Crisp vinyl spindle dot
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0A0A))
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                    )
                }
            }

            // Song Details + Progress Bar + Controls on Right Side
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!mediaState.isPlaying && mediaState.title.isBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = NullColors.InkSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Nothing is playing right now",
                            color = NullColors.InkSecondary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = mediaState.title.ifBlank { "Nothing is playing right now" },
                            color = NullColors.PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (mediaState.artist.isNotBlank()) {
                            Text(
                                text = mediaState.artist,
                                color = NullColors.InkSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    if (mediaState.isPlaying || mediaState.progressFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(mediaState.progressFraction.coerceIn(0.04f, 1f))
                                .fillMaxHeight()
                                .background(NullColors.PureWhite)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = NullColors.PureWhite,
                        modifier = Modifier.size(23.dp).clickable(onClick = actions.onSkipPrev),
                    )
                    Icon(
                        imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = NullColors.PureWhite,
                        modifier = Modifier.size(26.dp).clickable {
                            if (isNothingPlaying) {
                                onDismissShade()
                                actions.onTapMusicPlayer()
                            } else {
                                actions.onTogglePlayPause()
                            }
                        },
                    )
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = NullColors.PureWhite,
                        modifier = Modifier.size(23.dp).clickable(onClick = actions.onSkipNext),
                    )
                }
            }
        }

        Spacer(
            modifier = Modifier
                .weight(1f, fill = false)
                .height(8.dp)
        )
    }
}

/**
 * Floating Mobile Data & Dual-SIM Picker Modal triggered when tapping Mobile Data or Data Usage preview.
 */
@Composable
private fun MobileDataPopupModal(
    state: ControlCenterState,
    onToggleMobileData: () -> Unit,
    onSelectSim: (SimCardInfo) -> Unit,
    onMoreSettings: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xF2141416))
                .border(1.dp, GlassBorderBrush, RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header: "Mobile Data" + Pill Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Mobile Data",
                    color = NullColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                )
                Switch(
                    checked = state.mobileDataEnabled,
                    onCheckedChange = { onToggleMobileData() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NullColors.PureBlack,
                        checkedTrackColor = NullColors.PureWhite,
                        uncheckedThumbColor = NullColors.PureWhite,
                        uncheckedTrackColor = Color(0xFF3A3A3E),
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }

            // Dual-SIM List
            val sims = state.simCards.ifEmpty {
                listOf(
                    SimCardInfo(slotNumber = 1, subscriptionId = 1, carrierName = "SIM 1", phoneNumber = "Primary SIM", isActiveDataSim = true),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                sims.forEach { sim ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectSim(sim) }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            SimSlotIcon(slotNumber = sim.slotNumber)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = sim.carrierName,
                                    color = NullColors.PureWhite,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (sim.phoneNumber.isNotBlank()) {
                                    Text(
                                        text = sim.phoneNumber,
                                        color = NullColors.InkSecondary,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (sim.isActiveDataSim) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Active Data SIM",
                                tint = NullColors.PureWhite,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }

            if (!state.hasUsageStatsAccess) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onGrantUsageAccess)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Allow Usage Access for live MB",
                        color = NullColors.InkPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = NullColors.InkSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Bottom "More Settings" pill button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.13f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .clickable(onClick = onMoreSettings),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "More Settings",
                    color = NullColors.PureWhite,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp,
                )
            }
        }
    }
}

@Composable
private fun SimSlotIcon(slotNumber: Int) {
    Box(
        modifier = Modifier.size(width = 24.dp, height = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val notch = w * 0.30f
            val path = Path().apply {
                moveTo(notch, 0f)
                lineTo(w, 0f)
                lineTo(w, h)
                lineTo(0f, h)
                lineTo(0f, notch)
                close()
            }
            drawPath(
                path = path,
                color = Color.White,
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        Text(
            text = slotNumber.toString(),
            color = NullColors.PureWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun StandaloneVerticalLiquidSlider(
    fraction: Float,
    icon: ImageVector,
    onValueChange: (Float) -> Unit,
    onLongPress: (() -> Unit)? = null,
    height: Dp = 176.dp,
    modifier: Modifier = Modifier,
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction.coerceIn(0.04f, 1f)) }
    val latestFraction by rememberUpdatedState(fraction.coerceIn(0.04f, 1f))
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnLongPress by rememberUpdatedState(onLongPress)
    val sliderScope = rememberCoroutineScope()
    val view = LocalView.current

    LaunchedEffect(fraction, isDragging) {
        if (!isDragging) {
            dragFraction = fraction.coerceIn(0.04f, 1f)
        }
    }

    val animatedIdleFractionState = animateFloatAsState(
        targetValue = dragFraction,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 900f),
        label = "sliderTapSpring",
    )
    // Pure 120fps direct local tracking while finger is down; silky spring on tap/external jumps (ZERO layout passes!)
    val currentFillFraction = {
        (if (isDragging) dragFraction else animatedIdleFractionState.value).coerceIn(0.04f, 1f)
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(NullRadii.controlSlider))
            .background(Color(0xA6101010))
            .drawBehind {
                val fillH = size.height * currentFillFraction()
                drawRect(
                    color = NullColors.PureWhite,
                    topLeft = Offset(0f, size.height - fillH),
                    size = Size(size.width, fillH),
                )
            }
            .border(1.dp, GlassBorderBrush, RoundedCornerShape(NullRadii.controlSlider))
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val startFrac = latestFraction
                    var moved = false
                    var longPressed = false
                    val longPressJob = latestOnLongPress?.let { handler ->
                        sliderScope.launch {
                            delay(480L)
                            if (!moved) {
                                longPressed = true
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                handler()
                            }
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!moved && !longPressed) {
                                    val tapFrac = (1f - (downPos.y / heightPx)).coerceIn(0.04f, 1f)
                                    dragFraction = tapFrac
                                    latestOnValueChange(tapFrac)
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                change.consume()
                                break
                            }
                            val deltaY = change.position.y - downPos.y
                            if (!moved && abs(deltaY) > 6f) {
                                moved = true
                                longPressJob?.cancel()
                                isDragging = true
                                dragFraction = startFrac
                            }
                            if (moved) {
                                // Smooth 1:1 relative finger tracking (matches SystemUI / iOS sliders)
                                change.consume()
                                val next = (startFrac - (deltaY / heightPx)).coerceIn(0.04f, 1f)
                                dragFraction = next
                                latestOnValueChange(next)
                            }
                        }
                    } finally {
                        longPressJob?.cancel()
                        isDragging = false
                    }
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (dragFraction >= 0.24f) NullColors.PureBlack else NullColors.PureWhite,
            modifier = Modifier
                .padding(bottom = 14.dp)
                .size(21.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MatteCircleToggle(
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    showPulseDot: Boolean = false,
    height: Dp = 76.dp,
    iconSize: Dp = 23.dp,
    modifier: Modifier = Modifier,
) {
    TactileCircleContainer(
        active = active,
        onClick = onClick,
        onLongClick = onLongClick,
        showPulseDot = showPulseDot,
        height = height,
        modifier = modifier,
    ) { iconScale, iconRot, contentTint ->
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    rotationZ = iconRot
                },
        )
    }
}

@Composable
private fun MatteCirclePainterToggle(
    painter: Painter,
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    height: Dp = 76.dp,
    iconSize: Dp = 23.dp,
    modifier: Modifier = Modifier,
) {
    TactileCircleContainer(
        active = active,
        onClick = onClick,
        onLongClick = onLongClick,
        showPulseDot = false,
        height = height,
        modifier = modifier,
    ) { iconScale, iconRot, contentTint ->
        Icon(
            painter = painter,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    rotationZ = iconRot
                },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TactileCircleContainer(
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    showPulseDot: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
    content: @Composable (iconScale: Float, iconRotation: Float, contentTint: Color) -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val tileScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 750f),
        label = "tilePressScale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) NullColors.PureWhite else GlassCardBg,
        animationSpec = tween(180),
        label = "tileBgColor",
    )
    val contentTint by animateColorAsState(
        targetValue = if (active) NullColors.PureBlack else NullColors.PureWhite,
        animationSpec = tween(180),
        label = "tileTintColor",
    )
    val iconBounce = remember { Animatable(1f) }
    val iconWiggle = remember { Animatable(0f) }

    fun triggerFeedbackAndClick() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        scope.launch {
            iconBounce.snapTo(1f)
            iconBounce.animateTo(1.26f, spring(dampingRatio = 0.55f, stiffness = 900f))
            iconBounce.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 620f))
        }
        scope.launch {
            iconWiggle.snapTo(0f)
            iconWiggle.animateTo(-13f, tween(55))
            iconWiggle.animateTo(11f, tween(65))
            iconWiggle.animateTo(-5f, tween(55))
            iconWiggle.animateTo(0f, tween(55))
        }
        onClick()
    }

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                val s = tileScaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, GlassBorderBrush, CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = ::triggerFeedbackAndClick,
                onLongClick = onLongClick?.let { handler ->
                    {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        handler()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(iconBounce.value, iconWiggle.value, contentTint)
        if (showPulseDot) {
            val pulse = rememberInfiniteTransition(label = "recPulse")
            val dotAlphaState = pulse.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                label = "recDotAlpha",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 11.dp, end = 13.dp)
                    .size(7.dp)
                    .graphicsLayer { alpha = dotAlphaState.value }
                    .clip(CircleShape)
                    .background(Color(0xFF141414)),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AnimatedTactilePill(
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    height: Dp,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
    content: @Composable (iconScale: Float, iconRotation: Float, contentTint: Color) -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val tileScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 750f),
        label = "pillPressScale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) NullColors.PureWhite else GlassCardBg,
        animationSpec = tween(180),
        label = "pillBgColor",
    )
    val contentTint by animateColorAsState(
        targetValue = if (active) NullColors.PureBlack else NullColors.PureWhite,
        animationSpec = tween(180),
        label = "pillTintColor",
    )
    val iconBounce = remember { Animatable(1f) }
    val iconWiggle = remember { Animatable(0f) }

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                val s = tileScaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, GlassBorderBrush, CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    scope.launch {
                        iconBounce.snapTo(1f)
                        iconBounce.animateTo(1.24f, spring(dampingRatio = 0.55f, stiffness = 900f))
                        iconBounce.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 620f))
                    }
                    scope.launch {
                        iconWiggle.snapTo(0f)
                        iconWiggle.animateTo(-12f, tween(55))
                        iconWiggle.animateTo(10f, tween(65))
                        iconWiggle.animateTo(0f, tween(55))
                    }
                    onClick()
                },
                onLongClick = onLongClick?.let { handler ->
                    {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        handler()
                    }
                },
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        content(iconBounce.value, iconWiggle.value, contentTint)
    }
}
