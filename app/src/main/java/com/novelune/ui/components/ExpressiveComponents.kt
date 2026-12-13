package com.novelune.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberInfiniteTransition
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.illustration.reducedMotionEnabled
import com.novelune.ui.illustration.sparklePath
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors

/**
 * Wavy, spring-driven progress bar — the expressive-progress signature.
 * Determinate mode; reads as a living wave rather than a flat bar.
 */
@Composable
fun WavyProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = NoveluneColors.SurfaceContainerHigh,
    waveColor: Color = NoveluneColors.Primary,
    height: Dp = 6.dp,
    periods: Float = 6f
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = MotionTokens.Standard,
        label = "wavy-progress"
    )
    val reduceMotion = reducedMotionEnabled()
    val transition = rememberInfiniteTransition(label = "wave-phase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "phase"
    )
    val effectivePhase = if (reduceMotion) 0f else phase

    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height
        val trackH = height.toPx()

        // track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, (h - trackH) / 2f),
            size = Size(w, trackH),
            cornerRadius = CornerRadius(trackH / 2f)
        )

        // the wave (clamped to progress + a little breathing room)
        val effectiveProgress = animated
        val waveWidth = w * effectiveProgress
        if (waveWidth > 4f) {
            val path = Path()
            path.moveTo(0f, h / 2f)
            val points = 48
            for (i in 0..points) {
                val t = i.toFloat() / points.toFloat()
                val x = t * waveWidth
                val sine = kotlin.math.sin((t * periods * Math.PI * 2 + effectivePhase * Math.PI * 2).toDouble()).toFloat()
                val y = h / 2f + sine * trackH * 0.95f
                path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = waveColor,
                style = Stroke(width = trackH * 0.72f, cap = StrokeCap.Round)
            )
            // end cap (rounded head of the wave)
            drawCircle(
                color = waveColor,
                center = Offset(waveWidth, h / 2f + kotlin.math.sin((effectivePhase * Math.PI * 2 + periods * Math.PI * 2).toDouble()).toFloat() * trackH * 0.95f),
                radius = trackH * 0.36f
            )
        }
    }
}

/** Tiny twinkling-sparkle loading indicator — on-brand alternative to a spinner. */
@Composable
fun SparkleLoader(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    color: Color = NoveluneColors.Primary
) {
    val reduceMotion = reducedMotionEnabled()
    val transition = rememberInfiniteTransition(label = "loader")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = androidx.compose.animation.core.LinearEasing)),
        label = "spin"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val c = Offset(w / 2f, w / 2f)
        val radius = w * 0.34f
        val count = 5
        for (i in 0 until count) {
            val angle = -90f + i * (360f / count) + (if (reduceMotion) 0f else spin * 360f)
            val rad = Math.toRadians(angle.toDouble())
            val center = Offset(
                c.x + Math.cos(rad).toFloat() * radius,
                c.y + Math.sin(rad).toFloat() * radius
            )
            val twinkle = if (reduceMotion) 1f else (0.55f + 0.45f * kotlin.math.sin(Math.toDouble(spin * Math.PI * 2 + i * 1.35f)).toFloat())
            drawPath(
                path = sparklePath(center.x, center.y, w * 0.09f * twinkle),
                color = color.copy(alpha = 0.5f + 0.5f * twinkle)
            )
        }
        drawCircle(color = color, radius = w * 0.06f * (if (reduceMotion) 1f else 0.7f + 0.3f * kotlin.math.sin(Math.toDouble(spin * Math.PI * 2)).toFloat()), center = c)
    }
}

/**
 * Flat confetti burst: teal sparkles/stars scatter out of center once.
 * Activate via [active]; caller should flip active false after ~900ms.
 */
@Composable
fun ConfettiBurst(
    active: Boolean,
    modifier: Modifier = Modifier,
    seed: Int = 7,
    color: Color = NoveluneColors.Primary
) {
    val rng = remember(seed) { kotlin.random.Random(seed) }
    val particles = remember(seed) {
        List(22) { i ->
            ConfettiParticle(
                angle = (i.toFloat() / 22f) * 2f * Math.PI.toFloat() + rng.nextFloat() * 0.6f,
                distance = 26f + rng.nextFloat() * 74f,
                size = 3f + rng.nextFloat() * 6f,
                spin = rng.nextFloat() * 180f - 90f,
                delay = rng.nextFloat() * 0.25f
            )
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(900, delayMillis = 0, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "confetti"
    )
    if (!active && progress == 0f) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        particles.forEach { p ->
            val localT = (progress - p.delay).coerceIn(0f, 1f)
            if (localT <= 0f) return@forEach
            val eased = 1f - (1f - localT) * (1f - localT)
            val radius = p.distance * eased * (w.coerceAtMost(h) / 90f)
            val x = c.x + Math.cos(p.angle) * radius
            val y = c.y + Math.sin(p.angle) * radius * 0.62f - (1f - localT) * 18f * (w / 200f)
            val alpha = (1f - localT).coerceAtLeast(0.12f)
            drawPath(
                sparklePath(x, y, p.size * (1f - localT * 0.55f)),
                color = color.copy(alpha = alpha)
            )
        }
    }
}

private data class ConfettiParticle(
    val angle: Float,
    val distance: Float,
    val size: Float,
    val spin: Float,
    val delay: Float
)
