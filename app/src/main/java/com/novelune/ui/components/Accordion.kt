package com.novelune.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography

/**
 * Borderless tonal accordion card with size-spring content reveal and rotating chevron.
 */
@Composable
fun AccordionSection(
    title: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    subtitle: String? = null,
    shapeKind: ExpressiveKind? = null,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MotionTokens.spatial(damping = 0.92f, stiffness = 480f),
        label = "chevron"
    )
    val shape = NoveluneShapes.large

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NoveluneColors.SurfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = title) { expanded = !expanded }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (shapeKind != null) {
                MorphingShapeBadge(
                    selected = expanded,
                    selectedKind = shapeKind,
                    baseKind = ExpressiveKind.Circle,
                    size = 38.dp,
                    container = NoveluneColors.SurfaceContainerHighest,
                    selectedContainer = NoveluneColors.PrimaryContainer,
                    content = icon
                )
            } else {
                Box(modifier = Modifier.sizeIn(minWidth = 24.dp, minHeight = 24.dp), contentAlignment = Alignment.Center) {
                    icon()
                }
            }
            Spacer(Modifier.width(14.dp))
            if (subtitle == null) {
                Text(
                    text = title,
                    style = NoveluneTypography.titleMedium,
                    color = NoveluneColors.OnSurface,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = NoveluneTypography.titleMedium,
                        color = NoveluneColors.OnSurface
                    )
                    Text(
                        text = subtitle,
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextSecondary,
                        modifier = Modifier.padding(top = 2.dp),
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = NoveluneColors.TextSecondary,
                modifier = Modifier.rotate(rotation)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = MotionTokens.spatial<IntSize>(damping = 0.9f, stiffness = 420f)
                )
        ) {
            if (expanded) {
                Column(modifier = Modifier.fillMaxWidth()) { content() }
            }
        }
    }
}
