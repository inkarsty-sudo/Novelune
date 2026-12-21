package com.novelune.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.BibleType
import com.novelune.ui.components.AccordionSection
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.StoryBibleIllustration
import com.novelune.ui.illustration.bibleTypeShapeKind
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.BibleViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class BibleSection(
    val type: BibleType,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val nameHint: String
)

private val SECTIONS = listOf(
    BibleSection(BibleType.Worldbuilding, "Worldbuilding", "Places, rules, cultures and history", Icons.Rounded.AutoStories, "Place, kingdom or concept"),
    BibleSection(BibleType.Characters, "Characters", "Who they are and what they want", Icons.Rounded.Person, "Character name"),
    BibleSection(BibleType.Plot, "Plot Overview", "Beats, arcs and turning points", Icons.Rounded.TrendingUp, "Plot beat or arc"),
    BibleSection(BibleType.Themes, "Themes & Motifs", "Recurring ideas, images and questions", Icons.Rounded.Lightbulb, "Theme or motif"),
    BibleSection(BibleType.Elements, "Important Elements", "Objects, factions, symbols and lore", Icons.Rounded.Star, "Item, symbol or faction")
)

/** Story Bible — bespoke star-chart header, collapsible sections with inline forms, debounced notes. */
@Composable
fun BibleScreen(
    repository: NoveluneRepository,
    bookId: Long,
    onBack: () -> Unit,
    onOpenEditor: () -> Unit = {}
) {
    val viewModel: BibleViewModel = viewModel(
        factory = remember(repository, bookId) { AppViewModelFactory(repository, bookId) }
    )
    val entries by viewModel.entries.collectAsState()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    var showReader by remember { mutableStateOf(false) }
    var editingEntryId by remember { mutableStateOf<Long?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editSummary by remember { mutableStateOf("") }
    var editNotes by remember { mutableStateOf("") }

    // Inline "New entry" form hoisted so collapsing an accordion doesn't discard typing
    var addingType by remember { mutableStateOf<BibleType?>(null) }
    var newTitle by remember { mutableStateOf("") }
    var newSummary by remember { mutableStateOf("") }
    var newNotes by remember { mutableStateOf("") }

    var pendingDeleteEntryId by remember { mutableStateOf<Long?>(null) }

    // Free notes: load once per book, debounce user edits by 500ms (no write on initial echo)
    var notesText by remember(bookId) { mutableStateOf("") }
    var notesRevision by remember(bookId) { mutableIntStateOf(0) }
    LaunchedEffect(bookId) {
        notesText = repository.prefs.bibleNotes(bookId).first()
    }
    LaunchedEffect(notesRevision) {
        if (notesRevision == 0) return@LaunchedEffect
        delay(500)
        repository.prefs.setBibleNotes(bookId, notesText.take(1000))
    }

    BackHandler(enabled = showReader) { showReader = false }
    BackHandler(enabled = !showReader && (addingType != null || editingEntryId != null)) {
        addingType = null
        editingEntryId = null
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NoveluneColors.Primary,
        unfocusedBorderColor = NoveluneColors.Outline,
        focusedContainerColor = NoveluneColors.Surface,
        unfocusedContainerColor = NoveluneColors.Surface,
        focusedTextColor = NoveluneColors.OnSurface,
        unfocusedTextColor = NoveluneColors.OnSurface,
        cursorColor = NoveluneColors.Primary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
    ) {
        AnimatedContent(
            targetState = showReader,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                (fadeIn(MotionTokens.enter()) + slideInVertically(MotionTokens.spatialIntOffset(damping = 0.92f)) { it / 8 }) togetherWith
                    fadeOut(MotionTokens.exit())
            },
            label = "bible-mode"
        ) { reader ->
            if (!reader) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconPill(
                            "Back",
                            onClick = {
                                scope.launch {
                                    if (notesRevision > 0) repository.prefs.setBibleNotes(bookId, notesText.take(1000))
                                }
                                onBack()
                            },
                            size = 46.dp,
                            shape = RoundedCornerShape(percent = 50)
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = NoveluneColors.OnSurface)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Story Bible",
                            style = NoveluneTypography.headlineMedium.copy(fontFamily = com.novelune.ui.theme.FontFamilyLiterata),
                            color = NoveluneColors.OnBackground,
                            modifier = Modifier.weight(1f)
                        )
                        IconPill(
                            "Back to writing",
                            onClick = onOpenEditor,
                            size = 44.dp,
                            shape = RoundedCornerShape(percent = 50)
                        ) {
                            Icon(
                                androidx.compose.material.icons.Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = NoveluneColors.Primary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scroll)
                            .padding(horizontal = 20.dp)
                    ) {
                        StoryBibleIllustration(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                        )
                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "Plan your story.\nKeep your world consistent.",
                            style = NoveluneTypography.headlineMedium.copy(lineHeight = 32.sp),
                            color = NoveluneColors.OnBackground
                        )
                        Text(
                            text = "Characters, places and plot threads — written by you, in one place.",
                            style = NoveluneTypography.bodyMedium,
                            color = NoveluneColors.TextSecondary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
                        )

                        SECTIONS.forEach { section ->
                            val sectionEntries = entries.filter { it.type == section.type }.sortedBy { it.sortOrder }
                            val isAddingHere = addingType == section.type
                            AccordionSection(
                                title = section.title,
                                subtitle = "${sectionEntries.size} ${if (sectionEntries.size == 1) "entry" else "entries"} · ${section.subtitle}",
                                icon = {
                                    Icon(
                                        section.icon,
                                        contentDescription = null,
                                        tint = NoveluneColors.Primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                modifier = Modifier.padding(bottom = 12.dp),
                                initiallyExpanded = section.type == BibleType.Characters || section.type == BibleType.Worldbuilding,
                                shapeKind = bibleTypeShapeKind(section.type),
                                content = {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp)
                                    ) {
                                        sectionEntries.forEach { entry ->
                                            val isEditing = editingEntryId == entry.id
                                            AppCard(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 5.dp),
                                                background = NoveluneColors.Surface,
                                                borderColor = if (isEditing) NoveluneColors.Primary else null
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp)) {
                                                    if (isEditing) {
                                        EditableField("Title", editTitle, { editTitle = it.take(120) }, fieldColors, Modifier.fillMaxWidth())
                                                        Spacer(Modifier.height(8.dp))
                                                        EditableField("Summary", editSummary, { editSummary = it.take(600) }, fieldColors, Modifier.fillMaxWidth())
                                                        Spacer(Modifier.height(8.dp))
                                                        EditableField("Notes", editNotes, { editNotes = it.take(4000) }, fieldColors, Modifier.fillMaxWidth(), minLines = 3)
                                                        Spacer(Modifier.height(12.dp))
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            PillButton(
                                                                text = "Save",
                                                                onClick = {
                                                                    viewModel.upsert(
                                                                        entry.copy(
                                                                            title = editTitle.trim(),
                                                                            summary = editSummary.trim(),
                                                                            notes = editNotes.trim()
                                                                        )
                                                                    )
                                                                    editingEntryId = null
                                                                },
                                                                enabled = editTitle.isNotBlank(),
                                                                height = 44.dp
                                                            )
                                                            PillButton(
                                                                text = "Cancel",
                                                                onClick = { editingEntryId = null },
                                                                variant = PillVariant.Ghost,
                                                                height = 44.dp
                                                            )
                                                        }
                                                    } else {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                text = entry.title.ifBlank { "Untitled" },
                                                                style = NoveluneTypography.titleMedium,
                                                                color = NoveluneColors.OnSurface,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            IconButton(
                                                                onClick = {
                                                                    editingEntryId = entry.id
                                                                    editTitle = entry.title
                                                                    editSummary = entry.summary
                                                                    editNotes = entry.notes
                                                                    addingType = null
                                                                },
                                                                modifier = Modifier.size(40.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit entry", tint = NoveluneColors.TextSecondary, modifier = Modifier.size(18.dp))
                                                            }
                                                            IconButton(
                                                                onClick = { pendingDeleteEntryId = entry.id },
                                                                modifier = Modifier.size(40.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = NoveluneColors.TextDim, modifier = Modifier.size(18.dp))
                                                            }
                                                        }
                                                        if (entry.summary.isNotBlank()) {
                                                            Text(entry.summary, style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(top = 4.dp))
                                                        }
                                                        if (entry.notes.isNotBlank()) {
                                                            Text(entry.notes, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim, modifier = Modifier.padding(top = 6.dp))
                                                        }
                                                        if (entry.summary.isBlank() && entry.notes.isBlank()) {
                                                            Text("Tap Edit to add details", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim, modifier = Modifier.padding(top = 4.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (isAddingHere) {
                                            AppCard(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp, bottom = 6.dp),
                                                background = NoveluneColors.Surface,
                                                borderColor = NoveluneColors.Outline
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp)) {
                                                    Text("New ${section.title.lowercase()} entry", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface)
                                                    Spacer(Modifier.height(8.dp))
                                                    EditableField(section.nameHint, newTitle, { newTitle = it.take(120) }, fieldColors, Modifier.fillMaxWidth())
                                                    Spacer(Modifier.height(8.dp))
                                                    EditableField("Summary (optional)", newSummary, { newSummary = it.take(600) }, fieldColors, Modifier.fillMaxWidth())
                                                    Spacer(Modifier.height(8.dp))
                                                    EditableField("Notes (optional)", newNotes, { newNotes = it.take(4000) }, fieldColors, Modifier.fillMaxWidth(), minLines = 2)
                                                    Spacer(Modifier.height(12.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        PillButton(
                                                            text = "Save entry",
                                                            onClick = {
                                                                viewModel.addEntry(section.type, newTitle, newSummary, newNotes)
                                                                newTitle = ""
                                                                newSummary = ""
                                                                newNotes = ""
                                                                addingType = null
                                                            },
                                                            enabled = newTitle.isNotBlank(),
                                                            height = 44.dp
                                                        )
                                                        PillButton(
                                                            text = "Cancel",
                                                            onClick = {
                                                                addingType = null
                                                                newTitle = ""
                                                                newSummary = ""
                                                                newNotes = ""
                                                            },
                                                            variant = PillVariant.Ghost,
                                                            height = 44.dp
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            PillButton(
                                                text = "New entry",
                                                onClick = {
                                                    addingType = section.type
                                                    editingEntryId = null
                                                    newTitle = ""
                                                    newSummary = ""
                                                    newNotes = ""
                                                },
                                                variant = PillVariant.Outlined,
                                                height = 44.dp,
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.Add,
                                                        contentDescription = null,
                                                        tint = NoveluneColors.Primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                    }
                                }
                            )
                        }

                        // Free notes card with counter + debounced autosave
                        Spacer(Modifier.height(8.dp))
                        SectionLabel("Free notes")
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { input ->
                                if (input.length <= 1000) {
                                    notesText = input
                                    notesRevision++
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Keep loose ideas, reminders and snippets for this book…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
                            minLines = 4,
                            maxLines = 8,
                            shape = NoveluneShapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NoveluneColors.Primary,
                                unfocusedBorderColor = NoveluneColors.Outline,
                                focusedContainerColor = NoveluneColors.SurfaceContainer,
                                unfocusedContainerColor = NoveluneColors.SurfaceContainer,
                                focusedTextColor = NoveluneColors.OnSurface,
                                unfocusedTextColor = NoveluneColors.OnSurface,
                                cursorColor = NoveluneColors.Primary
                            )
                        )
                        Text(
                            text = "${notesText.length}/1000",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextDim,
                            modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                        )
                        Spacer(Modifier.height(28.dp))
                    }

                    Box(modifier = Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
                        PillButton(
                            text = "Read Story Bible",
                            onClick = {
                                scope.launch {
                                    if (notesRevision > 0) repository.prefs.setBibleNotes(bookId, notesText.take(1000))
                                }
                                showReader = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            height = 54.dp,
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.OnPrimary, modifier = Modifier.size(20.dp))
                            }
                        )
                    }
                }
            } else {
                ReaderMode(
                    entries = entries,
                    notes = notesText,
                    onClose = { showReader = false }
                )
            }
        }

        if (pendingDeleteEntryId != null) {
            ConfirmDeleteDialog(
                title = "Delete this entry?",
                message = "This deletes this Story Bible entry and its notes.",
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
private fun EditableField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    colors: androidx.compose.material3.TextFieldColors,
    modifier: Modifier = Modifier,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label, style = NoveluneTypography.labelMedium) },
        placeholder = { Text(label, style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
        minLines = minLines,
        shape = NoveluneShapes.small,
        colors = colors,
        textStyle = TextStyle(fontSize = 15.sp, color = NoveluneColors.OnSurface)
    )
}

@Composable
private fun ReaderMode(
    entries: List<BibleEntry>,
    notes: String,
    onClose: () -> Unit
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scroll)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconPill("Back to editing", onClick = onClose, size = 46.dp, shape = RoundedCornerShape(percent = 50)) {
                Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back to editing", tint = NoveluneColors.OnSurface)
            }
            Spacer(Modifier.width(12.dp))
            Text("Story Bible", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))

        StoryBibleIllustration(modifier = Modifier.fillMaxWidth().height(130.dp))
        Spacer(Modifier.height(10.dp))

        SECTIONS.forEach { section ->
            val sectionEntries = entries.filter { it.type == section.type }.sortedBy { it.sortOrder }
            if (sectionEntries.isNotEmpty()) {
                Text(section.title, style = NoveluneTypography.titleLarge, color = NoveluneColors.Primary, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
                AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        sectionEntries.forEachIndexed { idx, entry ->
                            if (idx > 0) Spacer(Modifier.height(14.dp))
                            Text(entry.title.ifBlank { "Untitled" }, style = NoveluneTypography.titleMedium, color = NoveluneColors.OnSurface)
                            if (entry.summary.isNotBlank()) {
                                Text(entry.summary, style = NoveluneTypography.bodyLarge, color = NoveluneColors.OnSurface.copy(alpha = 0.88f), modifier = Modifier.padding(top = 4.dp))
                            }
                            if (entry.notes.isNotBlank()) {
                                Text(entry.notes, style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
        }

        Text("Free notes", style = NoveluneTypography.titleLarge, color = NoveluneColors.Primary, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = notes.ifBlank { "No free notes written for this book yet." },
                    style = NoveluneTypography.bodyLarge,
                    color = if (notes.isBlank()) NoveluneColors.TextDim else NoveluneColors.OnSurface
                )
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}
