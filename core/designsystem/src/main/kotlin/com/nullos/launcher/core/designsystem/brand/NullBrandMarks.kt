package com.nullos.launcher.core.designsystem.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nullos.launcher.core.designsystem.R
import com.nullos.launcher.core.designsystem.theme.NullColors

/**
 * Exact 4-path Official Null Split-Ring Needle Sigil exported from Figma component 51:651 (160x160 viewBox).
 */
object OfficialSigilPaths {
    const val VIEWBOX = 160f

    const val LEFT_NEEDLE_RING =
        "M80 8L82.4 42V118L80 152C78.6 135 78 123.5 72.8 117.4C64.0291 115.823 56.0915 111.213 50.3748 104.376C44.6582 97.5398 41.5261 88.9117 41.5261 80C41.5261 71.0883 44.6582 62.4602 50.3748 55.6237C56.0915 48.7872 64.0291 44.1774 72.8 42.6C78 36.5 78.6 25 80 8ZM77.6 55.2V104.8C71.0226 104.8 64.7147 102.187 60.0638 97.5362C55.4128 92.8853 52.8 86.5774 52.8 80C52.8 73.4226 55.4128 67.1147 60.0638 62.4638C64.7147 57.8129 71.0226 55.2 77.6 55.2Z"

    const val LEFT_INNER_ECHO =
        "M76.2 58.6C71.0277 59.3088 66.2871 61.8669 62.8552 65.8011C59.4234 69.7353 57.5326 74.7793 57.5326 80C57.5326 85.2207 59.4234 90.2647 62.8552 94.1989C66.2871 98.1331 71.0277 100.691 76.2 101.4L76.5 99.6C71.7832 98.9244 67.4682 96.5706 64.3468 92.9703C61.2255 89.3701 59.5071 84.7649 59.5071 80C59.5071 75.2351 61.2255 70.6299 64.3468 67.0297C67.4682 63.4294 71.7832 61.0755 76.5 60.4L76.2 58.6Z"

    const val RIGHT_CRESCENT =
        "M88.4 43.8C96.7006 45.5547 104.146 50.1088 109.489 56.6992C114.832 63.2895 117.748 71.5159 117.748 80C117.748 88.4841 114.832 96.7105 109.489 103.301C104.146 109.891 96.7006 114.445 88.4 116.2L85.8 104.4C91.5142 103.361 96.6826 100.35 100.404 95.8906C104.125 91.4316 106.164 85.8079 106.164 80C106.164 74.1921 104.125 68.5684 100.404 64.1094C96.6826 59.6504 91.5142 56.6389 85.8 55.6L88.4 43.8Z"

    const val RIGHT_INNER_ECHO =
        "M86.8 59.4C91.1809 60.7815 95.0072 63.5236 97.7233 67.2281C100.439 70.9326 101.904 75.4065 101.904 80C101.904 84.5935 100.439 89.0674 97.7233 92.7719C95.0072 96.4764 91.1809 99.2185 86.8 100.6L86.3 98.9C90.3284 97.6421 93.8495 95.1299 96.3497 91.73C98.8499 88.3301 100.198 84.2202 100.198 80C100.198 75.7798 98.8499 71.6699 96.3497 68.27C93.8495 64.8701 90.3284 62.3579 86.3 61.1L86.8 59.4Z"
}

@Composable
fun OfficialNullSigil(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    tint: Color = NullColors.PureWhite,
    alpha: Float = 1f,
) {
    val paths = remember {
        listOf(
            PathParser().parsePathString(OfficialSigilPaths.LEFT_NEEDLE_RING).toPath().apply {
                fillType = PathFillType.EvenOdd
            },
            PathParser().parsePathString(OfficialSigilPaths.LEFT_INNER_ECHO).toPath(),
            PathParser().parsePathString(OfficialSigilPaths.RIGHT_CRESCENT).toPath(),
            PathParser().parsePathString(OfficialSigilPaths.RIGHT_INNER_ECHO).toPath(),
        )
    }

    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / OfficialSigilPaths.VIEWBOX
        val sy = this.size.height / OfficialSigilPaths.VIEWBOX
        withTransform({ scale(sx, sy, pivot = androidx.compose.ui.geometry.Offset.Zero) }) {
            paths.forEach { path ->
                drawPath(path = path, color = tint, alpha = alpha)
            }
        }
    }
}

@Composable
fun SplitVoidWordmark(
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
) {
    Image(
        painter = painterResource(id = R.drawable.null_wordmark_split_void),
        contentDescription = "Null",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(width = height * 1.602f, height = height),
    )
}
