package com.novelune.ui.illustration

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberInfiniteTransition
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors
import androidx.compose.foundation.layout.height

/**
 * An undulating sine divider line. Loops gently (phase scrolls forever).
 */
@Composable
fun WavyDivider(
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.Primary,
    height: Dp = 18.dp,
    amplitude: Float = 0.42f,
    periods: Float = 3f,
    strokeWidth: Dp = 3.dp,
    phaseShift: Float = 0f
) {
    val reduceMotion = reducedMotionEnabled()
    val transition = rememberInfiniteTransition(label = "wavy")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2800, delayMillis = 0, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val effectivePhase = if (reduceMotion) 0f else phase + phaseShift

    Canvas(modifier = modifier.height(height)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path()
        val midY = h / 2f
        val wave = amplitude * h
        val points = 64
        path.moveTo(0f, midY)
        for (i in 0..points) {
            val x = (i.toFloat() / points.toFloat()) * w
            val t = (i.toFloat() / points.toFloat()) * periods * 2f * Math.PI.toFloat() + effectivePhase * 2f * Math.PI.toFloat()
            val y = midY + (kotlin.math.sin(Math.toDouble(t)) * wave).toFloat()
            path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        )
    }
}

/** Double-line wavy divider (for the welcome screen accent). */
@Composable
fun DoubleWavyAccent(
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.IllTeal3,
    height: Dp = 18.dp
) {
    WavyDivider(modifier = modifier.height(height), color = color, periods = 2.5f)
}
