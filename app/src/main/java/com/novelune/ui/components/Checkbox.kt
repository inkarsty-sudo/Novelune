package com.novelune.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes

/**
 * Flat multi-select checkbox: a 28dp rounded-square that spring-morphs
 * from a quiet outline to a filled check. Flat, no elevation.
 */
@Composable
fun FlatCheckbox(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    container: Color = NoveluneColors.Primary,
    contentColor: Color = NoveluneColors.OnPrimary,
    borderColor: Color = NoveluneColors.Outline
) {
    val scale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "check"
    )
    val containerColor = if (checked) container else Color.Transparent
    val borderColor = if (checked) container else borderColor

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(NoveluneShapes.small)
            .background(containerColor)
            .border(2.dp, borderColor, NoveluneShapes.small)
            .clickable(onClickLabel = if (checked) "Deselect" else "Select") { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(size * 0.62f)
            )
        }
    }
}
