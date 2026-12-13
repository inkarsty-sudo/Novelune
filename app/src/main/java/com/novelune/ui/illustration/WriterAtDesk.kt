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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import com.novelune.ui.theme.NoveluneColors
import androidx.compose.ui.draw.rotate

/**
 * Hand-crafted flat illustration: a writer at a laptop on a warm desk,
 * beneath a teal moon and twinkling sparkles. Transparent background -
 * the parent supplies the surface color.
 */
@Composable
fun WriterAtDesk(
    modifier: Modifier = Modifier,
    designWidth: Float = 360f,
    designHeight: Float = 220f,
    reduceMotion: Boolean = reducedMotionEnabled()
) {
    val paperDrift = rememberInfiniteTransition(label = "drift")
    val driftProgress by paperDrift.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(3600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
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
        val inkMid = NoveluneColors.IllMid
        val inkLow = NoveluneColors.IllTeal2
        val inkHigh = NoveluneColors.IllTeal3
        val inkSoft = NoveluneColors.IllTeal4
        val inkBright = NoveluneColors.IllTeal5

        // ---- Moon (upper right)
        drawCircle(ink, u(285f, 52f), radius = 34f * sx)
        drawCircle(inkMid, u(276f, 44f), radius = 8f * sx)
        drawCircle(inkMid, u(300f, 61f), radius = 5f * sx)

        // ---- Sparkles
        drawSparkleAt(u(52f, 40f), 7f * sx, inkBright, 0.9f)
        drawSparkleAt(u(188f, 30f), 5f * sx, inkSoft, 0.75f)
        drawSparkleAt(u(80f, 96f), 4f * sx, inkHigh, 0.65f)
        drawSparkleAt(u(318f, 92f), 5f * sx, inkBright, 0.8f)

        // ---- Writer (head + body)
        drawCircle(inkBright, u(178f, 126f), radius = 13f * sx)
        drawRoundRect(
            color = ink,
            topLeft = u(154f, 144f),
            size = Size(48f * sx, 34f * sx),
            cornerRadius = CornerRadius(18f * sx)
        )

        // ---- Desk
        drawRoundRect(
            color = inkLow,
            topLeft = u(18f, 178f),
            size = Size(330f * sx, 14f * sx),
            cornerRadius = CornerRadius(7f * sx)
        )

        // ---- Laptop base + screen (with teal content lines)
        drawRoundRect(
            color = inkMid,
            topLeft = u(112f, 174f),
            size = Size(132f * sx, 8f * sx),
            cornerRadius = CornerRadius(4f * sx)
        )
        drawRoundRect(
            color = inkMid,
            topLeft = u(124f, 116f),
            size = Size(108f * sx, 60f * sx),
            cornerRadius = CornerRadius(6f * sx)
        )
        drawLine(inkHigh, u(136f, 134f), u(214f, 134f), strokeWidth = 2.5f * sx)
        drawLine(inkSoft, u(136f, 146f), u(206f, 146f), strokeWidth = 2.5f * sx)
        drawLine(inkHigh, u(136f, 158f), u(222f, 158f), strokeWidth = 2.5f * sx)
        drawLine(inkSoft, u(136f, 170f), u(190f, 170f), strokeWidth = 2.5f * sx)

        // ---- Coffee cup
        drawRoundRect(
            color = inkBright,
            topLeft = u(268f, 156f),
            size = Size(22f * sx, 20f * sx),
            cornerRadius = CornerRadius(4f * sx)
        )
        drawRoundRect(
            color = inkBright,
            topLeft = u(288f, 160f),
            size = Size(7f * sx, 12f * sx),
            cornerRadius = CornerRadius(3f * sx)
        )

        // ---- Scattered papers on the desk (one gently drifts)
        drawPaperAt(u(60f, 174f), 24f * sx, 16f * sy, -7f, inkBright)
        drawPaperAt(u(262f, 170f), 24f * sx, 16f * sy, 9f, inkBright)
        val driftDesign = if (reduceMotion) 0f else driftProgress * -12f
        drawPaperAt(u(252f, 150f + driftDesign), 22f * sx, 15f * sy, 12f, inkSoft)

        // a quill nib resting by the laptop
        drawQuill(u(324f, 164f), 15f * sx, inkBright)
    }
}

private fun DrawScope.drawSparkleAt(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawPath(sparklePath(center.x, center.y, radius), color = color.copy(alpha = alpha))
}

private fun DrawScope.drawPaperAt(center: Offset, width: Float, height: Float, rotationDeg: Float, color: Color) {
    val canvas = this.canvas
    canvas.save()
    canvas.rotate(rotationDeg, center.x, center.y)
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - width / 2f, center.y - height / 2f),
        size = Size(width, height),
        cornerRadius = CornerRadius(1.8f)
    )
    canvas.restore()
}

private fun DrawScope.drawQuill(base: Offset, length: Float, color: Color) {
    drawLine(color, base, Offset(base.x - length * 0.7f, base.y - length * 0.7f), strokeWidth = 2.6f)
    drawPath(
        sparklePath(base.x - length * 0.7f, base.y - length * 0.7f, length * 0.34f, 0.3f),
        color = color
    )
}
