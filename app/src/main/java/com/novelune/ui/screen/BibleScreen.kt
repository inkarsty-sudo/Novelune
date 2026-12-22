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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.BibleType
import com.novelune.domain.model.EntryField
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

/** Story Bible — collapsible sections; each entry opens on its own page. */
@Composable
fun BibleScreen(
    repository: NoveluneRepository,
    bookId: Long,
    onBack: () -> Unit,
    onOpenEntry: (Long) -> Unit,
    onOpenTimeline: () -> Unit
) {
    val viewModel: BibleViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository, bookId) { AppViewModelFactory(repository, bookId) }
    )
    val entries by viewModel.entries.collectAsState()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var showReader by remember { mutableStateOf(false) }
    var pendingDeleteEntryId by remember { mutableStateOf<Long?>(null) }
    var notesText by remember { mutableStateOf("") }
    LaunchedEffect(bookId) {
        notesText = repository.prefs.bibleNotes(bookId).first()
    }

    Column(
        modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)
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

                Spacer(Modifier.height(14.dp))
                AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = onOpenTimeline) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(NoveluneColors.PrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Timeline, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Timeline", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
                            Text(
                                "What happens, in the order it happens.",
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.TextSecondary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = NoveluneColors.TextSecondary)
                    }
                }

                BIBLE_SECTIONS.forEach { section ->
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
                                    AppCard(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        background = NoveluneColors.Surface
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClickLabel = "Open ${entry.title}") { onOpenEntry(entry.id) }
                                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                                                if (entry.summary.isNotBlank()) {
                                                    Text(
                                                        entry.summary,
                                                        style = NoveluneTypography.bodySmall,
                                                        color = NoveluneColors.TextSecondary,
                                                        maxLines = 3,
                                                        modifier = Modifier.padding(top = 4.dp)
                                                    )
                                                }
                                            }
                                            if (entry.status.isNotBlank()) EntryStatusPill(entry.status)
                                            IconButton(onClick = { pendingDeleteEntryId = entry.id }, modifier = Modifier.size(40.dp)) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete ${entry.title}", tint = NoveluneColors.TextDim, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                PillButton(
                                    text = "Add ${section.singular}",
                                    onClick = { viewModel.addEntry(section.type, onOpenEntry) },
                                    variant = com.novelune.ui.components.PillVariant.Outlined,
                                    colors = com.novelune.ui.components.PillColors.outlined(),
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
                message = "This deletes the entry, its relationships and its links to chapters and events. " +
                    "Your chapters and events stay. This cannot be undone.",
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

        BIBLE_SECTIONS.forEach { section ->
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
                            (listOf(EntryField("Also called", entry.aliases), EntryField("Status", entry.status)) + entry.fields)
                                .filter { it.value.isNotBlank() }
                                .forEach { field ->
                                    Text(
                                        "${field.label}: ${field.value}",
                                        style = NoveluneTypography.bodySmall,
                                        color = NoveluneColors.TextSecondary,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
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
