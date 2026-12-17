package com.novelune.ui.illustration

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import kotlin.math.pow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors

/**
 * Material 3 Expressive squircle — a superellipse with corner n=5.
 * Fills the bounding rect; no corner-radius parameter.
 */
class SquircleShape : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val a = w / 2f
        val b = h / 2f
        val n = 5f
        val steps = 72
        val path = Path()
        var first = true
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat() * 2f * Math.PI.toFloat()
            val ct = kotlin.math.cos(t)
            val st = kotlin.math.sin(t)
            val sx = kotlin.math.sign(ct) * kotlin.math.abs(ct).pow(2f / n)
            val sy = kotlin.math.sign(st) * kotlin.math.abs(st).pow(2f / n)
            if (first) {
                path.moveTo(cx + a * sx, cy + b * sy)
                first = false
            } else {
                path.lineTo(cx + a * sx, cy + b * sy)
            }
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Shared instance used by AppCard and similar surfaces. */
val SquircleShapeInstance = SquircleShape()

/**
 * Material 3 Expressive cookie — a circle with a bite taken out of the
 * upper right. Drawn as a single self-contained Path.
 */
class CookieShape : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val r = (minOf(w, h) / 2f - density.run { 2.dp.toPx() }).coerceAtLeast(2f)
        val cx = w / 2f
        val cy = h / 2f

        val midAngle = -Math.PI.toFloat() / 4f      // bite at upper right
        val wedge = 0.62f                  // half-wedge in radians

        fun point(angle: Float, radius: Float) = Offset(
            cx + radius * kotlin.math.cos(angle),
            cy + radius * kotlin.math.sin(angle)
        )

        // rim points around the bite
        val rimLo = midAngle + wedge                       // lower-right rim point
        val rimHi = midAngle - wedge + 2f * Math.PI.toFloat()  // upper-right rim point (long way)

        val path = Path()
        val steps = 96
        for (i in 0..steps) {
            val t = rimLo + (rimHi - rimLo) * (i.toFloat() / steps.toFloat())
            val p = point(t, r)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        // B = upper rim point (end of arc), A = lower rim point (start of arc)
        val B = point(rimHi, r)
        val A = point(rimLo, r)
        path.lineTo(B.x, B.y)
        // scalloped bite from the upper rim back to the lower rim, curving into the cookie
        path.quadraticTo(
            point(midAngle - wedge * 0.55f, r * 0.72f).x,
            point(midAngle - wedge * 0.55f, r * 0.72f).y,
            point(midAngle, r * 0.58f).x,
            point(midAngle, r * 0.58f).y
        )
        path.quadraticTo(
            point(midAngle + wedge * 0.55f, r * 0.72f).x,
            point(midAngle + wedge * 0.55f, r * 0.72f).y,
            A.x,
            A.y
        )
        path.close()
        return Outline.Generic(path)
    }
}

/** Shared cookie instance. */
val CookieShapeInstance = CookieShape()

/**
 * Expressive wave loader: five flat bars bounce in a wave.
 * Static when reduced motion is enabled.
 */
@Composable
fun WaveLoader(
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    color: androidx.compose.ui.graphics.Color = NoveluneColors.Primary,
    barCount: Int = 5,
    height: Dp = 24.dp,
    width: Dp = 64.dp
) {
    val reduceMotion = reducedMotionEnabled()
    val transition = rememberInfiniteTransition(label = "wave")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave-progress"
    )
    val t = if (reduceMotion) 0.5f else progress

    Canvas(modifier = modifier.width(width).height(height)) {
        val gap = size.width / barCount.toFloat()
        val barW = gap * 0.45f
        val maxH = size.height
        for (i in 0 until barCount) {
            val x = gap * (i + 0.5f) - barW / 2f
            val phase = i.toFloat() * 0.55f
            val oscillation = (0.5f + 0.5f * kotlin.math.sin((t + phase) * 2f * Math.PI.toFloat()))
            val barH = maxH * (0.3f + 0.7f * oscillation)
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f)
            )
        }
    }
}
