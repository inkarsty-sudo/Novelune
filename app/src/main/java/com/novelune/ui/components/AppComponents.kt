package com.novelune.ui.components

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.domain.model.ChapterStatus
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography

/** Custom pill colors. */
data class PillColors(val container: Color, val content: Color) {
    companion object {
        fun primary() = PillColors(NoveluneColors.Primary, NoveluneColors.OnPrimary)
        fun secondary() = PillColors(NoveluneColors.SurfaceContainerHigh, NoveluneColors.OnPrimaryContainer)
        fun ghost() = PillColors(Color.Transparent, NoveluneColors.Primary)
        fun outlined() = PillColors(Color.Transparent, NoveluneColors.Primary)
        fun danger() = PillColors(Color(0xFF4A2B26), Color(0xFFFF8A7A))
        fun dark() = PillColors(NoveluneColors.SurfaceContainer, NoveluneColors.TextSecondary)
    }
}

enum class PillVariant { Primary, Secondary, Outlined, Ghost, Danger }

/** Full-pill button — the app's single button primitive. Flat, no elevation. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PillVariant = PillVariant.Primary,
    height: Dp = 52.dp,
    colors: PillColors = PillColors.primary(),
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(height)
    val container = when (variant) {
        PillVariant.Outlined, PillVariant.Ghost -> Color.Transparent
        else -> colors.container
    }
    val content = when (variant) {
        PillVariant.Danger -> Color(0xFFFF8A7A)
        else -> colors.content
    }
    val borderModifier = if (variant == PillVariant.Outlined) {
        Modifier.border(1.5.dp, colors.content, shape)
    } else Modifier

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(container)
            .then(borderModifier)
            .clickable(onClickLabel = text, enabled = enabled) { onClick() }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = text,
                style = NoveluneTypography.labelLarge,
                color = content,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Circular 48dp icon pill. */
@Composable
fun IconPill(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: PillColors = PillColors.secondary(),
    size: Dp = 48.dp,
    shape: Shape = CircleShape,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(colors.container)
            .clickable(onClickLabel = contentDescription) { onClick() },
        contentAlignment = Alignment.Center
    ) { icon() }
}

/** Tiny icon-less pill chip used in filters / selections. */
@Composable
fun PillChip(
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    colors: PillColors = if (selected) PillColors.primary() else PillColors.secondary()
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.container)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = label) { onClick() } else Modifier)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = NoveluneTypography.labelMedium, color = colors.content)
    }
}

/** Flat squircle surface card with a hairline border. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    background: Color = NoveluneColors.SurfaceContainer,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = com.novelune.ui.illustration.SquircleShapeInstance
    val clickModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClickLabel = "card") { onClick() }
    } else {
        modifier.clip(shape)
    }
    Box(
        modifier = clickModifier
            .background(background, shape)
            .border(1.dp, NoveluneColors.OutlineVariant, shape)
    ) {
        content()
    }
}

/** Chapter status chip — Draft / Revision / Done with flat accent colors. */
@Composable
fun StatusChip(
    status: ChapterStatus,
    modifier: Modifier = Modifier
) {
    val (container, content) = when (status) {
        ChapterStatus.Draft -> NoveluneColors.SurfaceContainerHigh to NoveluneColors.TextSecondary
        ChapterStatus.Revision -> Color(0xFF1C4A4F) to NoveluneColors.Tertiary
        ChapterStatus.Done -> NoveluneColors.PrimaryContainer to NoveluneColors.OnPrimaryContainer
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .background(container)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(status.displayName, style = NoveluneTypography.labelMedium, color = content)
    }
}

/** Small uppercase section label (Nunito SemiBold, 12sp). */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.TextSecondary
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = NoveluneTypography.labelMedium.copy(letterSpacing = 1.6.sp),
        color = color
    )
}
