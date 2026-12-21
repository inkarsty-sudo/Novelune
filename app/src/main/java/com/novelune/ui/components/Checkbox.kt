package com.novelune.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.illustration.morphShape
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors

/**
 * Multi-select checkbox — rounded square with an animated check stroke that draws
 * itself along its path, backed by a generous >=40dp touch target.
 */
@Composable
fun FlatCheckbox(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    container: Color = NoveluneColors.Primary,
    contentColor: Color = NoveluneColors.OnPrimary,
    borderColor: Color = NoveluneColors.Outline
) {
    val touch = if (size < 40.dp) 40.dp else size
    val bg by animateColorAsState(
        targetValue = if (checked) container else Color.Transparent,
        animationSpec = MotionTokens.ease(160),
        label = "cb-bg"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = MotionTokens.spatial(damping = 0.92f, stiffness = 600f),
        label = "cb-stroke"
    )
    val pop by animateFloatAsState(
        targetValue = if (checked) 1f else 0.94f,
        animationSpec = MotionTokens.spatial(damping = 0.92f, stiffness = 620f),
        label = "cb-pop"
    )
    val shape = morphShape(ExpressiveKind.Squircle, ExpressiveKind.Cookie4, checkProgress.coerceIn(0f, 1f))
    val cornerColor = if (checked) container else borderColor

    Box(
        modifier = modifier
            .size(touch)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onClickLabel = if (checked) "Deselect" else "Select",
                role = Role.Checkbox
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pop
                    scaleY = pop
                }
                .clip(shape)
                .background(bg)
                .border(2.dp, cornerColor, shape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size * 0.62f)) {
                val bw = this.size.width
                val bh = this.size.height
                val p0 = Offset(bw * 0.16f, bh * 0.52f)
                val p1 = Offset(bw * 0.42f, bh * 0.78f)
                val p2 = Offset(bw * 0.85f, bh * 0.24f)
                val seg1 = 0.42f
                val shown = checkProgress.coerceIn(0f, 1f)
                if (shown > 0.01f) {
                    val path = Path()
                    path.moveTo(p0.x, p0.y)
                    if (shown <= seg1) {
                        val f = shown / seg1
                        path.lineTo(p0.x + (p1.x - p0.x) * f, p0.y + (p1.y - p0.y) * f)
                    } else {
                        path.lineTo(p1.x, p1.y)
                        val f = (shown - seg1) / (1f - seg1)
                        path.lineTo(p1.x + (p2.x - p1.x) * f, p1.y + (p2.y - p1.y) * f)
                    }
                    drawPath(
                        path = path,
                        color = contentColor,
                        style = Stroke(
                            width = bw * 0.24f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}
