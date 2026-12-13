package com.novelune.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors

/**
 * Playful morphing shape: a 4-point star growing out of a circle.
 * [progress] 0 = full circle, 1 = sharp 4-point star. Flat, Canvas-drawn
 * (no third-party shape library), so it renders identically on every device.
 */
@Composable
fun MorphOrb(
    progress: Float,
    modifier: Modifier = Modifier,
    orbSize: Dp = 56.dp,
    color: Color = NoveluneColors.Primary
) {
    val clamped = progress.coerceIn(0f, 1f)
    // inner radius interpolates circle..star
    val innerRatio = 1f - 0.62f * clamped

    Canvas(modifier = modifier.size(orbSize)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outer = this.size.minDimension * 0.46f
        val path = Path()
        val total = 8 // 4 outer + 4 inner vertices
        for (i in 0 until total) {
            val angle = (i.toFloat() / total.toFloat()) * 2f * (Math.PI.toFloat()) - (Math.PI.toFloat() / 2f)
            val isOuter = i % 2 == 0
            val radius = if (isOuter) outer else outer * innerRatio
            val x = cx + kotlin.math.cos(angle) * radius
            val y = cy + kotlin.math.sin(angle) * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color)
    }
}
