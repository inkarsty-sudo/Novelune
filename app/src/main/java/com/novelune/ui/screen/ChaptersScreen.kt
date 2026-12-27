package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.Orientation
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.countWords
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.AuroraBackdrop
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.StatusChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.EditorViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.width

/** Chapters list — add/rename/delete/reorder chapters for a book. */
@Composable
fun ChaptersScreen(
    repository: NoveluneRepository,
    bookId: Long,
    onBack: () -> Unit,
    onOpenEditor: () -> Unit
) {
    val viewModel: EditorViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository, bookId) { AppViewModelFactory(repository, bookId) }
    )
    val chapters by viewModel.chapters.collectAsState()
    val book by viewModel.book.collectAsState()

    var editingId by remember { mutableStateOf<Long?>(null) }
    var editingTitle by remember { mutableStateOf("") }
    var draggedId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    var pendingDeleteChapterId by remember { mutableStateOf<Long?>(null) }

    val listOfChapters = chapters.sortedBy { it.sortOrder }

    Box(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
        AuroraBackdrop(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.TopCenter),
            strength = 0.12f
        )
    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconPill("Back", onClick = onBack, size = 46.dp, shape = RoundedCornerShape(100.dp)) {
                Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null, tint = NoveluneColors.OnBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(book?.title ?: "", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground, maxLines = 1)
                val totalWords = listOfChapters.sumOf { countWords(it.content) }
                Text(
                    "${chapters.size} ${if (chapters.size == 1) "chapter" else "chapters"}" +
                        " · ${java.text.NumberFormat.getIntegerInstance().format(totalWords)} words",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextSecondary
                )
            }
            IconPill("Add chapter", onClick = { viewModel.addChapter() }, size = 46.dp, shape = RoundedCornerShape(100.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.Primary)
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            if (listOfChapters.isEmpty()) {
                EmptyChapters(
                    onAdd = { viewModel.addChapter() }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    listOfChapters.forEachIndexed { index, ch ->
                        val isDragging = draggedId == ch.id
                        ChapterRow(
                            chapter = ch,
                            index = index,
                            rowHeight = 92.dp,
                            isDragging = isDragging,
                            isEditing = editingId == ch.id,
                            editingTitle = editingTitle,
                            dragOffset = if (isDragging) dragOffset else 0f,
                            onStartEdit = {
                                editingId = ch.id
                                editingTitle = ch.title
                            },
                            onTitleChange = {
                                editingTitle = it
                                viewModel.updateChapterMeta(ch.id, it, ch.status)
                            },
                            onFinishEdit = { editingId = null },
                            onStatusClick = { next ->
                                viewModel.setChapterStatus(ch.id, next)
                            },
                            onDelete = { pendingDeleteChapterId = ch.id },
                            onDragDelta = { delta ->
                                dragOffset += delta
                                draggedId = ch.id
                            },
                            onDragEnd = { finalOffset ->
                                val shift = (finalOffset / 92f).toInt()
                                draggedId = null
                                dragOffset = 0f
                                if (shift != 0) {
                                    val newOrder = listOfChapters.toMutableList()
                                    val row = newOrder.removeAt(index)
                                    val target = (index + shift).coerceIn(0, newOrder.size)
                                    newOrder.add(target, row)
                                    viewModel.reorderChapters(newOrder.map { it.id })
                                }
                            }
                        )
                    }
                }
            }
        }

        if (pendingDeleteChapterId != null) {
            com.novelune.ui.components.ConfirmDeleteDialog(
                title = "Delete this chapter?",
                message = "This deletes the chapter and its content. This cannot be undone.",
                confirmLabel = "Delete",
                onConfirm = {
                    val id = pendingDeleteChapterId
                    pendingDeleteChapterId = null
                    if (id != null) viewModel.deleteChapter(id)
                },
                onDismiss = { pendingDeleteChapterId = null }
            )
        }

        PillButton(
            text = "Back to writing",
            onClick = onOpenEditor,
            modifier = Modifier.fillMaxWidth(),
            height = 54.dp
        )
        Spacer(Modifier.height(20.dp))
    }
    }
}

private fun nextStatus(s: ChapterStatus): ChapterStatus = when (s) {
    ChapterStatus.Draft -> ChapterStatus.Revision
    ChapterStatus.Revision -> ChapterStatus.Done
    ChapterStatus.Done -> ChapterStatus.Draft
}

@Composable
private fun EmptyChapters(onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("No chapters yet", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
        Text("Add your first chapter to start writing", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(14.dp))
        PillButton("Add a chapter", onClick = onAdd)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChapterRow(
    chapter: Chapter,
    index: Int,
    rowHeight: androidx.compose.ui.unit.Dp,
    isDragging: Boolean,
    isEditing: Boolean,
    editingTitle: String,
    dragOffset: Float,
    onStartEdit: () -> Unit,
    onTitleChange: (String) -> Unit,
    onFinishEdit: () -> Unit,
    onStatusClick: (ChapterStatus) -> Unit,
    onDelete: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit
) {
    val draggableState = rememberDraggableState { delta ->
        onDragDelta(delta)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .draggable(
                state = draggableState,
                orientation = Orientation.Vertical,
                enabled = !isEditing,
                onDragStopped = { _ -> onDragEnd(dragOffset) }
            )
            .offset { IntOffset(0, if (isDragging) kotlin.math.round(dragOffset).toInt() else 0) }
            .then(if (isDragging) Modifier.scale(1.02f) else Modifier)
    ) {
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            background = if (isDragging) NoveluneColors.SurfaceContainerHigh else NoveluneColors.SurfaceContainer
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}", style = NoveluneTypography.labelMedium, color = NoveluneColors.TextDim, modifier = Modifier.width(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (isEditing) {
                            OutlinedTextField(
                                value = editingTitle,
                                onValueChange = onTitleChange,
                                trailingIcon = {
                                    IconButton(onClick = onFinishEdit) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Done", tint = NoveluneColors.Primary)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NoveluneColors.Primary,
                                    unfocusedBorderColor = NoveluneColors.Outline,
                                    focusedContainerColor = NoveluneColors.Surface,
                                    unfocusedContainerColor = NoveluneColors.Surface,
                                    focusedTextColor = NoveluneColors.OnBackground,
                                    unfocusedTextColor = NoveluneColors.OnBackground
                                )
                            )
                        } else {
                            Text(
                                text = chapter.title,
                                style = NoveluneTypography.titleSmall,
                                color = NoveluneColors.OnBackground,
                                maxLines = 1,
                                modifier = Modifier.clickable(onClickLabel = "Edit chapter") { onStartEdit() }
                            )
                        }
                        Text(
                            text = "${countWords(chapter.content)} words",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextDim,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    StatusChip(chapter.status, modifier = Modifier.clickable(onClickLabel = "Change status") { onStatusClick(nextStatus(chapter.status)) })
                    Spacer(Modifier.size(6.dp))
                    IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = NoveluneColors.TextDim, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
