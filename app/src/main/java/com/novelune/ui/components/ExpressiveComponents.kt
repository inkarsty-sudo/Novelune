package com.novelune.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.novelune.ui.illustration.sparklePath
import com.novelune.ui.illustration.reducedMotionEnabled
import com.novelune.ui.theme.NoveluneColors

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
    val reduceMotion = reducedMotionEnabled()
    if (reduceMotion || (!active && progress == 0f)) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        particles.forEach { p ->
            val localT = (progress - p.delay).coerceIn(0f, 1f)
            if (localT <= 0f) return@forEach
            val eased = 1f - (1f - localT) * (1f - localT)
            val radius = p.distance * eased * (w.coerceAtMost(h) / 90f)
            val x = c.x + kotlin.math.cos(p.angle) * radius
            val y = c.y + kotlin.math.sin(p.angle) * radius * 0.62f - (1f - localT) * 18f * (w / 200f)
            val alpha = (1f - localT).coerceAtLeast(0.12f)
            drawPath(
                sparklePath(x, y, p.size * (1f - localT * 0.55f) * (w.coerceAtMost(h) / 90f)),
                color = (if (p.spin < 0) color else com.novelune.ui.theme.NoveluneColors.WarmGlow).copy(alpha = alpha)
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
