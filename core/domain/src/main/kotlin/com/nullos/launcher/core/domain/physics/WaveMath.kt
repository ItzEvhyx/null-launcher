package com.nullos.launcher.core.domain.physics

import kotlin.math.abs
import kotlin.math.exp

data class WaveTransform(
    val translationX: Float,
    val scale: Float,
    val alpha: Float,
    val influence: Float,
)

/**
 * Pure 120Hz Gaussian wave solver for the concave right-edge A–Z scrubber.
 * Runs inside Modifier.graphicsLayer {} with zero layout passes.
 */
object WaveMath {
    fun compute(
        touchY: Float?,
        itemCenterY: Float,
        engagement: Float,
        sigmaPx: Float,
        maxShiftPx: Float,
        maxScale: Float = 1.85f,
        directionSign: Float = -1f,
    ): WaveTransform {
        if (touchY == null || engagement <= 0.001f || sigmaPx <= 0f) {
            return WaveTransform(
                translationX = 0f,
                scale = 1f,
                alpha = 0.56f,
                influence = 0f,
            )
        }
        val d = abs(touchY - itemCenterY)
        val clampedEngagement = engagement.coerceIn(0f, 1f)
        val influence = exp(-(d * d) / (2f * sigmaPx * sigmaPx)) * clampedEngagement
        return WaveTransform(
            translationX = directionSign * maxShiftPx * influence,
            scale = 1f + (maxScale - 1f) * influence,
            alpha = (0.48f + 0.52f * influence).coerceIn(0f, 1f),
            influence = influence,
        )
    }
}
