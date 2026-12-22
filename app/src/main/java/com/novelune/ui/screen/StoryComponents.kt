package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.novelune.domain.model.BibleType
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.PillVariant
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography

/** One Story Bible section as presented to the writer. */
internal data class BibleSection(
    val type: BibleType,
    val subtitle: String,
    val icon: ImageVector,
    /** What a single entry is called ("New character"). */
    val singular: String
) {
    val title: String get() = type.displayName
}

/** Sections in display order — shared by the Bible screen and the editor's side panel. */
internal val BIBLE_SECTIONS = listOf(
    BibleSection(BibleType.Worldbuilding, "Create the universe of your story.", Icons.Rounded.AutoStories, "world note"),
    BibleSection(BibleType.Characters, "Bring your characters to life.", Icons.Rounded.Person, "character"),
    BibleSection(BibleType.Locations, "Map out where it happens.", Icons.Rounded.Place, "location"),
    BibleSection(BibleType.Items, "Artifacts, weapons, keepsakes.", Icons.Rounded.Inventory2, "item"),
    BibleSection(BibleType.Factions, "Families, guilds, armies.", Icons.Rounded.Groups, "faction"),
    BibleSection(BibleType.Plot, "Outline your story's journey.", Icons.Rounded.TrendingUp, "plot note"),
    BibleSection(BibleType.Themes, "Explore the deeper meaning.", Icons.Rounded.Lightbulb, "theme"),
    BibleSection(BibleType.Elements, "Track key elements and lore.", Icons.Rounded.Star, "element")
)

internal fun bibleSection(type: BibleType): BibleSection = BIBLE_SECTIONS.first { it.type == type }

/** Back button, title and optional trailing actions. */
@Composable
internal fun StoryTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconPill("Back", onClick = onBack, size = 46.dp) {
            Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = NoveluneColors.OnBackground)
        }
        Text(
            title,
            style = NoveluneTypography.headlineMedium,
            color = NoveluneColors.OnBackground,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

/** Text field with a persistent label above it, so filled-in forms stay readable. */
@Composable
internal fun StoryField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    singleLine: Boolean = false,
    minLines: Int = 1,
    trailing: @Composable (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(label, style = NoveluneTypography.labelMedium, color = NoveluneColors.TextSecondary)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = if (hint.isEmpty()) null else {
                { Text(hint, style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) }
            },
            trailingIcon = trailing,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = NoveluneTypography.bodyMedium,
            shape = NoveluneShapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                focusedTextColor = NoveluneColors.OnBackground,
                unfocusedTextColor = NoveluneColors.OnBackground,
                cursorColor = NoveluneColors.Primary
            )
        )
    }
}

/** Small read-only status pill ("Dead", "Destroyed"…). */
@Composable
internal fun EntryStatusPill(status: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(NoveluneColors.SurfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(status, style = NoveluneTypography.labelMedium, color = NoveluneColors.TextSecondary)
    }
}

/** Full-screen form dialog with a scrolling body and Cancel / confirm buttons pinned below. */
@Composable
internal fun StoryFormDialog(
    title: String,
    confirmLabel: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    showCancel: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NoveluneColors.Background)
                .imePadding()
                .padding(20.dp)
        ) {
            Text(title, style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground)
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                content = content
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showCancel) {
                    PillButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        variant = PillVariant.Outlined,
                        colors = PillColors.outlined(),
                        height = 48.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
                PillButton(
                    text = confirmLabel,
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    colors = if (confirmEnabled) PillColors.primary() else PillColors.dark(),
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
