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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawscope.withTransform
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.illustration.inkShape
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
                delay = rng.nextFloat() * 0.25f,
                kindIdx = i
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

    val confettiKinds = remember {
        listOf(null, ExpressiveKind.Cookie7, ExpressiveKind.Clover4, null, ExpressiveKind.Triangle, ExpressiveKind.Heart, null, ExpressiveKind.Squircle)
    }
    val outlineShapes = remember {
        confettiKinds.filterNotNull().associateWith { inkShape(it) }
    }
    val densityObj = LocalDensity.current
    val layoutDir = LocalLayoutDirection.current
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
            val r = p.size * (1f - localT * 0.55f) * (w.coerceAtMost(h) / 90f)
            val kind = confettiKinds[p.kindIdx % confettiKinds.size]
            if (kind == null) {
                drawPath(
                    sparklePath(x, y, r),
                    color = (if (p.spin < 0) color else NoveluneColors.WarmGlow).copy(alpha = alpha)
                )
            } else {
                val s = r * 2.6f
                val outline = outlineShapes[kind]?.createOutline(
                    size = Size(s, s),
                    layoutDirection = layoutDir,
                    density = densityObj
                )
                if (outline is Outline.Generic) {
                    withTransform({
                        translate(left = x - s / 2f, top = y - s / 2f)
                    }) {
                        drawPath(
                            path = outline.path,
                            color = (if (p.kindIdx % 3 == 0) NoveluneColors.WarmGlow else if (p.kindIdx % 3 == 1) color else NoveluneColors.Coral).copy(alpha = alpha)
                        )
                    }
                }
            }
        }
    }
}

private data class ConfettiParticle(
    val angle: Float,
    val distance: Float,
    val size: Float,
    val spin: Float,
    val delay: Float,
    val kindIdx: Int
)
