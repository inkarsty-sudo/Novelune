package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterAppearance
import com.novelune.domain.model.isUntitled
import com.novelune.domain.model.template
import com.novelune.domain.model.valueOf
import com.novelune.domain.model.withValue
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.FlatCheckbox
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.StoryEntryViewModel

private val RELATION_SUGGESTIONS = listOf(
    "parent of", "sibling of", "married to", "loves", "friend of", "rival of",
    "mentor of", "works for", "member of", "lives in", "owns"
)

/** Full page for one Story Bible entry. Every change is saved automatically. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryEntryScreen(
    repository: NoveluneRepository,
    bookId: Long,
    entryId: Long,
    onBack: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onOpenChapter: (Long) -> Unit,
    onOpenTimeline: () -> Unit
) {
    val viewModel: StoryEntryViewModel = viewModel(
        factory = remember(repository, bookId, entryId) { AppViewModelFactory(repository, bookId, entryId) }
    )
    val entry by viewModel.entry.collectAsState()
    val gone by viewModel.gone.collectAsState()
    val entries by viewModel.entries.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    val relations by viewModel.relations.collectAsState()
    val appearances by viewModel.appearances.collectAsState()
    val events by viewModel.events.collectAsState()

    var confirmDelete by remember { mutableStateOf(false) }
    var addingRelation by remember { mutableStateOf(false) }
    var linkingChapters by remember { mutableStateOf(false) }
    var newFieldLabel by remember { mutableStateOf("") }

    LaunchedEffect(gone) { if (gone) onBack() }

    Column(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background).safeDrawingPadding()) {
        val current = entry
        StoryTopBar(
            title = current?.let { bibleSection(it.type).title }.orEmpty(),
            onBack = onBack
        ) {
            if (current != null) {
                IconPill("Delete entry", onClick = { confirmDelete = true }, size = 46.dp) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = NoveluneColors.TextSecondary)
                }
            }
        }
        if (current == null || gone) return@Column

        val template = current.type.template
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StoryField(
                "Name",
                if (current.isUntitled) "" else current.title,
                { text -> viewModel.edit { it.copy(title = text) } },
                hint = "New ${bibleSection(current.type).singular}",
                singleLine = true
            )
            if (template.fields.isNotEmpty() || current.aliases.isNotBlank()) {
                StoryField(
                    "Also called",
                    current.aliases,
                    { text -> viewModel.edit { it.copy(aliases = text) } },
                    hint = "Nicknames, titles — separate with commas",
                    singleLine = true
                )
            }
            if (template.statuses.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    template.statuses.forEach { status ->
                        val selected = current.status == status
                        PillChip(
                            label = status,
                            selected = selected,
                            // tapping the active status clears it
                            onClick = { viewModel.edit { it.copy(status = if (selected) "" else status) } }
                        )
                    }
                }
            }
            StoryField(
                "Summary",
                current.summary,
                { text -> viewModel.edit { it.copy(summary = text) } },
                hint = "In a sentence or two"
            )

            // ---------- profile ----------
            template.fields.forEach { label ->
                StoryField(
                    label,
                    current.fields.valueOf(label),
                    { text -> viewModel.edit { it.copy(fields = it.fields.withValue(label, text)) } }
                )
            }
            val customFields = current.fields.filter { field ->
                template.fields.none { it.equals(field.label, ignoreCase = true) }
            }
            customFields.forEach { field ->
                StoryField(
                    field.label,
                    field.value,
                    { text -> viewModel.edit { it.copy(fields = it.fields.withValue(field.label, text)) } },
                    trailing = {
                        IconButton(onClick = {
                            viewModel.edit { e -> e.copy(fields = e.fields.filter { it.label != field.label }) }
                        }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove ${field.label}",
                                tint = NoveluneColors.TextDim,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
            StoryField(
                "Notes",
                current.notes,
                { text -> viewModel.edit { it.copy(notes = text) } },
                minLines = 3
            )
            val cleanLabel = newFieldLabel.trim()
            val canAddField = cleanLabel.isNotEmpty() &&
                (template.fields + customFields.map { it.label }).none { it.equals(cleanLabel, ignoreCase = true) }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoryField(
                    "Add your own field",
                    newFieldLabel,
                    { newFieldLabel = it },
                    modifier = Modifier.weight(1f),
                    hint = "Star sign, currency…",
                    singleLine = true
                )
                PillButton(
                    text = "Add",
                    onClick = {
                        viewModel.edit { it.copy(fields = it.fields.withValue(cleanLabel, "")) }
                        newFieldLabel = ""
                    },
                    enabled = canAddField,
                    colors = if (canAddField) PillColors.primary() else PillColors.dark(),
                    height = 54.dp
                )
            }

            // ---------- relationships ----------
            SectionLabel("Relationships", modifier = Modifier.padding(top = 10.dp))
            val byId = entries.associateBy { it.id }
            relations.forEach { relation ->
                val otherId = if (relation.fromId == entryId) relation.toId else relation.fromId
                val from = if (relation.fromId == entryId) current else byId[relation.fromId]
                val to = if (relation.toId == entryId) current else byId[relation.toId]
                if (from != null && to != null) {
                    LinkRow(
                        title = "${from.title} · ${relation.label} · ${to.title}",
                        onClick = { onOpenEntry(otherId) },
                        onRemove = { viewModel.deleteRelation(relation.id) },
                        removeLabel = "Remove relationship"
                    )
                }
            }
            val others = entries.filter { it.id != entryId }
            if (others.isEmpty()) {
                Hint("Add another entry to your Story Bible to connect them.")
            } else {
                AddLinkButton("Add relationship") { addingRelation = true }
            }

            // ---------- chapters ----------
            SectionLabel("Chapters", modifier = Modifier.padding(top = 10.dp))
            if (appearances.isEmpty()) {
                Hint("Chapters that mention this name show up here by themselves. You can also link them by hand.")
            }
            appearances.forEach { appearance ->
                LinkRow(
                    title = appearance.chapter.title,
                    subtitle = appearanceText(appearance),
                    onClick = { onOpenChapter(appearance.chapter.id) }
                )
            }
            if (chapters.isNotEmpty()) AddLinkButton("Link chapters") { linkingChapters = true }

            // ---------- timeline ----------
            SectionLabel("Timeline", modifier = Modifier.padding(top = 10.dp))
            events.forEach { event ->
                LinkRow(title = event.title, subtitle = event.whenLabel, onClick = onOpenTimeline)
            }
            if (events.isEmpty()) Hint("Not part of any event yet.")
            AddLinkButton("Open timeline", onOpenTimeline)

            // ---------- section ----------
            SectionLabel("Belongs to", modifier = Modifier.padding(top = 10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BIBLE_SECTIONS.forEach { section ->
                    PillChip(
                        label = section.title,
                        selected = section.type == current.type,
                        onClick = {
                            // filled-in profile lines are kept; a status the new section doesn't know is not
                            viewModel.edit {
                                it.copy(
                                    type = section.type,
                                    status = if (it.status in section.type.template.statuses) it.status else ""
                                )
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(40.dp))
        }

        if (addingRelation) {
            RelationDialog(
                current = current,
                others = others,
                onAdd = { toId, label ->
                    viewModel.addRelation(toId, label)
                    addingRelation = false
                },
                onDismiss = { addingRelation = false }
            )
        }
        if (linkingChapters) {
            ChapterLinksDialog(
                chapters = chapters,
                appearances = appearances,
                onToggle = viewModel::setChapterLinked,
                onDismiss = { linkingChapters = false }
            )
        }
        if (confirmDelete) {
            ConfirmDeleteDialog(
                title = "Delete this entry?",
                message = "This deletes the entry, its relationships and its links to chapters and events. " +
                    "Your chapters and events stay. This cannot be undone.",
                onConfirm = { viewModel.delete() },
                onDismiss = { confirmDelete = false }
            )
        }
    }
}

private fun appearanceText(appearance: ChapterAppearance): String {
    val mentions = when (appearance.mentions) {
        0 -> null
        1 -> "1 mention"
        else -> "${appearance.mentions} mentions"
    }
    return listOfNotNull(mentions, if (appearance.linked) "linked" else null).joinToString(" · ")
}

@Composable
private fun Hint(text: String) {
    Text(text, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
}

@Composable
private fun AddLinkButton(text: String, onClick: () -> Unit) {
    PillButton(
        text = text,
        onClick = onClick,
        variant = PillVariant.Outlined,
        colors = PillColors.outlined(),
        height = 44.dp
    )
}

@Composable
private fun LinkRow(
    title: String,
    onClick: () -> Unit,
    subtitle: String = "",
    onRemove: (() -> Unit)? = null,
    removeLabel: String = "Remove"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoveluneShapes.small)
            .background(NoveluneColors.SurfaceContainer)
            .clickable(onClickLabel = "Open") { onClick() }
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(title, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
            }
        }
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = removeLabel,
                    tint = NoveluneColors.TextDim,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationDialog(
    current: BibleEntry,
    others: List<BibleEntry>,
    onAdd: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf("") }
    var targetId by remember { mutableStateOf<Long?>(null) }
    val target = others.firstOrNull { it.id == targetId }

    StoryFormDialog(
        title = "Add relationship",
        confirmLabel = "Add",
        confirmEnabled = target != null,
        onConfirm = { target?.let { onAdd(it.id, label) } },
        onDismiss = onDismiss
    ) {
        Text(
            "${current.title} · ${label.trim().ifEmpty { "connected to" }} · ${target?.title ?: "…"}",
            style = NoveluneTypography.titleMedium,
            color = NoveluneColors.Primary
        )
        Spacer(Modifier.height(14.dp))
        StoryField("Relationship", label, { label = it.take(60) }, hint = "connected to", singleLine = true)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RELATION_SUGGESTIONS.forEach { suggestion ->
                PillChip(label = suggestion, selected = label == suggestion, onClick = { label = suggestion })
            }
        }
        BIBLE_SECTIONS.forEach { section ->
            val options = others.filter { it.type == section.type }
            if (options.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(section.title)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { option ->
                        PillChip(
                            label = option.title,
                            selected = option.id == targetId,
                            onClick = { targetId = option.id }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterLinksDialog(
    chapters: List<Chapter>,
    appearances: List<ChapterAppearance>,
    onToggle: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val byChapter = appearances.associateBy { it.chapter.id }
    StoryFormDialog(
        title = "Link chapters",
        confirmLabel = "Done",
        confirmEnabled = true,
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        showCancel = false
    ) {
        chapters.sortedBy { it.sortOrder }.forEach { chapter ->
            val appearance = byChapter[chapter.id]
            val linked = appearance?.linked == true
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = if (linked) "Unlink" else "Link") { onToggle(chapter.id, !linked) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlatCheckbox(checked = linked, onClick = { onToggle(chapter.id, !linked) })
                Column(modifier = Modifier.weight(1f)) {
                    Text(chapter.title, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground)
                    if (appearance != null) {
                        Text(
                            appearanceText(appearance),
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextDim
                        )
                    }
                }
            }
        }
    }
}
