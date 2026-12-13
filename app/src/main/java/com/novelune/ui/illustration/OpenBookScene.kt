package com.novelune.ui.illustration

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberInfiniteTransition
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import com.novelune.ui.theme.NoveluneColors

/**
 * Hand-crafted flat illustration: an open book with rising sparkles.
 * Flat teal on dark, transparent background.
 */
@Composable
fun OpenBookScene(
    modifier: Modifier = Modifier,
    designWidth: Float = 280f,
    designHeight: Float = 180f,
    reduceMotion: Boolean = reducedMotionEnabled()
) {
    val transition = rememberInfiniteTransition(label = "rise")
    val rise by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
        label = "rise"
    )

    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height
        val sx = w / designWidth
        val sy = h / designHeight
        fun u(x: Float, y: Float) = Offset(x * sx, y * sy)

        val ink = NoveluneColors.IllTeal1
        val inkLow = NoveluneColors.IllTeal2
        val inkHigh = NoveluneColors.IllTeal3
        val inkSoft = NoveluneColors.IllTeal4
        val inkBright = NoveluneColors.IllTeal5
        val dark = NoveluneColors.IllMid

        // rising sparkles (animated)
        val risePx = if (reduceMotion) 0f else (1f - rise) * 18f * sy
        listOf(60f, 98f, 138f, 178f, 218f).forEachIndexed { i, x ->
            val alpha = if (reduceMotion) 0.8f else (0.25f + rise * 0.75f)
            val y = 36f - (i % 2) * 10f - risePx
            drawPath(
                sparklePath((x * sx), (y * sy), (4f + (i % 2) * 2f) * sx),
                color = inkBright.copy(alpha = alpha)
            )
        }

        // book cover (dark spine)
        drawRoundRect(
            color = inkLow,
            topLeft = u(36f, 100f),
            size = Size(208f * sx, 52f * sy),
            cornerRadius = CornerRadius(8f * sx)
        )
        // pages (flat light shapes)
        drawRoundRect(
            color = inkSoft,
            topLeft = u(44f, 92f),
            size = Size(95f * sx, 50f * sy),
            cornerRadius = CornerRadius(6f * sx)
        )
        drawRoundRect(
            color = inkBright,
            topLeft = u(140f, 92f),
            size = Size(95f * sx, 50f * sy),
            cornerRadius = CornerRadius(6f * sx)
        )
        // page text lines
        listOf(108f, 122f, 136f).forEach { y ->
            drawLine(
                inkLow,
                u(56f, y),
                u(128f, y),
                strokeWidth = 2.2f * sx,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
        listOf(108f, 122f, 136f).forEach { y ->
            drawLine(
                inkHigh,
                u(152f, y),
                u(222f, y),
                strokeWidth = 2.2f * sx,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
        // spine crease
        drawLine(dark, u(139f, 90f), u(139f, 146f), strokeWidth = 3f * sx, cap = androidx.compose.ui.graphics.StrokeCap.Round)

        // flat moon accent
        drawCircle(ink, u(240f, 46f), radius = 12f * sx)
        drawCircle(dark, u(234f, 40f), radius = 8f * sx)
    }
}
