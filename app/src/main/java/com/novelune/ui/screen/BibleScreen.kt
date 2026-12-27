package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.BibleType
import com.novelune.ui.components.AccordionSection
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.BibleViewModel
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import com.novelune.R
import androidx.lifecycle.viewmodel.compose.viewModel

private data class BibleSection(
    val type: BibleType,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val SECTIONS = listOf(
    BibleSection(BibleType.Worldbuilding, "Worldbuilding", "Create the universe of your story.", Icons.Rounded.AutoStories),
    BibleSection(BibleType.Characters, "Characters", "Bring your characters to life.", Icons.Rounded.Person),
    BibleSection(BibleType.Plot, "Plot Overview", "Outline your story's journey.", Icons.Rounded.TrendingUp),
    BibleSection(BibleType.Themes, "Themes & Motifs", "Explore the deeper meaning.", Icons.Rounded.Lightbulb),
    BibleSection(BibleType.Elements, "Important Elements", "Track key elements and lore.", Icons.Rounded.Star)
)

/** Story Bible — collapsible sections with an inline detail editor. */
@Composable
fun BibleScreen(
    repository: NoveluneRepository,
    bookId: Long,
    onBack: () -> Unit,
    onOpenEditor: () -> Unit
) {
    val viewModel: BibleViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository, bookId) { AppViewModelFactory(repository, bookId) }
    )
    val entries by viewModel.entries.collectAsState()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var showReader by remember { mutableStateOf(false) }
    var editingEntryId by remember { mutableStateOf<Long?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editSummary by remember { mutableStateOf("") }
    var editNotes by remember { mutableStateOf("") }
    var pendingDeleteEntryId by remember { mutableStateOf<Long?>(null) }
    var notesText by remember { mutableStateOf("") }
    LaunchedEffect(bookId) {
        notesText = repository.prefs.bibleNotes(bookId).first()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        NoveluneColors.SurfaceContainer.copy(alpha = 0.55f),
                        NoveluneColors.Background
                    ),
                    startY = 0f,
                    endY = 780f
                )
            )
            .statusBarsPadding()
    ) {
        if (!showReader) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconPill("Back", onClick = onBack, size = 46.dp, shape = RoundedCornerShape(100.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null, tint = NoveluneColors.OnBackground)
                }
                Spacer(Modifier.width(10.dp))
                Text("Story Bible", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
            }

            Column(
                modifier = Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 20.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_bible_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(190.dp)
                )
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Plan your story.\nKeep your world consistent.",
                    style = NoveluneTypography.headlineMedium.copy(lineHeight = 34.sp),
                    color = NoveluneColors.OnBackground
                )

                SECTIONS.forEachIndexed { index, section ->
                    val sectionEntries = entries.filter { it.type == section.type }.sortedBy { it.sortOrder }
                    AccordionSection(
                        title = section.title,
                        subtitle = section.subtitle,
                        icon = {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(NoveluneColors.PrimaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(section.icon, contentDescription = section.title, tint = NoveluneColors.Primary, modifier = Modifier.size(22.dp))
                            }
                        },
                        modifier = Modifier.padding(bottom = 10.dp),
                        initiallyExpanded = section.type == BibleType.Worldbuilding,
                        content = {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                sectionEntries.forEach { entry ->
                                    val isEditing = editingEntryId == entry.id
                                    AppCard(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        background = NoveluneColors.Surface
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            if (isEditing) {
                                                EditableField("Name", editTitle, { editTitle = it }, Modifier.fillMaxWidth())
                                                Spacer(Modifier.height(6.dp))
                                                EditableField("Summary", editSummary, { editSummary = it }, Modifier.fillMaxWidth())
                                                Spacer(Modifier.height(6.dp))
                                                EditableField("Notes", editNotes, { editNotes = it }, Modifier.fillMaxWidth(), minLines = 3)
                                                Spacer(Modifier.height(8.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    PillButton("Save", onClick = {
                                                        viewModel.upsert(
                                                            entry.copy(title = editTitle, summary = editSummary, notes = editNotes)
                                                        )
                                                        editingEntryId = null
                                                    }, height = 40.dp)
                                                    PillButton("Done", onClick = { editingEntryId = null }, variant = com.novelune.ui.components.PillVariant.Ghost, height = 40.dp)
                                                }
                                            } else {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(entry.title.ifBlank { "Untitled" }, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
                                                    IconButton(onClick = {
                                                        editingEntryId = entry.id
                                                        editTitle = entry.title
                                                        editSummary = entry.summary
                                                        editNotes = entry.notes
                                                    }, modifier = Modifier.size(40.dp)) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit entry", tint = NoveluneColors.TextSecondary, modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(onClick = { pendingDeleteEntryId = entry.id }, modifier = Modifier.size(40.dp)) {
                                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = NoveluneColors.TextDim, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                if (entry.summary.isNotBlank()) {
                                                    Text(entry.summary, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(top = 4.dp))
                                                }
                                                if (entry.notes.isNotBlank()) {
                                                    Text(entry.notes, style = NoveluneTypography.bodySmall.copy(color = NoveluneColors.TextDim), modifier = Modifier.padding(top = 4.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                PillButton(
                                    text = "Add entry",
                                    onClick = { viewModel.addEntry(section.type) },
                                    variant = com.novelune.ui.components.PillVariant.Outlined,
                                    height = 44.dp,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    )
                }

                // Notes card with counter
                Spacer(Modifier.height(6.dp))
                SectionLabel("Notes")
                Spacer(Modifier.height(8.dp))
                AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { if (it.length <= 1000) {
                                notesText = it
                                scope.launch { repository.prefs.setBibleNotes(bookId, it) }
                            } },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Free notes for this book…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
                            maxLines = 6,
                            shape = NoveluneShapes.small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NoveluneColors.Primary,
                                unfocusedBorderColor = NoveluneColors.Outline,
                                focusedContainerColor = NoveluneColors.SurfaceContainer,
                                unfocusedContainerColor = NoveluneColors.SurfaceContainer,
                                focusedTextColor = NoveluneColors.OnBackground,
                                unfocusedTextColor = NoveluneColors.OnBackground
                            )
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text("${notesText.length}/1000", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                        }
                    }
                }
                Spacer(Modifier.height(120.dp))
            }

            PillButton(
                text = "View Story Bible →",
                onClick = { showReader = true },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                height = 54.dp
            )
        } else {
            ReaderMode(
                entries = entries,
                onClose = { showReader = false }
            )
        }

        if (pendingDeleteEntryId != null) {
            com.novelune.ui.components.ConfirmDeleteDialog(
                title = "Delete this entry?",
                message = "This deletes the story Bible entry and its notes. This cannot be undone.",
                confirmLabel = "Delete",
                onConfirm = {
                    val id = pendingDeleteEntryId
                    pendingDeleteEntryId = null
                    if (id != null) viewModel.deleteEntry(id)
                },
                onDismiss = { pendingDeleteEntryId = null }
            )
        }
    }
}

@Composable
private fun EditableField(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, minLines: Int = 1) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text(label, style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
        minLines = minLines,
        shape = NoveluneShapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NoveluneColors.Primary,
            unfocusedBorderColor = NoveluneColors.Outline,
            focusedContainerColor = NoveluneColors.Surface,
            unfocusedContainerColor = NoveluneColors.Surface,
            focusedTextColor = NoveluneColors.OnBackground,
            unfocusedTextColor = NoveluneColors.OnBackground
        ),
        textStyle = TextStyle(fontSize = 14.sp)
    )
}

@Composable
private fun ReaderMode(
    entries: List<BibleEntry>,
    onClose: () -> Unit
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconPill("Back", onClick = onClose, size = 46.dp, shape = RoundedCornerShape(100.dp)) {
                Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null, tint = NoveluneColors.OnBackground)
            }
            Spacer(Modifier.width(10.dp))
            Text("Story Bible", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))

        SECTIONS.forEach { section ->
            val sectionEntries = entries.filter { it.type == section.type }.sortedBy { it.sortOrder }
            SectionLabel(section.title)
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (sectionEntries.isEmpty()) {
                        Text("Nothing here yet.", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim)
                    } else {
                        sectionEntries.forEach { entry ->
                            Text(entry.title.ifBlank { "Untitled" }, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, modifier = Modifier.padding(top = 4.dp))
                            if (entry.summary.isNotBlank()) {
                                Text(entry.summary, style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(top = 2.dp))
                            }
                            if (entry.notes.isNotBlank()) {
                                Text(entry.notes, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(60.dp))
    }
}
