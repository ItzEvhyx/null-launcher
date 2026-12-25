package com.nullos.launcher.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nullos.launcher.core.designsystem.theme.NullColors
import com.nullos.launcher.core.designsystem.theme.NullRadii

/**
 * Retains the real installed Android app logo, masks it into a crisp CircleShape,
 * and desaturates/tints it monochrome so every app matches Null's B&W aesthetic.
 */
@Composable
fun MonochromeCircleAppIcon(
    bitmap: ImageBitmap?,
    fallbackLetter: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0f)
            }
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(NullColors.ControlMatte)
            .border(1.dp, NullColors.IconRim, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = monochromeFilter,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = fallbackLetter.take(1).uppercase(),
                color = NullColors.InkPrimary,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Unified flush mobile Bottom Card Sheet used across every modal in Null Launcher
 * (Select Home App, Edit Home Quote, 8 Clock Styles, Browser Picker, Quiet Permissions).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NullBottomCardSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = NullRadii.sheetTop,
            topEnd = NullRadii.sheetTop,
            bottomStart = 0.dp,
            bottomEnd = 0.dp,
        ),
        containerColor = NullColors.SheetSurface,
        contentColor = NullColors.InkPrimary,
        scrimColor = NullColors.Scrim,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f))
                )
            }
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
fun NullPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(NullRadii.pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = NullColors.PureWhite,
            contentColor = NullColors.PureBlack,
            disabledContainerColor = NullColors.PureWhite.copy(alpha = 0.25f),
            disabledContentColor = NullColors.Obsidian950,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
        modifier = modifier,
    ) {
        Text(text = text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun NullSecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(NullRadii.pill))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(NullRadii.pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = NullColors.InkSecondary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

@Composable
fun NullGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = NullRadii.md,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(if (elevated) NullColors.Obsidian850 else NullColors.Obsidian800)
            .border(1.dp, NullColors.BorderGlass, RoundedCornerShape(cornerRadius))
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun NullSheetHeaderRow(
    title: String,
    badge: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = NullColors.PureWhite,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
        )
        if (badge != null) {
            Text(
                text = badge,
                color = NullColors.InkTertiary,
                fontFamily = com.nullos.launcher.core.designsystem.theme.NullFonts.Mono,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}
