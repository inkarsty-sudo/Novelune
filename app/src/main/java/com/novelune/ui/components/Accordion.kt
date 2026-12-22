package com.novelune.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes

/**
 * Accordion card: header row + content that size-animates via animateContentSize,
 * with a rotating chevron.
 */
@Composable
fun AccordionSection(
    title: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        label = "chevron"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(NoveluneShapes.large)
            .background(NoveluneColors.SurfaceContainer)
            .border(1.dp, NoveluneColors.OutlineVariant, NoveluneShapes.large)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = title) { expanded = !expanded }
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(Modifier.width(16.dp))
            if (subtitle == null) {
                Text(
                    text = title,
                    style = NoveluneTypography.titleMedium,
                    color = NoveluneColors.OnBackground,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = NoveluneTypography.titleMedium,
                        color = NoveluneColors.OnBackground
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
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = NoveluneColors.TextSecondary,
                modifier = Modifier.rotate(rotation)
            )
        }
        Box(modifier = Modifier.fillMaxWidth().animateContentSize()) {
            if (expanded) {
                Column(modifier = Modifier.fillMaxWidth()) { content() }
            }
        }
    }
}
