package com.nullos.launcher.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsNone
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.component.MonochromeCircleAppIcon
import com.nullos.launcher.core.designsystem.component.NullBottomCardSheet
import com.nullos.launcher.core.designsystem.component.NullPrimaryPillButton
import com.nullos.launcher.core.designsystem.component.NullSecondaryPillButton
import com.nullos.launcher.core.designsystem.component.NullSheetHeaderRow
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullFonts
import com.nullos.launcher.core.domain.model.BrowserApp
import com.nullos.launcher.core.domain.model.ClockStyle
import com.nullos.launcher.core.domain.model.NullPreferences
import com.nullos.launcher.core.domain.model.PermissionState

/**
 * UX-05 · Flush Bottom Card Sheet — Edit Home Quote (auto-quoted, 2 rows / 72 chars max).
 */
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
        NullSheetHeaderRow(title = "Edit Home Quote", badge = "AUTO-QUOTED")

        // Live serif preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.45f))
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
            )
        }

        // Input box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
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
                            text = "Type a calm reminder (quotation marks added automatically)...",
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
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = "2 rows max · quotation marks auto-added", color = NullColors.InkTertiary, fontSize = 11.5.sp)
            Text(
                text = "${draft.length} / ${NullPreferences.MAX_QUOTE_CHARS}",
                color = NullColors.InkSecondary,
                fontFamily = NullFonts.Mono,
                fontSize = 11.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NullSecondaryPillButton(
                text = "Reset default",
                onClick = {
                    onResetDefault()
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
            NullPrimaryPillButton(
                text = "Save Quote",
                onClick = {
                    onSave(draft)
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * UX-06 · Flush Bottom Card Sheet — 8 Clock Styles Picker.
 */
@Composable
fun ClockStylePickerBottomSheet(
    activeStyle: ClockStyle,
    onSelectStyle: (ClockStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    NullBottomCardSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "Clock Styles (8)", color = NullColors.PureWhite, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Text(text = "Every style includes Day · Calendar · Weather", color = NullColors.InkTertiary, fontSize = 12.sp)
            }
            NullPrimaryPillButton(text = "Done", onClick = onDismiss)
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
                            .background(Color.White.copy(alpha = if (selected) 0.14f else 0.05f))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = Color.White.copy(alpha = if (selected) 0.72f else 0.14f),
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onSelectStyle(style) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${style.indexLabel} · ${style.displayName.uppercase()}",
                            color = if (selected) NullColors.PureWhite else NullColors.InkTertiary,
                            fontFamily = NullFonts.Mono,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.6.sp,
                        )
                        Text(
                            text = style.previewSample,
                            color = NullColors.PureWhite,
                            fontFamily = if (style == ClockStyle.EDITORIAL || style == ClockStyle.SERIF_STACK) NullFonts.Serif
                            else if (style == ClockStyle.SPLIT_FLAP || style == ClockStyle.DOT_MATRIX) NullFonts.Mono
                            else NullFonts.Sans,
                            fontWeight = if (style == ClockStyle.SWISS_TALL) FontWeight.Black else FontWeight.Medium,
                            fontSize = 20.sp,
                        )
                        Text(text = "Thu 24 · ☁ 30°", color = NullColors.InkSecondary, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

/**
 * UX-09 · Flush Bottom Card Sheet — First-Time Web Search Browser Picker (Just once / Always).
 */
@Composable
fun BrowserPickerBottomSheet(
    pendingQuery: String?,
    browsers: List<BrowserApp>,
    currentDefaultPkg: String?,
    loadPackageIcon: suspend (String) -> ImageBitmap?,
    onChoose: (packageName: String, always: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedPkg by remember(browsers, currentDefaultPkg) {
        mutableStateOf(currentDefaultPkg ?: browsers.firstOrNull()?.packageName)
    }

    NullBottomCardSheet(onDismiss = onDismiss) {
        Text(
            text = if (pendingQuery != null) "WEB SEARCH" else "DEFAULT BROWSER",
            color = NullColors.InkTertiary,
            fontFamily = NullFonts.Mono,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
        )
        Text(
            text = if (pendingQuery != null) "Search “$pendingQuery” with…" else "Choose default search browser",
            color = NullColors.PureWhite,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
        )

        if (browsers.isEmpty()) {
            Text(text = "No external browsers detected on device.", color = NullColors.InkSecondary, fontSize = 13.sp)
        } else {
            browsers.take(5).forEach { browser ->
                val isSel = browser.packageName == selectedPkg
                var bmp by remember(browser.packageName) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(browser.packageName) { bmp = loadPackageIcon(browser.packageName) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = if (isSel) 0.12f else 0.04f))
                        .border(
                            width = if (isSel) 1.5.dp else 1.dp,
                            color = Color.White.copy(alpha = if (isSel) 0.55f else 0.10f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { selectedPkg = browser.packageName }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MonochromeCircleAppIcon(bitmap = bmp, fallbackLetter = browser.label, size = 32.dp)
                        Text(
                            text = browser.label,
                            color = if (isSel) NullColors.PureWhite else NullColors.InkSecondary,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 15.5.sp,
                        )
                    }
                    if (isSel) {
                        Text(
                            text = "SELECTED",
                            color = NullColors.PureWhite,
                            fontFamily = NullFonts.Mono,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                        )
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

/**
 * UX-15 · Flush Bottom Card Sheet — Just-In-Time Quiet Permissions.
 */
@Composable
fun QuietPermissionsBottomSheet(
    permissionState: PermissionState,
    onGrantNotificationAccess: () -> Unit,
    onGrantLocation: () -> Unit,
    onGrantWriteSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    NullBottomCardSheet(onDismiss = onDismiss) {
        Text(
            text = "OPTIONAL · ASK ONLY WHEN NEEDED",
            color = NullColors.InkTertiary,
            fontFamily = NullFonts.Mono,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
        )
        Text(text = "Unlock calm extras", color = NullColors.PureWhite, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        Text(
            text = "Null works great without these. Grant only what you use — revoke anytime.",
            color = NullColors.InkSecondary,
            fontSize = 13.sp,
        )

        PermissionRow(
            icon = Icons.Rounded.NotificationsNone,
            title = "Notification & Media Access",
            desc = "Calm Notification Shade & live Vinyl lyrics",
            granted = permissionState.hasNotificationAccess,
            onAllow = onGrantNotificationAccess,
        )
        PermissionRow(
            icon = Icons.Rounded.LocationOn,
            title = "Weather Location",
            desc = "Minimal icon + temperature (☁ 30°)",
            granted = permissionState.hasLocationPermission,
            onAllow = onGrantLocation,
        )
        PermissionRow(
            icon = Icons.Rounded.Brightness6,
            title = "System Brightness Control",
            desc = "Adjust screen brightness from Control Center",
            granted = permissionState.hasWriteSettings,
            onAllow = onGrantWriteSettings,
        )

        NullSecondaryPillButton(
            text = "Not now — keep using Null",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    granted: Boolean,
    onAllow: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = if (granted) 0.09f else 0.04f))
            .border(1.dp, Color.White.copy(alpha = if (granted) 0.24f else 0.10f), RoundedCornerShape(16.dp))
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
                .background(if (granted) Color.White.copy(alpha = 0.16f) else NullColors.PureWhite)
                .clickable(enabled = !granted, onClick = onAllow)
                .padding(horizontal = 13.dp, vertical = 6.dp),
        ) {
            Text(
                text = if (granted) "Active ✓" else "Allow",
                color = if (granted) NullColors.PureWhite else NullColors.PureBlack,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
        }
    }
}
