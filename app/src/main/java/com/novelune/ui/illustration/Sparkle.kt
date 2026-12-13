package com.novelune.ui.illustration

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors

/**
 * A hand-crafted 4-point sparkle star (concave sides, flat).
 * Used across the whole app as the motif signature.
 */
fun sparklePath(centerX: Float, centerY: Float, radius: Float, concavity: Float = 0.14f): Path {
    val path = Path()
    path.moveTo(centerX, centerY - radius)
    path.quadraticTo(centerX + radius * concavity, centerY - radius * concavity, centerX + radius, centerY)
    path.quadraticTo(centerX + radius * concavity, centerY + radius * concavity, centerX, centerY + radius)
    path.quadraticTo(centerX - radius * concavity, centerY + radius * concavity, centerX - radius, centerY)
    path.quadraticTo(centerX - radius * concavity, centerY - radius * concavity, centerX, centerY - radius)
    path.close()
    return path
}

/**
 * A twinkling sparkle: gently scales 0.7–1.15 and rotates ±7° forever.
 * Respects reduced-motion (static when enabled).
 */
@Composable
fun TwinkleSparkle(
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.IllTeal5,
    size: Dp = 10.dp,
    phase: Float = 0f,
    durationMillis: Int = 2200
) {
    val reduceMotion = reducedMotionEnabled()
    val transition = rememberInfiniteTransition(label = "sparkle")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, delayMillis = (phase * durationMillis).toInt()),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle"
    )
    val scale = if (reduceMotion) 1f else 0.72f + 0.42f * progress
    val rotation = if (reduceMotion) 0f else (progress - 0.5f) * 14f

    Canvas(
        modifier = modifier
            .size(size)
            .scale(scale)
            .rotate(rotation)
    ) {
        drawPath(
            path = sparklePath(this.size.width / 2f, this.size.height / 2f, this.size.minDimension / 2.2f),
            color = color
        )
    }
}

/** Returns true when the user reduced motion in system settings. */
@Composable
fun reducedMotionEnabled(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, "animator_duration_scale", 1.0f) < 0.001f
    }
}
