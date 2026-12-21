package com.novelune.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.illustration.inkShape
import com.novelune.ui.illustration.morphShape
import com.novelune.ui.illustration.reducedMotionEnabled
import com.novelune.ui.theme.ExpressiveMotion
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography

/**
 * One M3 Expressive shape rendered as a tonal badge with optional content inside
 * (pass trailing [content] or omit it for a pure colored shape blob).
 */
@Composable
fun ShapeBadge(
    kind: ExpressiveKind,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    container: Color = NoveluneColors.PrimaryContainer,
    contentColor: Color = NoveluneColors.OnPrimaryContainer,
    onClick: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null
) {
    val shape = remember(kind) { inkShape(kind) }
    val inner: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(container)
                .then(if (onClick != null) Modifier.pressClickable(onClickLabel = "Badge", onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (content != null) {
                Box(contentAlignment = Alignment.Center) { content() }
            }
        }
    }
    if (onClick != null) {
        Box(
            modifier = modifier.sizeIn(
                minWidth = if (size < 44.dp) 44.dp else size,
                minHeight = if (size < 44.dp) 44.dp else size
            ),
            contentAlignment = Alignment.Center
        ) { inner() }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { inner() }
    }
}

/**
 * Morphs its shape from [baseKind] (when [selected] is false) to [selectedKind]
 * (when [selected] is true) using a non-bouncy spring, with color crossfade and
 * a soft settle rotation. `Modifier.clip` and `background` share the outline.
 */
@Composable
fun MorphingShapeBadge(
    selected: Boolean,
    selectedKind: ExpressiveKind,
    modifier: Modifier = Modifier,
    baseKind: ExpressiveKind = ExpressiveKind.Squircle,
    size: Dp = 52.dp,
    container: Color = NoveluneColors.SurfaceContainerHigh,
    selectedContainer: Color = NoveluneColors.PrimaryContainer,
    contentColor: Color = NoveluneColors.TextSecondary,
    selectedContentColor: Color = NoveluneColors.OnPrimaryContainer,
    onClick: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null
) {
    val reduceMotion = reducedMotionEnabled()
    val morph by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.spatial(damping = 0.92f, stiffness = 420f),
        label = "morph-badge-shape"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) selectedContainer else container,
        animationSpec = MotionTokens.ease(220),
        label = "morph-badge-bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedContentColor else contentColor,
        animationSpec = MotionTokens.ease(220),
        label = "morph-badge-fg"
    )
    val shape = morphShape(baseKind, selectedKind, morph, rotationDeg = (1f - morph) * -14f)

    val inner: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(bg)
                .then(if (onClick != null) Modifier.pressClickable(onClickLabel = "Toggle badge", onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (content != null) {
                Box(contentAlignment = Alignment.Center) { content() }
            }
        }
    }
    if (onClick != null) {
        Box(
            modifier = modifier.sizeIn(minWidth = if (size < 44.dp) 44.dp else size, minHeight = if (size < 44.dp) 44.dp else size),
            contentAlignment = Alignment.Center
        ) { inner() }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { inner() }
    }
}

/**
 * Badge that blooms into [pressedKind] while pressed and settles back to [restKind]
 * on release — M3 Expressive shape-morph feedback on touch.
 */
@Composable
fun PressMorphBadge(
    restKind: ExpressiveKind,
    pressedKind: ExpressiveKind,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    container: Color = NoveluneColors.Primary,
    contentColor: Color = NoveluneColors.OnPrimary,
    onClickLabel: String = "Action",
    onClick: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = reducedMotionEnabled()
    val morph by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.spatial(damping = 0.92f, stiffness = 520f),
        label = "press-morph-shape"
    )
    val shape = morphShape(restKind, pressedKind, morph)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(container)
                .then(
                    if (onClick != null)
                        Modifier.pressClickable(
                            onClickLabel = onClickLabel,
                            interactionSource = interactionSource,
                            onClick = onClick
                        )
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (content != null) {
                Box(contentAlignment = Alignment.Center) { content() }
            }
        }
    }
}

/**
 * M3 Expressive floating pill toolbar: a capsule surface holding icon actions.
 * Caller places [ToolbarAction] items inside (or its own RowScope children).
 */
@Composable
fun ExpressivePillToolbar(
    modifier: Modifier = Modifier,
    container: Color = NoveluneColors.Surface,
    content: @Composable RowScope.() -> Unit
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = content
        )
    }
}

/** Action button inside an [ExpressivePillToolbar] — its pill background morphs into a soft square when active. */
@Composable
fun ToolbarAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true
) {
    val m by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = ExpressiveMotion.spatial(damping = 0.92f, stiffness = 560f),
        label = "toolbar-active-shape"
    )
    val bg by animateColorAsState(
        targetValue = if (active) NoveluneColors.Primary else Color.Transparent,
        animationSpec = MotionTokens.ease(180),
        label = "toolbar-bg"
    )
    val shape = morphShape(ExpressiveKind.Circle, ExpressiveKind.SoftSquare, m)
    val tint = when {
        !enabled -> NoveluneColors.TextDim
        active -> NoveluneColors.OnPrimary
        else -> NoveluneColors.OnSurface
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(shape)
            .background(bg)
            .pressClickable(onClickLabel = label, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
    }
}

/** General morphing toolbar slot (for letters or custom canvas icons). */
@Composable
fun ToolbarItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val m by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = ExpressiveMotion.spatial(damping = 0.92f, stiffness = 560f),
        label = "toolbar-item-shape"
    )
    val bg by animateColorAsState(
        targetValue = if (active) NoveluneColors.Primary else Color.Transparent,
        animationSpec = MotionTokens.ease(180),
        label = "toolbar-item-bg"
    )
    val shape = morphShape(ExpressiveKind.Circle, ExpressiveKind.SoftSquare, m)
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(shape)
            .background(bg)
            .pressClickable(onClickLabel = label, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

/** One option in a [SegmentedPillGroup]. */
data class SegmentOption<T>(val value: T, val label: String)

/**
 * M3 Expressive segmented pill group — one capsule track with ONE spring-driven
 * selected pill gliding behind the active segment and a check icon on the selection.
 */
@Composable
fun <T> SegmentedPillGroup(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
    showCheck: Boolean = true
) {
    if (options.isEmpty()) return
    val selIdx = options.indexOfFirst { it.value == selected }.let { if (it < 0) 0 else it }
    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(percent = 50))
            .background(NoveluneColors.SurfaceContainerHigh)
    ) {
        val innerW = (maxWidth - 8.dp).coerceAtLeast(0.dp)
        val slotW = innerW / options.size
        val indicatorX by animateDpAsState(
            targetValue = slotW * selIdx.toFloat(),
            animationSpec = ExpressiveMotion.spatial(damping = 0.92f, stiffness = 520f),
            label = "segmented-pill-x"
        )

        // Indicator layer
        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            Box(
                modifier = Modifier
                    .offset(x = indicatorX, y = 0.dp)
                    .width(slotW)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(percent = 50))
                    .background(NoveluneColors.Primary)
            )
        }

        // Segments
        Row(modifier = Modifier.fillMaxSize().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            options.forEach { opt ->
                val isSel = opt.value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(percent = 50))
                        .pressClickable(onClickLabel = opt.label) { onSelect(opt.value) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (showCheck && isSel) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = NoveluneColors.OnPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = opt.label,
                            style = NoveluneTypography.labelLarge,
                            color = if (isSel) NoveluneColors.OnPrimary else NoveluneColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
