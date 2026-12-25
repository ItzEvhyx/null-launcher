package com.nullos.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.brand.OfficialNullSigil
import com.nullos.launcher.core.designsystem.brand.SplitVoidWordmark
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.model.NullPreferences
import com.nullos.launcher.core.domain.model.PermissionState

@Composable
fun NullSettingsScreen(
    preferences: NullPreferences,
    favoriteCount: Int,
    hiddenApps: List<AppEntry>,
    permissionState: PermissionState,
    defaultBrowserLabel: String?,
    onBack: () -> Unit,
    onEditFavorites: () -> Unit,
    onOpenClockStyles: () -> Unit,
    onOpenEditQuote: () -> Unit,
    onToggleUnlockRipple: (Boolean) -> Unit,
    onTestUnlockRipple: () -> Unit,
    onOpenBrowserPicker: () -> Unit,
    onReplayWelcome: () -> Unit,
    onOpenPermissions: () -> Unit,
    onUnhideApp: (ComponentKey) -> Unit,
) {
    var showHiddenList by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NullColors.Obsidian900)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Official Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OfficialNullSigil(size = 34.dp)
                SplitVoidWordmark(height = 30.dp)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(text = "← Home", color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)
            }
        }

        SettingsRow(
            icon = Icons.Rounded.Apps,
            title = "Favorite Apps",
            subtitle = "$favoriteCount of ${NullPreferences.MAX_FAVORITES} pinned · Edit A–Z checklist",
            onClick = onEditFavorites,
        )

        SettingsRow(
            icon = Icons.Rounded.AccessTime,
            title = "Clock & Top Widgets",
            subtitle = "${preferences.clockStyle.displayName} · 8 styles + Real Vinyl Lyrics",
            onClick = onOpenClockStyles,
        )

        SettingsRow(
            icon = Icons.Rounded.Edit,
            title = "Home Quote",
            subtitle = "“${preferences.homeQuote}”",
            onClick = onOpenEditQuote,
        )

        // Unlock Ripple row with switch + live test tap
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.045f))
                .border(1.dp, NullColors.BorderSubtle, RoundedCornerShape(16.dp))
                .clickable(onClick = onTestUnlockRipple)
                .padding(horizontal = 15.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.RadioButtonChecked, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = "Unlock Ripple Animation", color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
                    Text(text = "Tap row to preview · Native lock untouched", color = NullColors.InkTertiary, fontSize = 11.5.sp)
                }
            }
            Switch(
                checked = preferences.unlockRippleEnabled,
                onCheckedChange = onToggleUnlockRipple,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = NullColors.PureBlack,
                    checkedTrackColor = NullColors.PureWhite,
                    uncheckedThumbColor = NullColors.InkSecondary,
                    uncheckedTrackColor = NullColors.ControlMatte,
                ),
            )
        }

        SettingsRow(
            icon = Icons.Rounded.Language,
            title = "Default Web Search Browser",
            subtitle = defaultBrowserLabel ?: "Ask on first search (Just once / Always)",
            onClick = onOpenBrowserPicker,
        )

        SettingsRow(
            icon = Icons.Rounded.PlayArrow,
            title = "Replay Welcome Animation",
            subtitle = "Still Breath Aperture · 1.5× (2.4s)",
            onClick = onReplayWelcome,
        )

        SettingsRow(
            icon = Icons.Rounded.VisibilityOff,
            title = "Hidden Apps",
            subtitle = "${hiddenApps.size} hidden from A–Z list",
            onClick = { showHiddenList = !showHiddenList },
        )

        if (showHiddenList && hiddenApps.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.03f))
                    .border(1.dp, NullColors.BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                hiddenApps.forEach { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = app.displayLabel, color = NullColors.InkSecondary, fontSize = 13.5.sp)
                        Text(
                            text = "Unhide",
                            color = NullColors.PureWhite,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clickable { onUnhideApp(app.key) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        val activePerms = listOf(
            permissionState.hasNotificationAccess,
            permissionState.hasLocationPermission,
            permissionState.hasWriteSettings,
        ).count { it }

        SettingsRow(
            icon = Icons.Rounded.NotificationsNone,
            title = "Permissions & Privacy",
            subtitle = "$activePerms of 3 optional extras active",
            onClick = onOpenPermissions,
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, NullColors.BorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(icon, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
                Text(text = subtitle, color = NullColors.InkTertiary, fontSize = 11.5.sp, maxLines = 1)
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = NullColors.InkTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}
