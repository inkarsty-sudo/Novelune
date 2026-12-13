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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import com.novelune.ui.theme.NoveluneColors

/**
 * Hand-crafted flat illustration: a bookshelf with a trailing plant,
 * a quill in an ink pot, and twinkling sparkles. On dark background.
 */
@Composable
fun BookshelfScene(
    modifier: Modifier = Modifier,
    designWidth: Float = 420f,
    designHeight: Float = 210f,
    reduceMotion: Boolean = reducedMotionEnabled()
) {
    val sway = rememberInfiniteTransition(label = "sway")
    val swayProgress by sway.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(4200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )

    val plantRotation = if (reduceMotion) 0f else swayProgress * 1.8f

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

        // shelves
        drawRoundRect(inkLow, u(20f, 128f), Size(38f * sx, 7f * sy), CornerRadius(3.5f * sx))
        drawRoundRect(inkLow, u(20f, 168f), Size(38f * sx, 7f * sy), CornerRadius(3.5f * sx))
        drawRoundRect(inkLow, u(22f, 200f), Size(376f * sx, 9f * sy), CornerRadius(4f * sx))
        // left shelf body (books)
        drawRoundRect(inkLow, u(20f, 20f), Size(6f * sx, 185f * sy), CornerRadius(3f * sx))
        drawRoundRect(inkLow, u(394f, 20f), Size(6f * sx, 185f * sy), CornerRadius(3f * sx))

        // books on lower shelf (flat spines of varying heights)
        val books = listOf(
            Triple(42f, 100f, 18f), // x, top, height
            Triple(66f, 108f, 12f),
            Triple(85f, 92f, 26f),
            Triple(115f, 104f, 16f),
            Triple(138f, 118f, 8f)
        )
        val spineColors = listOf(ink, inkLow, inkHigh, inkSoft, ink)
        books.forEachIndexed { i, (x, top, height) ->
            drawRoundRect(spineColors[i % spineColors.size], u(x, top), Size(16f * sx, height * sy), CornerRadius(3f * sx))
        }
        // books on upper shelf
        drawRoundRect(inkSoft, u(42f, 44f), Size(17f * sx, 82f * sy), CornerRadius(3f * sx))
        drawRoundRect(ink, u(67f, 62f), Size(15f * sx, 64f * sy), CornerRadius(3f * sx))
        drawRoundRect(inkHigh, u(90f, 56f), Size(17f * sx, 70f * sy), CornerRadius(3f * sx))

        // trailing plant (vase) on the top shelf, right side
        drawRoundRect(ink, u(262f, 92f), Size(42f * sx, 12f * sy), CornerRadius(4f * sx))
        drawRoundRect(inkLow, u(258f, 104f), Size(50f * sx, 8f * sy), CornerRadius(4f * sx))
        // pot
        drawPath(
            Path().apply {
                moveTo(262f * sx, 96f * sy)
                lineTo(300f * sx, 96f * sy)
                lineTo(296f * sx, 110f * sy)
                lineTo(266f * sx, 110f * sy)
                close()
            },
            color = inkHigh
        )
        // plant stem + leaves with sway applied via rotation on the canvas point
        val plantCenter = u(281f, 96f)
        drawPlant(plantCenter, plantRotation, sx, sy, ink, inkLow, inkHigh)

        // quill + ink pot on the lower shelf right
        drawRoundRect(inkLow, u(344f, 148f), Size(28f * sx, 20f * sy), CornerRadius(5f * sx))
        drawRoundRect(dark, u(349f, 154f), Size(18f * sx, 6f * sy), CornerRadius(3f * sx))
        // flat quill leaning over the pot
        drawLine(inkBright, u(356f, 152f), u(384f, 96f), strokeWidth = 3.4f * sx)
        drawPath(
            sparklePath(384f * sx, 96f * sy, 9f * sx, 0.34f),
            color = inkBright
        )

        // sparkles
        drawSparkleAt(u(40f, 32f), 6f * sx, inkBright, 0.9f)
        drawSparkleAt(u(152f, 38f), 5f * sx, inkSoft, 0.7f)
        drawSparkleAt(u(332f, 30f), 7f * sx, inkBright, 0.8f)
        drawSparkleAt(u(408f, 52f), 5f * sx, inkHigh, 0.7f)
    }
}

private fun DrawScope.drawPlant(
    base: Offset,
    rotationDeg: Float,
    sx: Float,
    sy: Float,
    ink: Color,
    inkLow: Color,
    inkHigh: Color
) {
    // all leaf tips measured from the pot lip, rotated by `rotationDeg` degrees
    val rad = Math.toRadians(rotationDeg.toDouble())
    val cos = Math.cos(rad).toFloat()
    val sin = Math.sin(rad).toFloat()

    fun rot(dx: Float, dy: Float): Offset = Offset(
        base.x + dx * sx * cos - dy * sy * sin,
        base.y + dx * sx * sin + dy * sy * cos
    )

    // main stem
    drawLine(inkLow, base, rot(0f, -38f), strokeWidth = 4.4f * sx)
    // leaves down the stem (two sides) - flat petals
    val leafTips = listOf(
        Triple(-24f, -30f, ink),
        Triple(-26f, -16f, ink),
        Triple(22f, -30f, inkHigh),
        Triple(24f, -14f, inkHigh)
    )
    leafTips.forEach { (dx, dy, leafColor) ->
        val tip = rot(dx, dy)
        val root = rot(dx / 3f, dy / 2f)
        drawLeaf(root, tip, inkLow, ink)
    }
}

private fun DrawScope.drawLeaf(root: Offset, tip: Offset, stemColor: Color, leafColor: Color) {
    val dx = tip.x - root.x
    val dy = tip.y - root.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy).let { if (it == 0f) 1f else it }
    val nx = -dy / len
    val ny = dx / len
    val width = 8.5f
    val path = Path().apply {
        moveTo(root.x, root.y)
        lineTo(tip.x + nx * width, tip.y + ny * width)
        lineTo(tip.x - nx * width, tip.y - ny * width)
        close()
    }
    drawPath(path, color = leafColor)
}

private fun DrawScope.drawSparkleAt(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawPath(sparklePath(center.x, center.y, radius), color = color.copy(alpha = alpha))
}
