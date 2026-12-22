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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.TimelineEvent
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.TimelineViewModel

/** The story's events in the order they happen, which may differ from chapter order. */
@Composable
fun TimelineScreen(
    repository: NoveluneRepository,
    bookId: Long,
    onBack: () -> Unit
) {
    val viewModel: TimelineViewModel = viewModel(
        factory = remember(repository, bookId) { AppViewModelFactory(repository, bookId) }
    )
    val loadedEvents by viewModel.events.collectAsState()
    val entries by viewModel.entries.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    var editing by remember { mutableStateOf<TimelineEvent?>(null) }
    var pendingDelete by remember { mutableStateOf<Long?>(null) }

    val newEvent = {
        editing = TimelineEvent(
            id = 0, bookId = bookId, title = "", whenLabel = "", details = "",
            chapterId = null, sortOrder = 0, entryIds = emptyList()
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background).safeDrawingPadding()) {
        StoryTopBar(title = "Timeline", onBack = onBack) {
            IconPill("Add event", onClick = newEvent, size = 46.dp) {
                Icon(Icons.Rounded.Add, contentDescription = "Add event", tint = NoveluneColors.Primary)
            }
        }

        val events = loadedEvents ?: return@Column
        if (events.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No events yet", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
                Text(
                    "List what happens in your world, in the order it happens — even if the book tells it differently.",
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextSecondary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                )
                PillButton("Add an event", onClick = newEvent)
            }
            return@Column
        }

        val entriesById = entries.associateBy { it.id }
        val chaptersById = chapters.associateBy { it.id }
        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(events, key = { _, event -> event.id }) { index, event ->
                EventCard(
                    event = event,
                    involved = event.entryIds.mapNotNull { entriesById[it]?.title },
                    chapterTitle = event.chapterId?.let { chaptersById[it]?.title },
                    canMoveUp = index > 0,
                    canMoveDown = index < events.lastIndex,
                    onEdit = { editing = event },
                    onMove = { by -> viewModel.move(event.id, by) },
                    onDelete = { pendingDelete = event.id }
                )
            }
            item { Spacer(Modifier.height(30.dp)) }
        }
    }

    editing?.let { event ->
        EventDialog(
            event = event,
            entries = entries,
            chapters = chapters,
            onSave = {
                viewModel.save(it)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
    pendingDelete?.let { id ->
        ConfirmDeleteDialog(
            title = "Delete this event?",
            message = "It is removed from the timeline. The characters, places and chapter it mentions stay.",
            onConfirm = { viewModel.delete(id) },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun EventCard(
    event: TimelineEvent,
    involved: List<String>,
    chapterTitle: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Edit event") { onEdit() }
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)
        ) {
            if (event.whenLabel.isNotBlank()) {
                Text(event.whenLabel, style = NoveluneTypography.labelMedium, color = NoveluneColors.Primary)
            }
            Text(event.title, style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
            if (event.details.isNotBlank()) {
                Text(
                    event.details,
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(
                        involved.joinToString(", ").ifEmpty { null },
                        chapterTitle?.let { "in “$it”" }
                    ).joinToString(" · "),
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Move earlier",
                        tint = if (canMoveUp) NoveluneColors.TextSecondary else NoveluneColors.OutlineVariant
                    )
                }
                IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Move later",
                        tint = if (canMoveDown) NoveluneColors.TextSecondary else NoveluneColors.OutlineVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Delete event",
                        tint = NoveluneColors.TextDim,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventDialog(
    event: TimelineEvent,
    entries: List<BibleEntry>,
    chapters: List<Chapter>,
    onSave: (TimelineEvent) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(event.id) { mutableStateOf(event) }

    StoryFormDialog(
        title = if (event.id == 0L) "New event" else "Edit event",
        confirmLabel = "Save",
        confirmEnabled = draft.title.isNotBlank(),
        onConfirm = { onSave(draft) },
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StoryField(
                "What happens", draft.title, { draft = draft.copy(title = it) },
                hint = "The harbour burns", singleLine = true
            )
            StoryField(
                "When", draft.whenLabel, { draft = draft.copy(whenLabel = it) },
                hint = "Year 412, spring — any wording works", singleLine = true
            )
            StoryField("Details", draft.details, { draft = draft.copy(details = it) }, minLines = 3)

            BIBLE_SECTIONS.forEach { section ->
                val options = entries.filter { it.type == section.type }
                if (options.isNotEmpty()) {
                    SectionLabel(section.title)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        options.forEach { option ->
                            val selected = option.id in draft.entryIds
                            PillChip(
                                label = option.title,
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(
                                        entryIds = if (selected) draft.entryIds - option.id else draft.entryIds + option.id
                                    )
                                }
                            )
                        }
                    }
                }
            }
            if (chapters.isNotEmpty()) {
                SectionLabel("Told in chapter")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chapters.sortedBy { it.sortOrder }.forEach { chapter ->
                        val selected = draft.chapterId == chapter.id
                        PillChip(
                            label = chapter.title,
                            selected = selected,
                            onClick = { draft = draft.copy(chapterId = if (selected) null else chapter.id) }
                        )
                    }
                }
            }
        }
    }
}
