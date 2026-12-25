package com.nullos.launcher.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.component.NullBottomCardSheet
import com.nullos.launcher.core.designsystem.component.NullPrimaryPillButton
import com.nullos.launcher.core.designsystem.component.NullSecondaryPillButton
import com.nullos.launcher.core.designsystem.component.NullSheetHeaderRow
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.BrowserApp
import com.nullos.launcher.core.domain.model.ClockStyle
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.model.MusicApp
import com.nullos.launcher.core.domain.model.NullPreferences
import com.nullos.launcher.core.domain.model.PermissionState
import com.nullos.launcher.core.domain.model.WeatherSnapshot
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun EditQuoteBottomSheet(
    currentQuote: String,
    onSave: (String) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(currentQuote) {
        mutableStateOf(if (currentQuote == NullPreferences.DEFAULT_QUOTE) "" else currentQuote)
    }
    val preview = NullPreferences.sanitizeQuote(draft)

    NullBottomCardSheet(onDismiss = onDismiss) {
        NullSheetHeaderRow(title = "Edit Quote", badge = "${draft.length}/${NullPreferences.MAX_QUOTE_CHARS}")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, NullColors.BorderSubtle, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = "“$preview”",
                color = NullColors.PureWhite,
                fontFamily = NullFonts.Serif,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.5.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            BasicTextField(
                value = draft,
                onValueChange = { if (it.length <= NullPreferences.MAX_QUOTE_CHARS) draft = it },
                maxLines = 2,
                cursorBrush = SolidColor(NullColors.PureWhite),
                textStyle = TextStyle(color = NullColors.PureWhite, fontSize = 14.5.sp),
                decorationBox = { inner ->
                    if (draft.isEmpty()) {
                        Text(
                            text = "Write your quote...",
                            color = NullColors.InkTertiary,
                            fontSize = 14.sp,
                        )
                    }
                    inner()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NullSecondaryPillButton(
                text = "Reset",
                onClick = {
                    onResetDefault()
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
            NullPrimaryPillButton(
                text = "Save",
                onClick = {
                    onSave(draft)
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun EditGitHubUserBottomSheet(
    currentUsername: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(currentUsername) { mutableStateOf(currentUsername) }

    NullBottomCardSheet(onDismiss = onDismiss) {
        NullSheetHeaderRow(title = "GitHub Widget", badge = "CONTRIBUTIONS")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.5.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = "@", color = NullColors.InkSecondary, fontFamily = NullFonts.Mono, fontSize = 15.sp)
            BasicTextField(
                value = draft,
                onValueChange = { if (it.length <= 39) draft = it.replace(" ", "") },
                singleLine = true,
                cursorBrush = SolidColor(NullColors.PureWhite),
                textStyle = TextStyle(color = NullColors.PureWhite, fontFamily = NullFonts.Mono, fontSize = 15.sp),
                decorationBox = { inner ->
                    if (draft.isEmpty()) {
                        Text(text = "username", color = NullColors.InkTertiary, fontFamily = NullFonts.Mono, fontSize = 15.sp)
                    }
                    inner()
                },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NullSecondaryPillButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            NullPrimaryPillButton(
                text = "Sync",
                enabled = draft.isNotBlank(),
                onClick = {
                    onSave(draft)
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun ClockStylePickerBottomSheet(
    activeStyle: ClockStyle,
    use24HourClock: Boolean,
    weather: WeatherSnapshot,
    onSelectStyle: (ClockStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val previewTime = remember { LocalTime.now() }
    val previewDate = remember { LocalDate.now() }

    NullBottomCardSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Clock Style",
                color = NullColors.PureWhite,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .wrapContentWidth()
                    .clip(CircleShape)
                    .background(NullColors.PureWhite)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Done",
                    color = NullColors.PureBlack,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        val rows = ClockStyle.entries.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { style ->
                    val selected = style == activeStyle
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = if (selected) 0.12f else 0.045f))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = Color.White.copy(alpha = if (selected) 0.72f else 0.13f),
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onSelectStyle(style) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = style.displayName,
                            color = if (selected) NullColors.PureWhite else NullColors.InkTertiary,
                            fontFamily = NullFonts.Mono,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 10.sp,
                            maxLines = 1,
                        )
                        ClockStyleMiniPreview(
                            style = style,
                            time = previewTime,
                            date = previewDate,
                            weather = weather,
                            use24Hour = use24HourClock,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserPickerBottomSheet(
    pendingQuery: String?,
    browsers: List<BrowserApp>,
    currentDefaultPkg: String?,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onChoose: (packageName: String, always: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedPkg by remember(browsers, currentDefaultPkg) {
        mutableStateOf(currentDefaultPkg ?: browsers.firstOrNull()?.packageName)
    }

    NullBottomCardSheet(onDismiss = onDismiss) {
        Text(
            text = if (pendingQuery != null) "Search “$pendingQuery” with" else "Search Browser",
            color = NullColors.PureWhite,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (browsers.isEmpty()) {
            Text(text = "No browsers detected.", color = NullColors.InkSecondary, fontSize = 13.sp)
        } else {
            browsers.take(5).forEach { browser ->
                val isSel = browser.packageName == selectedPkg
                var bmp by remember(browser.packageName) { mutableStateOf(getCachedPackageIcon(browser.packageName)) }
                if (bmp == null) {
                    LaunchedEffect(browser.packageName) { bmp = loadPackageIcon(browser.packageName) }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = if (isSel) 0.11f else 0.04f))
                        .border(
                            width = if (isSel) 1.5.dp else 1.dp,
                            color = Color.White.copy(alpha = if (isSel) 0.55f else 0.10f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { selectedPkg = browser.packageName }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MonochromeCircleAppIcon(bitmap = bmp, fallbackLetter = browser.label, size = 30.dp)
                        Text(
                            text = browser.label,
                            color = if (isSel) NullColors.PureWhite else NullColors.InkSecondary,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 15.sp,
                        )
                    }
                    if (isSel) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(NullColors.PureWhite),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = NullColors.PureBlack, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NullSecondaryPillButton(
                text = "Just once",
                onClick = {
                    selectedPkg?.let { onChoose(it, false) }
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
            NullPrimaryPillButton(
                text = "Always",
                enabled = selectedPkg != null,
                onClick = {
                    selectedPkg?.let { onChoose(it, true) }
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun MusicAppPickerBottomSheet(
    musicApps: List<MusicApp>,
    allApps: List<AppEntry>,
    currentDefaultPkg: String?,
    getCachedPackageIcon: (String) -> ImageBitmap?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onChoose: (packageName: String, always: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var showAllApps by remember { mutableStateOf(musicApps.isEmpty()) }
    val displayList = remember(musicApps, allApps, showAllApps) {
        if (!showAllApps && musicApps.isNotEmpty()) {
            musicApps
        } else {
            val seen = LinkedHashSet<String>()
            buildList {
                musicApps.forEach {
                    if (seen.add(it.packageName)) add(it)
                }
                allApps
                    .distinctBy { it.key.packageName }
                    .sortedBy { it.displayLabel.lowercase() }
                    .forEach { entry ->
                        if (seen.add(entry.key.packageName)) {
                            add(MusicApp(packageName = entry.key.packageName, label = entry.displayLabel))
                        }
                    }
            }
        }
    }

    var selectedPkg by remember(displayList, currentDefaultPkg) {
        mutableStateOf(currentDefaultPkg ?: displayList.firstOrNull()?.packageName)
    }

    NullBottomCardSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Open Music With",
                color = NullColors.PureWhite,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (musicApps.isNotEmpty()) {
                Text(
                    text = if (showAllApps) "Music apps" else "All apps",
                    color = NullColors.InkSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showAllApps = !showAllApps }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        if (displayList.isEmpty()) {
            Text(text = "No music apps detected.", color = NullColors.InkSecondary, fontSize = 13.sp)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(displayList, key = { it.packageName }) { app ->
                    val isSel = app.packageName == selectedPkg
                    var bmp by remember(app.packageName) { mutableStateOf(getCachedPackageIcon(app.packageName)) }
                    if (bmp == null) {
                        LaunchedEffect(app.packageName) { bmp = loadPackageIcon(app.packageName) }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = if (isSel) 0.11f else 0.04f))
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = Color.White.copy(alpha = if (isSel) 0.55f else 0.10f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { selectedPkg = app.packageName }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            MonochromeCircleAppIcon(bitmap = bmp, fallbackLetter = app.label, size = 30.dp)
                            Text(
                                text = app.label,
                                color = if (isSel) NullColors.PureWhite else NullColors.InkSecondary,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isSel) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(NullColors.PureWhite),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = NullColors.PureBlack, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NullSecondaryPillButton(
                text = "Just once",
                onClick = {
                    selectedPkg?.let { onChoose(it, false) }
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
            NullPrimaryPillButton(
                text = "Always",
                enabled = selectedPkg != null,
                onClick = {
                    selectedPkg?.let { onChoose(it, true) }
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun QuietPermissionsBottomSheet(
    permissionState: PermissionState,
    onGrantNotificationAccess: () -> Unit,
    onGrantLocation: () -> Unit,
    onGrantWriteSettings: () -> Unit,
    onGrantWallpaperBlur: () -> Unit,
    onGrantDndAccess: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onGrantShizukuAccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    NullBottomCardSheet(onDismiss = onDismiss) {
        Text(text = "Permissions", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)

        PermissionRow(
            icon = Icons.Rounded.NotificationsNone,
            title = "Notifications & Media",
            desc = "Notification shade & live cover art",
            granted = permissionState.hasNotificationAccess,
            onAllow = onGrantNotificationAccess,
        )
        PermissionRow(
            icon = Icons.Rounded.NightsStay,
            title = "Focus / Do Not Disturb",
            desc = "Direct 1-tap Focus toggle in Controls",
            granted = permissionState.hasDndAccess,
            onAllow = onGrantDndAccess,
        )
        PermissionRow(
            icon = Icons.Rounded.DataUsage,
            title = "Live Mobile Data",
            desc = "Exact daily cellular MB consumed today",
            granted = permissionState.hasUsageStatsAccess,
            onAllow = onGrantUsageAccess,
        )
        if (permissionState.isShizukuInstalled) {
            PermissionRow(
                icon = Icons.Rounded.Tune,
                title = "Direct System Toggles",
                desc = "Shizuku 1-tap Wi-Fi, Bluetooth, Data & Airplane",
                granted = permissionState.hasShizukuAccess,
                actionLabel = "Allow",
                onAllow = onGrantShizukuAccess,
            )
        }
        PermissionRow(
            icon = Icons.Rounded.BlurOn,
            title = "Wallpaper Glass Blur",
            desc = "Blur live wallpaper behind controls & search",
            granted = permissionState.hasWallpaperBlurAccess,
            onAllow = onGrantWallpaperBlur,
        )
        PermissionRow(
            icon = Icons.Rounded.LocationOn,
            title = "Location",
            desc = "Local temperature & weather icon",
            granted = permissionState.hasLocationPermission,
            onAllow = onGrantLocation,
        )
        PermissionRow(
            icon = Icons.Rounded.Brightness6,
            title = "Brightness & Auto-Rotate",
            desc = "Control Center brightness & rotation toggles",
            granted = permissionState.hasWriteSettings,
            onAllow = onGrantWriteSettings,
        )
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    granted: Boolean,
    actionLabel: String = "Allow",
    onAllow: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = if (granted) 0.09f else 0.04f))
            .border(1.dp, Color.White.copy(alpha = if (granted) 0.24f else 0.10f), RoundedCornerShape(16.dp))
            .clickable(enabled = !granted, onClick = onAllow)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(icon, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(19.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(text = desc, color = NullColors.InkTertiary, fontSize = 11.5.sp)
            }
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (granted) Color.White.copy(alpha = 0.14f) else NullColors.PureWhite)
                .clickable(enabled = !granted, onClick = onAllow)
                .padding(horizontal = 13.dp, vertical = 6.dp),
        ) {
            Text(
                text = if (granted) "Active" else actionLabel,
                color = if (granted) NullColors.PureWhite else NullColors.PureBlack,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
