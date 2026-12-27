package com.novelune.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.novelune.domain.model.ChapterStatus
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import kotlinx.coroutines.launch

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
            .pressClickable(onClickLabel = text, enabled = enabled) { onClick() }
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
    val bg by animateColorAsState(colors.container, MotionTokens.ease(), label = "chip-bg")
    val bump by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1f else 0.97f,
        animationSpec = MotionTokens.Bouncy,
        label = "chip-bump"
    )
    Box(
        modifier = modifier
            .scale(bump)
            .height(40.dp)
            .clip(NoveluneShapes.medium)
            .background(bg)
            .then(if (onClick != null) Modifier.pressClickable(onClickLabel = label) { onClick() } else Modifier)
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
    shape: Shape = NoveluneShapes.large,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val clickModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .pressClickable(onClickLabel = "card") { onClick() }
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
    val (containerTarget, contentTarget) = when (status) {
        ChapterStatus.Draft -> NoveluneColors.SurfaceContainerHigh to NoveluneColors.TextSecondary
        ChapterStatus.Revision -> Color(0xFF1C4A4F) to NoveluneColors.Tertiary
        ChapterStatus.Done -> NoveluneColors.PrimaryContainer to NoveluneColors.OnPrimaryContainer
    }
    val container by animateColorAsState(containerTarget, MotionTokens.ease(), label = "status-bg")
    val content by animateColorAsState(contentTarget, MotionTokens.ease(), label = "status-fg")
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .background(container)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(status.displayName, style = NoveluneTypography.labelMedium, color = content)
    }
}

/**
 * Small uppercase section label. Pass [accent] to hang a tiny teal sparkle in
 * front of it — the app's motif, reserved for top-level sections.
 */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.TextSecondary,
    accent: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (accent) {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(8.dp)) {
                drawPath(
                    path = com.novelune.ui.illustration.sparklePath(
                        centerX = size.width / 2f,
                        centerY = size.height / 2f,
                        radius = size.minDimension / 2f
                    ),
                    color = NoveluneColors.Primary
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text.uppercase(),
            style = NoveluneTypography.labelMedium.copy(letterSpacing = 1.6.sp),
            color = color
        )
    }
}

/**
 * Destructive-action confirmation dialog. Uses the same flat full-screen layout as
 * the other modal dialogs. Keeps delete flows safe without being paternalistic.
 */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NoveluneColors.Background),
            contentAlignment = Alignment.Center
        ) {
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                background = NoveluneColors.Surface
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(title, style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground)
                    Text(message, style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(top = 8.dp))
                    Row(
                        modifier = Modifier.padding(top = 22.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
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
                            variant = PillVariant.Danger,
                            height = 48.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Text-input dialog for creating a custom genre. [onAdd] returns false to keep the
 * dialog open and show an inline error (duplicate, blank or too long).
 */
@Composable
fun AddGenreDialog(
    onAdd: suspend (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.fillMaxSize().background(NoveluneColors.Background),
            contentAlignment = Alignment.Center
        ) {
            AppCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                background = NoveluneColors.Surface
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("New genre", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground)
                    Text(
                        "Your own label — letters and spaces, up to 28 characters.",
                        style = NoveluneTypography.bodyMedium,
                        color = NoveluneColors.TextSecondary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(Modifier.height(16.dp))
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
                                "e.g. Cozy, Dark academia…",
                                style = NoveluneTypography.bodyMedium,
                                color = NoveluneColors.TextDim
                            )
                        },
                        singleLine = true,
                        shape = NoveluneShapes.small,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NoveluneColors.Primary,
                            unfocusedBorderColor = NoveluneColors.Outline,
                            focusedContainerColor = NoveluneColors.SurfaceContainer,
                            unfocusedContainerColor = NoveluneColors.SurfaceContainer,
                            focusedTextColor = NoveluneColors.OnBackground,
                            unfocusedTextColor = NoveluneColors.OnBackground,
                            cursorColor = NoveluneColors.Primary
                        )
                    )
                    if (error != null) {
                        Text(
                            error!!,
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.Tertiary,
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
                            onClick = {
                                scope.launch {
                                    if (onAdd(name)) onDismiss()
                                    else error = "Couldn't add that — already exists or invalid."
                                }
                            },
                            height = 48.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
