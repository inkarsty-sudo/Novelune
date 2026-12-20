package com.novelune.ui.illustration

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.novelune.ui.theme.NoveluneColors

/** A 4-point concave sparkle star — used sparingly as the moon-and-ink accent. */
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

/** Twinkling sparkle — gentle scale and rotation loop; static when reduced motion is on. */
@Composable
fun TwinkleSparkle(
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.Primary,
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
    val scale = if (reduceMotion) 1f else 0.76f + 0.32f * progress
    val rotation = if (reduceMotion) 0f else (progress - 0.5f) * 10f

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

/**
 * Returns true when system animator duration scale is 0. Re-checks on resume
 * so toggling the accessibility setting updates immediately on return.
 */
@Composable
fun reducedMotionEnabled(): Boolean {
    val context: Context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    @Suppress("UNUSED_VARIABLE")
    val tick = resumeTick

    return remember(context, lifecycleOwner, tick) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            ) < 0.001f
        } catch (_: Exception) {
            false
        }
    }
}
