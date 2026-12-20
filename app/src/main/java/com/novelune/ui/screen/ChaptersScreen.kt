package com.novelune.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.countWords
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.StatusChip
import com.novelune.ui.components.pressClickable
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.EditorViewModel
import java.text.NumberFormat
import kotlin.math.roundToInt

/** Chapters list — add, rename, set status, reorder and delete chapters for a book. */
@Composable
fun ChaptersScreen(
    repository: NoveluneRepository,
    bookId: Long,
    onBack: () -> Unit,
    onOpenEditor: () -> Unit
) {
    val viewModel: EditorViewModel = viewModel(
        factory = remember(repository, bookId) { AppViewModelFactory(repository, bookId) }
    )
    val chapters by viewModel.chapters.collectAsState()
    val book by viewModel.book.collectAsState()
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current

    var editingId by remember { mutableStateOf<Long?>(null) }
    var editingTitle by remember { mutableStateOf("") }
    var draggedId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    var pendingDeleteChapter by remember { mutableStateOf<Chapter?>(null) }

    val listOfChapters = chapters.sortedBy { it.sortOrder }
    val slotDp = 100.dp
    val slotPx = with(density) { slotDp.toPx() }
    val numberFmt = remember { NumberFormat.getIntegerInstance() }

    fun finishEditing() {
        val id = editingId
        if (id != null) {
            val ch = chapters.firstOrNull { it.id == id }
            val clean = editingTitle.trim()
            if (ch != null && clean.isNotEmpty() && clean != ch.title) {
                viewModel.updateChapterMeta(ch.id, clean, ch.status)
            }
        }
        editingId = null
        focusManager.clearFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconPill("Back", onClick = onBack, size = 44.dp, shape = RoundedCornerShape(percent = 50)) {
                Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null, tint = NoveluneColors.OnSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    book?.title ?: "Chapters",
                    style = NoveluneTypography.titleLarge.copy(fontFamily = FontFamilyLiterata),
                    color = NoveluneColors.OnBackground,
                    maxLines = 1
                )
                val totalWords = listOfChapters.sumOf { countWords(it.content) }
                Text(
                    "${chapters.size} ${if (chapters.size == 1) "chapter" else "chapters"} · ${numberFmt.format(totalWords)} words",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextSecondary
                )
            }
            IconPill(
                "Add chapter",
                onClick = { viewModel.addChapter() },
                size = 44.dp,
                shape = RoundedCornerShape(percent = 50),
                colors = PillColors(NoveluneColors.Primary, NoveluneColors.OnPrimary)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimary)
            }
        }

        Spacer(Modifier.height(18.dp))

        Box(modifier = Modifier.weight(1f)) {
            if (listOfChapters.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(NoveluneColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("An unopened manuscript", style = NoveluneTypography.titleLarge.copy(fontFamily = FontFamilyLiterata), color = NoveluneColors.OnBackground)
                    Text(
                        "Add your first chapter to start writing.\nDrag the handle on a row to reorder.",
                        style = NoveluneTypography.bodyMedium,
                        color = NoveluneColors.TextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Spacer(Modifier.height(20.dp))
                    PillButton("Add a chapter", onClick = { viewModel.addChapter() }, height = 50.dp)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp)
                ) {
                    listOfChapters.forEachIndexed { index, ch ->
                        val isDragging = draggedId == ch.id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(slotDp)
                                .zIndex(if (isDragging) 2f else 0f)
                                .offset { IntOffset(0, if (isDragging) dragOffset.roundToInt() else 0) }
                        ) {
                            ChapterRow(
                                chapter = ch,
                                index = index,
                                isDragging = isDragging,
                                isEditing = editingId == ch.id,
                                editingTitle = editingTitle,
                                onStartEdit = {
                                    editingId = ch.id
                                    editingTitle = ch.title
                                },
                                onTitleChange = { editingTitle = it },
                                onFinishEdit = { finishEditing() },
                                onStatusSelect = { next ->
                                    viewModel.setChapterStatus(ch.id, next)
                                },
                                onDelete = { pendingDeleteChapter = ch },
                                onOpenInEditor = {
                                    finishEditing()
                                    viewModel.selectChapter(ch.id)
                                    onOpenEditor()
                                },
                                onDragDelta = { delta ->
                                    if (editingId == null) {
                                        dragOffset += delta
                                        draggedId = ch.id
                                    }
                                },
                                onDragEnd = {
                                    val shift = (dragOffset / slotPx).roundToInt()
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
                    Text(
                        "Tap a chapter title to open it in the editor.",
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextDim,
                        modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
                    )
                }
            }
        }

        pendingDeleteChapter?.let { ch ->
            ConfirmDeleteDialog(
                title = "Delete this chapter?",
                message = "This permanently deletes “${ch.title}” and its ${ch.wordCount()} words.",
                confirmLabel = "Delete",
                isDestructive = true,
                onConfirm = {
                    pendingDeleteChapter = null
                    viewModel.deleteChapter(ch.id)
                },
                onDismiss = { pendingDeleteChapter = null }
            )
        }

        PillButton(
            text = "Back to writing",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            height = 54.dp
        )
    }
}

@Composable
private fun ChapterRow(
    chapter: Chapter,
    index: Int,
    isDragging: Boolean,
    isEditing: Boolean,
    editingTitle: String,
    onStartEdit: () -> Unit,
    onTitleChange: (String) -> Unit,
    onFinishEdit: () -> Unit,
    onStatusSelect: (ChapterStatus) -> Unit,
    onDelete: () -> Unit,
    onOpenInEditor: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val draggableState = rememberDraggableState { delta -> onDragDelta(delta) }
    val scale by animateFloatAsState(if (isDragging) 1.02f else 1f, MotionTokens.enter(200), label = "row-scale")
    var statusMenu by remember { mutableStateOf(false) }

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .scale(scale),
        background = if (isDragging) NoveluneColors.SurfaceContainerHigh else NoveluneColors.SurfaceContainer,
        shape = NoveluneShapes.medium,
        onClick = if (isEditing) null else ({ onOpenInEditor() })
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.width(34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (isDragging) NoveluneColors.Primary else NoveluneColors.SurfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${index + 1}",
                        style = NoveluneTypography.labelMedium,
                        color = if (isDragging) NoveluneColors.OnPrimary else NoveluneColors.TextSecondary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                if (isEditing) {
                    OutlinedTextField(
                        value = editingTitle,
                        onValueChange = onTitleChange,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onFinishEdit() }),
                        singleLine = true,
                        shape = NoveluneShapes.small,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NoveluneColors.Primary,
                            unfocusedBorderColor = NoveluneColors.Outline,
                            focusedContainerColor = NoveluneColors.Surface,
                            unfocusedContainerColor = NoveluneColors.Surface,
                            focusedTextColor = NoveluneColors.OnSurface,
                            unfocusedTextColor = NoveluneColors.OnSurface
                        ),
                        trailingIcon = {
                            IconButton(onClick = onFinishEdit) {
                                Icon(Icons.Rounded.Check, contentDescription = "Save title", tint = NoveluneColors.Primary)
                            }
                        }
                    )
                } else {
                    Text(
                        text = chapter.title,
                        style = NoveluneTypography.titleSmall.copy(fontFamily = FontFamilyLiterata),
                        color = NoveluneColors.OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${chapter.wordCount()} words",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Box {
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clickable(onClickLabel = "Change status") { statusMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    StatusChip(chapter.status)
                }
                DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                    ChapterStatus.entries.forEach { st ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    st.displayName,
                                    style = NoveluneTypography.bodyMedium,
                                    color = if (st == chapter.status) NoveluneColors.Primary else NoveluneColors.OnSurface
                                )
                            },
                            leadingIcon = {
                                if (st == chapter.status) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = NoveluneColors.Primary)
                                }
                            },
                            onClick = {
                                statusMenu = false
                                onStatusSelect(st)
                            }
                        )
                    }
                }
            }

            IconButton(
                onClick = { if (isEditing) onFinishEdit() else onStartEdit() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    if (isEditing) Icons.Rounded.Check else Icons.Rounded.Edit,
                    contentDescription = if (isEditing) "Done" else "Rename chapter",
                    tint = if (isEditing) NoveluneColors.Primary else NoveluneColors.TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete chapter", tint = NoveluneColors.DangerContent, modifier = Modifier.size(19.dp))
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        enabled = !isEditing,
                        onDragStopped = { onDragEnd() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.DragHandle,
                    contentDescription = "Drag to reorder",
                    tint = NoveluneColors.TextDim,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
