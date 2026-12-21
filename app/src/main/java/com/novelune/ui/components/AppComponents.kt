package com.novelune.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.animation.core.snap
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.novelune.domain.model.ChapterStatus
import com.novelune.ui.illustration.reducedMotionEnabled
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.illustration.morphShape
import com.novelune.ui.theme.ExpressiveMotion
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.launch

/** Pill button color pair. */
data class PillColors(val container: Color, val content: Color) {
    companion object {
        fun primary() = PillColors(NoveluneColors.Primary, NoveluneColors.OnPrimary)
        fun secondary() = PillColors(NoveluneColors.SurfaceContainerHigh, NoveluneColors.OnSurface)
        fun ghost() = PillColors(Color.Transparent, NoveluneColors.Primary)
        fun outlined() = PillColors(Color.Transparent, NoveluneColors.Primary)
        fun danger() = PillColors(NoveluneColors.DangerContainer, NoveluneColors.DangerContent)
        fun dark() = PillColors(NoveluneColors.SurfaceContainer, NoveluneColors.TextSecondary)
    }
}

enum class PillVariant { Primary, Secondary, Outlined, Ghost, Danger }

/**
 * Full-pill button — flat, ripple on press, spring press-scale and theme-aware colors
 * that read well in Midnight, AMOLED and Daylight.
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PillVariant = PillVariant.Primary,
    height: Dp = 52.dp,
    colors: PillColors? = null,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(percent = 50)
    val baseContainer = when (variant) {
        PillVariant.Outlined, PillVariant.Ghost -> Color.Transparent
        PillVariant.Secondary -> NoveluneColors.SurfaceContainerHigh
        PillVariant.Danger -> NoveluneColors.DangerContainer
        PillVariant.Primary -> NoveluneColors.Primary
    }
    val baseContent = when (variant) {
        PillVariant.Primary -> NoveluneColors.OnPrimary
        PillVariant.Secondary -> NoveluneColors.OnSurface
        PillVariant.Danger -> NoveluneColors.DangerContent
        PillVariant.Outlined, PillVariant.Ghost -> NoveluneColors.Primary
    }

    val targetContainer = when {
        !enabled -> NoveluneColors.SurfaceContainerHigh
        colors != null -> if (variant == PillVariant.Outlined || variant == PillVariant.Ghost) Color.Transparent else colors.container
        else -> baseContainer
    }
    val targetContent = when {
        !enabled -> NoveluneColors.TextDim
        colors != null -> colors.content
        else -> baseContent
    }
    val container by animateColorAsState(targetContainer, MotionTokens.ease(160), label = "pill-bg")
    val content by animateColorAsState(targetContent, MotionTokens.ease(160), label = "pill-fg")

    val borderModifier = when {
        variant == PillVariant.Outlined -> Modifier.border(1.dp, content.copy(alpha = 0.55f), shape)
        else -> Modifier
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(container)
            .then(borderModifier)
            .pressClickable(onClickLabel = text, enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null && enabled) leadingIcon()
            Text(
                text = text,
                style = NoveluneTypography.labelLarge,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Circular icon button (default 48dp touch target). */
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
            .pressClickable(onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { icon() }
}

/** Filter / selection chip — true pill shape, animates color smoothly, 40dp tall. */
@Composable
fun PillChip(
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    colors: PillColors = if (selected) PillColors.primary() else PillColors.secondary(),
    shapeKind: ExpressiveKind? = null,
    leadingIcon: ImageVector? = null,
    leadingColor: Color? = null
) {
    val bg by animateColorAsState(colors.container, MotionTokens.ease(180), label = "chip-bg")
    val fg by animateColorAsState(colors.content, MotionTokens.ease(180), label = "chip-fg")
    val reduceMotion = reducedMotionEnabled()
    val m by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.spatial(damping = 0.92f, stiffness = 460f),
        label = "chip-shape-m"
    )
    val shape: Shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .then(if (shapeKind != null || leadingIcon != null) Modifier.height(44.dp) else Modifier.height(40.dp))
            .clip(shape)
            .background(bg)
            .then(if (onClick != null) Modifier.pressClickable(onClickLabel = label) { onClick() } else Modifier)
            .padding(horizontal = if (leadingIcon != null || shapeKind != null) 14.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (shapeKind != null) {
                val miniShape: Shape = morphShape(shapeKind, ExpressiveKind.Clover4, m, rotationDeg = m * 12f)
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(miniShape)
                        .background(if (selected) fg else (leadingColor ?: shapeKindDefaultColor(shapeKind)))
                )
                Spacer(Modifier.width(8.dp))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = leadingColor ?: fg,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = NoveluneTypography.labelMedium,
                color = fg,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Vivid accent matching [ExpressiveKind] for small unselected chip glyphs. */
private fun shapeKindDefaultColor(kind: ExpressiveKind): Color = when (kind) {
    ExpressiveKind.Clover4, ExpressiveKind.Flower5 -> com.novelune.ui.illustration.genreShapeColor("Romance")
    ExpressiveKind.Arch -> com.novelune.ui.illustration.genreShapeColor("Fantasy")
    else -> NoveluneColors.Primary
}

/** Flat tonal card (borderless by default; pass [borderColor] for a hairline). */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    background: Color = NoveluneColors.SurfaceContainer,
    shape: Shape = NoveluneShapes.large,
    onClick: (() -> Unit)? = null,
    borderColor: Color? = null,
    content: @Composable () -> Unit
) {
    val clickModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .pressClickable(onClick = onClick)
    } else {
        modifier.clip(shape)
    }
    val borderMod = if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier
    Box(
        modifier = clickModifier
            .background(background, shape)
            .then(borderMod)
    ) {
        content()
    }
}

/** Chapter status chip — Draft / Revision / Done, legible on both light and dark. */
@Composable
fun StatusChip(
    status: ChapterStatus,
    modifier: Modifier = Modifier
) {
    val (containerTarget, contentTarget) = when (status) {
        ChapterStatus.Draft -> NoveluneColors.SurfaceContainerHigh to NoveluneColors.TextSecondary
        ChapterStatus.Revision -> NoveluneColors.Tertiary.copy(alpha = 0.16f) to NoveluneColors.Tertiary
        ChapterStatus.Done -> NoveluneColors.PrimaryContainer to NoveluneColors.OnPrimaryContainer
    }
    val container by animateColorAsState(containerTarget, MotionTokens.ease(), label = "status-bg")
    val content by animateColorAsState(contentTarget, MotionTokens.ease(), label = "status-fg")
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(container)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(status.displayName, style = NoveluneTypography.labelMedium, color = content)
    }
}

/** Section heading — natural casing, clean editorial hierarchy. */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.TextSecondary
) {
    Text(
        text = text,
        modifier = modifier,
        style = NoveluneTypography.labelLarge,
        color = color
    )
}

/** Private spring-animated modal card over a dim scrim (never full-screen opaque). */
@Composable
private fun ModalCard(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val reduceMotion = reducedMotionEnabled()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.92f,
        animationSpec = MotionTokens.spatial(damping = 0.92f, stiffness = 520f),
        label = "modal-scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = MotionTokens.effects(1400f),
        label = "modal-alpha"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val noopInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.46f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val s = if (reduceMotion) 1f else scale
                        scaleX = s
                        scaleY = s
                        this.alpha = if (reduceMotion) 1f else alpha
                    }
                    .clickable(interactionSource = noopInteraction, indication = null, onClick = {}),
                shape = NoveluneShapes.large,
                color = NoveluneColors.Surface,
                tonalElevation = 0.dp
            ) {
                content()
            }
        }
    }
}

/**
 * Confirmation dialog (destructive by default; pass [isDestructive] = false for
 * non-destructive confirmations such as Restore or Reset filters).
 */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = true
) {
    ModalCard(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(title, style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnSurface)
            Text(
                message,
                style = NoveluneTypography.bodyMedium,
                color = NoveluneColors.TextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                modifier = Modifier.padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PillButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    variant = PillVariant.Ghost,
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
                PillButton(
                    text = confirmLabel,
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    variant = if (isDestructive) PillVariant.Danger else PillVariant.Primary,
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Dialog for creating a custom genre. [onAdd] returns false to keep the dialog open
 * and show an inline error (duplicate, blank or too long).
 */
@Composable
fun AddGenreDialog(
    onAdd: suspend (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalCard(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("New genre", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnSurface)
            Text(
                "Your own label — up to 28 characters.",
                style = NoveluneTypography.bodyMedium,
                color = NoveluneColors.TextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
            Spacer(Modifier.height(16.dp))

            val submit: () -> Unit = {
                scope.launch {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        error = "Enter a genre name first."
                    } else if (onAdd(clean)) {
                        onDismiss()
                    } else {
                        error = "Already exists or not available."
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 28) {
                        name = it
                        error = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        "e.g. Cozy mystery",
                        style = NoveluneTypography.bodyMedium,
                        color = NoveluneColors.TextDim
                    )
                },
                singleLine = true,
                shape = NoveluneShapes.medium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NoveluneColors.Primary,
                    unfocusedBorderColor = NoveluneColors.Outline,
                    focusedContainerColor = NoveluneColors.Surface,
                    unfocusedContainerColor = NoveluneColors.Surface,
                    focusedTextColor = NoveluneColors.OnSurface,
                    unfocusedTextColor = NoveluneColors.OnSurface,
                    cursorColor = NoveluneColors.Primary
                )
            )
            if (error != null) {
                Text(
                    error!!,
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.DangerContent,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    variant = PillVariant.Ghost,
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
                PillButton(
                    text = "Add genre",
                    onClick = submit,
                    height = 48.dp,
                    enabled = name.isNotBlank(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
