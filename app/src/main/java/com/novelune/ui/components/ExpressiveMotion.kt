package com.novelune.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.illustration.reducedMotionEnabled
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import kotlinx.coroutines.delay

/**
 * Soft, slowly drifting aurora glow — two low-alpha radial fields that breathe
 * across the top of a screen. Purely decorative: draws nothing when the system
 * asks for reduced motion.
 */
@Composable
fun AuroraBackdrop(
    modifier: Modifier = Modifier,
    tint: Color = NoveluneColors.Primary,
    accent: Color = NoveluneColors.Tertiary,
    strength: Float = 0.15f
) {
    val reduce = reducedMotionEnabled()
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora-phase"
    )
    val drift = if (reduce) 0.5f else phase

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val radiusA = w * 0.66f
        val centerA = Offset(w * (0.16f + 0.18f * drift), h * (0.08f + 0.10f * drift))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = strength), Color.Transparent),
                center = centerA,
                radius = radiusA
            ),
            radius = radiusA,
            center = centerA
        )

        val radiusB = w * 0.50f
        val centerB = Offset(w * (0.94f - 0.16f * drift), h * (0.34f - 0.12f * drift))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = strength * 0.62f), Color.Transparent),
                center = centerB,
                radius = radiusB
            ),
            radius = radiusB,
            center = centerB
        )

        val radiusC = w * 0.34f
        val centerC = Offset(w * (0.52f + 0.10f * (1f - drift)), h * (0.72f - 0.08f * drift))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = strength * 0.42f), Color.Transparent),
                center = centerC,
                radius = radiusC
            ),
            radius = radiusC,
            center = centerC
        )
    }
}

/**
 * Rise-and-settle entrance for content blocks, staggered by [index]. Items are
 * composed immediately (no layout thrash) and simply fade/rise/scale into place.
 */
@Composable
fun StaggeredReveal(
    index: Int,
    modifier: Modifier = Modifier,
    stepMillis: Int = 55,
    maxDelayMillis: Int = 420,
    rise: Dp = 20.dp,
    content: @Composable () -> Unit
) {
    val reduce = reducedMotionEnabled()
    var shown by remember { mutableStateOf(reduce) }
    LaunchedEffect(index) {
        if (!shown) {
            delay((index * stepMillis).coerceAtMost(maxDelayMillis).toLong())
            shown = true
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = MotionTokens.enter(MotionTokens.LONG),
        label = "reveal"
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * rise.toPx()
            val s = 0.96f + 0.04f * progress
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/**
 * A single diagonal light sweep, used to celebrate filled progress (daily goal,
 * book targets). Runs once when [active] flips true; nothing under reduced motion.
 */
@Composable
fun SheenSweep(
    active: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    durationMillis: Int = 1500
) {
    val reduce = reducedMotionEnabled()
    val progress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis, easing = LinearEasing),
        label = "sheen"
    )
    if (reduce || (!active && progress == 0f)) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val band = w * 0.42f
        val x = -band + (w + band * 2f) * progress
        val left = x - band * 0.5f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, color.copy(alpha = 0.5f), Color.Transparent),
                start = Offset(left, 0f),
                end = Offset(left + band, h)
            ),
            topLeft = Offset(left, 0f),
            size = Size(band, h)
        )
    }
}

/**
 * Expanding, fading halo drawn behind the write button — a quiet "this is live"
 * pulse. Keeps the layout footprint at the [size] passed in; the ring grows past
 * it and fades out.
 */
@Composable
fun PulseHalo(
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.Primary,
    size: Dp = 58.dp,
    periodMillis: Int = 2600
) {
    if (reducedMotionEnabled()) return
    val transition = rememberInfiniteTransition(label = "halo")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(periodMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo-phase"
    )
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        drawCircle(
            color = color.copy(alpha = (1f - t) * 0.28f),
            radius = r * (0.9f + 0.42f * t)
        )
    }
}
