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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawPath
import com.novelune.ui.theme.NoveluneColors
import androidx.compose.ui.draw.rotate

/**
 * Hand-crafted flat illustration: papers flying off a desk.
 * Gentle drift animation; static when reduced motion is on.
 */
@Composable
fun FlyingPapersScene(
    modifier: Modifier = Modifier,
    designWidth: Float = 320f,
    designHeight: Float = 200f,
    reduceMotion: Boolean = reducedMotionEnabled()
) {
    val transition = rememberInfiniteTransition(label = "papers")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(3800, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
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

        // a small moon, upper left
        drawCircle(ink, u(46f, 40f), radius = 16f * sx)
        drawCircle(dark, u(40f, 33f), radius = 11f * sx)

        // Desk at the bottom
        drawRoundRect(inkLow, u(24f, 158f), Size(272f * sx, 12f * sx), CornerRadius(6f * sx))

        // Coffee cup on the desk
        drawRoundRect(inkBright, u(196f, 132f), Size(24f * sx, 26f * sy), CornerRadius(5f * sx))

        // Papers flying off the desk (drift + sway)
        val papers = listOf(
            Triple(86f, 118f, 0f),
            Triple(128f, 96f, 0.35f),
            Triple(168f, 100f, 0.7f),
            Triple(58f, 96f, 0.15f)
        )
        papers.forEachIndexed { i, (x, baseY, phase) ->
            val driftAmt = if (reduceMotion) 0f else drift * 22f - (phase * 18f)
            val y = baseY - driftAmt
            val rot = if (reduceMotion) 0f else Math.sin((drift + phase) * Math.PI * 2).toFloat() * 16f + (phase * 24f)
            drawPaperAt(u(x, y), 34f * sx, 24f * sy, rot, inkBright)
        }

        // sparkles
        drawPath(sparklePath(56f * sx, 78f * sy, 4.5f * sx), color = inkSoft)
        drawPath(sparklePath(150f * sx, 46f * sy, 5.5f * sx), color = inkBright)
        drawPath(sparklePath(226f * sx, 118f * sy, 4f * sx), color = inkHigh)
    }
}

private fun DrawScope.drawPaperAt(center: Offset, width: Float, height: Float, rotationDeg: Float, color: androidx.compose.ui.graphics.Color) {
    val canvas = this.canvas
    canvas.save()
    canvas.rotate(rotationDeg, center.x, center.y)
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - width / 2f, center.y - height / 2f),
        size = Size(width, height),
        cornerRadius = CornerRadius(1.6f)
    )
    canvas.restore()
}
