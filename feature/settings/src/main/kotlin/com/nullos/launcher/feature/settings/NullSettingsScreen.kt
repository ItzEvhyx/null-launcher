package com.nullos.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.SwipeDown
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
import androidx.compose.ui.text.style.TextOverflow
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
    defaultMusicAppLabel: String?,
    onBack: () -> Unit,
    onEditFavorites: () -> Unit,
    onOpenClockStyles: () -> Unit,
    onToggleUse24HourClock: (Boolean) -> Unit,
    onOpenGitHubSettings: () -> Unit,
    onOpenEditQuote: () -> Unit,
    onToggleUnlockRipple: (Boolean) -> Unit,
    onTestUnlockRipple: () -> Unit,
    onToggleImmersiveTopSwipe: (Boolean) -> Unit,
    onOpenBrowserPicker: () -> Unit,
    onOpenMusicPicker: () -> Unit,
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
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Brand Header with ChevronLeft back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OfficialNullSigil(size = 32.dp)
                SplitVoidWordmark(height = 28.dp)
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClick = onBack)
                    .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(18.dp))
                Text(text = "Home", color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 12.5.sp)
            }
        }

        SettingsRow(
            icon = Icons.Rounded.Apps,
            title = "Favorites",
            subtitle = "$favoriteCount / ${NullPreferences.MAX_FAVORITES}",
            onClick = onEditFavorites,
        )

        SettingsRow(
            icon = Icons.Rounded.AccessTime,
            title = "Clock Style",
            subtitle = preferences.clockStyle.displayName,
            onClick = onOpenClockStyles,
        )

        SettingsToggleRow(
            icon = Icons.Rounded.Schedule,
            title = "24-Hour Clock",
            subtitle = if (preferences.use24HourClock) "24-hour (16:52)" else "12-hour (4:52)",
            checked = preferences.use24HourClock,
            onCheckedChange = onToggleUse24HourClock,
            onRowClick = { onToggleUse24HourClock(!preferences.use24HourClock) },
        )

        SettingsRow(
            icon = Icons.Rounded.Code,
            title = "GitHub Contributions",
            subtitle = "@${preferences.githubUsername}",
            onClick = onOpenGitHubSettings,
        )

        SettingsRow(
            icon = Icons.Rounded.Edit,
            title = "Home Quote",
            subtitle = "“${preferences.homeQuote}”",
            onClick = onOpenEditQuote,
        )

        SettingsToggleRow(
            icon = Icons.Rounded.SwipeDown,
            title = "Top Swipe Controls",
            subtitle = "Hide system bar on Home for Null shades",
            checked = preferences.immersiveTopSwipeOverride,
            onCheckedChange = onToggleImmersiveTopSwipe,
            onRowClick = { onToggleImmersiveTopSwipe(!preferences.immersiveTopSwipeOverride) },
        )

        SettingsToggleRow(
            icon = Icons.Rounded.RadioButtonChecked,
            title = "Unlock Ripple",
            subtitle = "Tap row to preview",
            checked = preferences.unlockRippleEnabled,
            onCheckedChange = onToggleUnlockRipple,
            onRowClick = onTestUnlockRipple,
        )

        SettingsRow(
            icon = Icons.Rounded.Language,
            title = "Search Browser",
            subtitle = defaultBrowserLabel ?: "Ask on first search",
            onClick = onOpenBrowserPicker,
        )

        SettingsRow(
            icon = Icons.Rounded.MusicNote,
            title = "Music App",
            subtitle = defaultMusicAppLabel ?: "Ask on first tap",
            onClick = onOpenMusicPicker,
        )

        SettingsRow(
            icon = Icons.Rounded.PlayArrow,
            title = "Welcome Animation",
            subtitle = "Still Breath · 1.5×",
            onClick = onReplayWelcome,
        )

        SettingsRow(
            icon = Icons.Rounded.VisibilityOff,
            title = "Hidden Apps",
            subtitle = "${hiddenApps.size}",
            onClick = { showHiddenList = !showHiddenList },
        )

        if (showHiddenList && hiddenApps.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.04f))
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

        val corePerms = listOf(
            permissionState.hasNotificationAccess,
            permissionState.hasDndAccess,
            permissionState.hasWallpaperBlurAccess,
            permissionState.hasLocationPermission,
            permissionState.hasWriteSettings,
        )
        val totalPerms = if (permissionState.isShizukuInstalled) 6 else 5
        val activePerms = corePerms.count { it } + if (permissionState.isShizukuInstalled && permissionState.hasShizukuAccess) 1 else 0

        SettingsRow(
            icon = Icons.Rounded.NotificationsNone,
            title = "Permissions",
            subtitle = "$activePerms / $totalPerms active",
            onClick = onOpenPermissions,
        )

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, NullColors.BorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onRowClick)
            .padding(horizontal = 15.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(icon, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(19.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
                Text(text = subtitle, color = NullColors.InkTertiary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NullColors.PureBlack,
                checkedTrackColor = NullColors.PureWhite,
                uncheckedThumbColor = NullColors.InkSecondary,
                uncheckedTrackColor = NullColors.ControlMatte,
            ),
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
            Icon(icon, contentDescription = null, tint = NullColors.PureWhite, modifier = Modifier.size(19.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, color = NullColors.PureWhite, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
                Text(text = subtitle, color = NullColors.InkTertiary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = NullColors.InkTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}
