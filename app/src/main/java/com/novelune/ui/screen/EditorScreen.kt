package com.novelune.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.Genre
import com.novelune.domain.model.countWords
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.StatusChip
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.SquircleShapeInstance
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import java.io.File
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/** Editor — distraction-free serif page, autosave, toolbar, reader preview. */
@Composable
fun EditorScreen(
    repository: NoveluneRepository,
    bookId: Long,
    onBack: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenBible: () -> Unit
) {
    val viewModel: EditorViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository, bookId) { AppViewModelFactory(repository, bookId) }
    )
    val book by viewModel.book.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    val activeChapter by viewModel.activeChapter.collectAsState()
    val savedFlash by viewModel.savedFlash.collectAsState()
    val penName by repository.prefs.penName.collectAsState(initial = "")

    val coroutineScope = remember { CoroutineScope(Dispatchers.IO) }

    var showChaptersSheet by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }
    var pendingDeleteChapter by remember { mutableStateOf<com.novelune.domain.model.Chapter?>(null) }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }
    var underline by remember { mutableStateOf(false) }
    var centerText by remember { mutableStateOf(false) }

    val undoStack = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val redoStack = remember { androidx.compose.runtime.mutableStateListOf<String>() }

    val liveTextState = remember { mutableStateOf("") }

    // Reset the in-memory text only when the chapter identity changes
    val activeChapterKey = activeChapter?.id ?: -1L
    LaunchedEffect(activeChapterKey) {
        val ch = chapters.firstOrNull { it.id == activeChapterKey }
        liveTextState.value = ch?.content ?: ""
        undoStack.clear()
        redoStack.clear()
    }

    val words = countWords(liveTextState.value)
    val textStyle = NoveluneTypography.bodyLarge.copy(
        fontFamily = FontFamilyLiterata,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
        textDecoration = if (underline) androidx.compose.ui.text.style.TextDecoration.Underline else androidx.compose.ui.text.style.TextDecoration.None,
        textAlign = if (centerText) TextAlign.Center else TextAlign.Start,
        lineHeight = 31.sp,
        letterSpacing = 0.1.sp
    )

    val saveAnimation by animateFloatAsState(
        targetValue = if (savedFlash) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "save-pill"
    )

    Box(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp)
                .padding(top = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // top row — back / wordmark / Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(46.dp)
                        .background(NoveluneColors.SurfaceContainer, CircleShape)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = NoveluneColors.OnBackground)
                }
                Text(
                    text = "Novelune",
                    style = NoveluneTypography.titleMedium.copy(
                        fontFamily = com.novelune.ui.theme.FontFamilyFredoka,
                        color = NoveluneColors.Primary
                    ),
                    modifier = Modifier.weight(1f)
                )
                PillButton(
                    text = "Save",
                    onClick = { coroutineScope.launch { viewModel.flush() } },
                    variant = PillVariant.Secondary,
                    height = 42.dp
                )
            }

            // save flash indicator (autosave)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .background(
                            if (savedFlash) NoveluneColors.PrimaryContainer else NoveluneColors.SurfaceContainer,
                            RoundedCornerShape(100.dp)
                        )
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (savedFlash) NoveluneColors.Primary else NoveluneColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        if (savedFlash) "Saved" else "Autosaving…",
                        style = NoveluneTypography.labelMedium,
                        color = if (savedFlash) NoveluneColors.OnPrimaryContainer else NoveluneColors.TextSecondary
                    )
                }
            }

            // book header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp, 94.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClickLabel = "Change cover", enabled = book != null) {
                            if (book != null) showCoverDialog = true
                        }
                ) {
                    if (book != null) {
                        BookCover(
                            book = book!!,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .size(24.dp)
                                .background(NoveluneColors.Primary, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = "Change cover", tint = NoveluneColors.OnPrimary, modifier = Modifier.size(14.dp).padding(4.dp))
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().background(NoveluneColors.SurfaceContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = NoveluneColors.TextDim)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    InlineBookTitle(
                        title = book?.title ?: "",
                        onChange = { viewModel.updateBookTitle(it) }
                    )
                    Text(
                        text = "by ${penName.ifBlank { "your pen name" }}",
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    GenreChip(
                        genre = book?.genre ?: Genre.Fantasy,
                        onSelect = { genre -> viewModel.updateGenre(genre) }
                    )
                }
            }

            // formatting toolbar
            FormatToolbar(
                bold = bold,
                italic = italic,
                underline = underline,
                center = centerText,
                onBold = { bold = !bold },
                onItalic = { italic = !italic },
                onUnderline = { underline = !underline },
                onCenter = { centerText = !centerText },
                onUndo = {
                    if (undoStack.isNotEmpty()) {
                        val prev = undoStack.removeLast()
                        redoStack.add(liveTextState.value)
                        liveTextState.value = prev
                        viewModel.onContentChanged(prev)
                    }
                },
                onRedo = {
                    if (redoStack.isNotEmpty()) {
                        val next = redoStack.removeLast()
                        undoStack.add(liveTextState.value)
                        liveTextState.value = next
                        viewModel.onContentChanged(next)
                    }
                },
                enabled = activeChapter != null
            )

            // chapter title
            Text(
                text = activeChapter?.title ?: "Untitled chapter",
                style = NoveluneTypography.headlineMedium.copy(lineHeight = 30.sp),
                color = NoveluneColors.OnBackground,
                maxLines = 2
            )

            // editor canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                BasicEditor(
                    text = liveTextState.value,
                    textStyle = textStyle,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    onTextChanged = { newValue ->
                        val prev = liveTextState.value
                        if (prev != newValue) {
                            if (undoStack.size <= 30 && prev.isNotBlank()) undoStack.add(prev)
                            redoStack.clear()
                        }
                        liveTextState.value = newValue
                        viewModel.onContentChanged(newValue)
                    }
                )
                Box(modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$words ${if (words == 1) "word" else "words"}", style = NoveluneTypography.labelMedium, color = NoveluneColors.OnBackground)
                    }
                }
            }

            // bottom bar — rows so nothing is clipped on narrow screens
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillButton(
                    text = "Chapters",
                    onClick = { showChaptersSheet = true },
                    variant = PillVariant.Secondary,
                    height = 48.dp,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.Primary) }
                )
                PillButton(
                    text = "Preview",
                    onClick = { showPreview = true },
                    variant = PillVariant.Ghost,
                    height = 48.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp)) {
                PillButton(
                    text = "New chapter",
                    onClick = { viewModel.addChapter() },
                    height = 48.dp,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.Primary) }
                )
            }
        }
    }

    if (showChaptersSheet) {
        ChaptersSheet(
            chapters = chapters,
            activeId = activeChapter?.id,
            onSelect = { ch ->
                viewModel.selectChapter(ch.id)
                showChaptersSheet = false
            },
            onAdd = { viewModel.addChapter() },
            onDelete = { ch -> pendingDeleteChapter = ch },
            onClose = { showChaptersSheet = false }
        )
    }

    if (pendingDeleteChapter != null) {
        com.novelune.ui.components.ConfirmDeleteDialog(
            title = "Delete this chapter?",
            message = "This deletes “${pendingDeleteChapter?.title ?: "this chapter"}” and its content. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                val ch = pendingDeleteChapter
                pendingDeleteChapter = null
                if (ch != null) viewModel.deleteChapter(ch.id)
            },
            onDismiss = { pendingDeleteChapter = null }
        )
    }

    if (showPreview) {
        PreviewSheet(
            chapter = activeChapter,
            text = liveTextState.value,
            bold = bold,
            italic = italic,
            underline = underline,
            center = centerText,
            onClose = { showPreview = false }
        )
    }

    if (showCoverDialog && book != null) {
        CoverStudioDialog(
            title = book!!.title,
            defaultGenre = book!!.genre,
            initialKind = book!!.coverKind,
            initialImagePath = book!!.coverImagePath,
            initialColor = book!!.coverColor,
            initialEffect = book!!.coverEffect,
            initialText = book!!.coverText,
            initialTextColor = book!!.coverTextColor,
            onSave = { kind, imagePath, color, effect, text, textColor ->
                showCoverDialog = false
                val old = book!!.coverImagePath
                coroutineScope.launch {
                    repository.updateBookCover(bookId, kind, imagePath, color, effect, text, textColor)
                    if (old != null && old != imagePath) File(old).delete()
                }
            },
            onClose = { showCoverDialog = false }
        )
    }
}

@Composable
private fun GenreChip(
    genre: Genre,
    onSelect: (Genre) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .height(40.dp)
                .background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))
                .clickable(onClickLabel = "Select genre") { expanded = true }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = NoveluneColors.TextSecondary, modifier = Modifier.size(14.dp))
            Text(genre.displayName, style = NoveluneTypography.labelLarge, color = NoveluneColors.OnBackground)
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = NoveluneColors.TextSecondary, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Genre.entries.forEach { g ->
                DropdownMenuItem(
                    text = { Text(g.displayName, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
                    onClick = {
                        onSelect(g)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun FormatToolbar(
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    center: Boolean,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onUnderline: () -> Unit,
    onCenter: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NoveluneColors.SurfaceContainer, RoundedCornerShape(18.dp))
            .padding(vertical = 6.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FormatIcon(Icons.Rounded.Undo, "Undo", enabled) { onUndo() }
        FormatIcon(Icons.Rounded.Redo, "Redo", enabled) { onRedo() }
        Spacer(Modifier.width(4.dp))
        Box(modifier = Modifier.width(1.dp).height(22.dp).background(NoveluneColors.Outline))
        Spacer(Modifier.width(4.dp))
        FormatLetter("B", "Bold", bold, enabled) { onBold() }
        FormatLetter("I", "Italic", italic, enabled) { onItalic() }
        FormatLetter("U", "Underline", underline, enabled) { onUnderline() }
        Spacer(Modifier.width(4.dp))
        Box(modifier = Modifier.width(1.dp).height(22.dp).background(NoveluneColors.Outline))
        Spacer(Modifier.width(4.dp))
        FormatLetter("≡", "Center", center, enabled) { onCenter() }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun FormatLetter(letter: String, label: String, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) NoveluneColors.Primary else Color.Transparent)
            .clickable(enabled = enabled, onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            letter,
            style = NoveluneTypography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontStyle = if (letter == "I") androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
                textDecoration = if (letter == "U") androidx.compose.ui.text.style.TextDecoration.Underline else androidx.compose.ui.text.style.TextDecoration.None
            ),
            color = if (active) NoveluneColors.OnPrimary else NoveluneColors.TextSecondary
        )
    }
}

@Composable
private fun FormatIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    bold: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (bold) NoveluneColors.Primary else Color.Transparent)
            .clickable(enabled = enabled, onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (bold) NoveluneColors.OnPrimary else NoveluneColors.TextSecondary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun InlineBookTitle(title: String, onChange: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var text by remember(title) { mutableStateOf(title) }
    if (editing) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                onChange(it)
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                focusedTextColor = NoveluneColors.OnBackground,
                unfocusedTextColor = NoveluneColors.OnBackground
            ),
            textStyle = TextStyle(fontFamily = NoveluneTypography.titleMedium.fontFamily, fontSize = 16.sp)
        )
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title.ifBlank { "Untitled" },
                style = NoveluneTypography.titleMedium,
                color = NoveluneColors.OnBackground,
                maxLines = 1,
                modifier = Modifier.clickable(onClickLabel = "Title") { editing = true }
            )
            Icon(
                Icons.Rounded.Edit,
                contentDescription = "Edit title",
                tint = NoveluneColors.TextSecondary,
                modifier = Modifier.size(14.dp).padding(start = 6.dp).clickable(onClickLabel = "Edit") { editing = true }
            )
        }
    }
}

@Composable
private fun BasicEditor(
    text: String,
    textStyle: TextStyle,
    modifier: Modifier,
    onTextChanged: (String) -> Unit
) {
    BasicTextField(
        value = text,
        onValueChange = onTextChanged,
        modifier = modifier
            .background(NoveluneColors.Surface, RoundedCornerShape(20.dp))
            .border(1.dp, NoveluneColors.OutlineVariant, RoundedCornerShape(20.dp))
            .padding(16.dp),
        textStyle = textStyle,
        cursorBrush = SolidColor(NoveluneColors.Primary),
        singleLine = false,
        decorationBox = { innerTextField ->
            if (text.isEmpty()) {
                Text("Start writing…", style = textStyle, color = NoveluneColors.TextDim)
            }
            innerTextField()
        }
    )
}

@Composable
private fun ChaptersSheet(
    chapters: List<Chapter>,
    activeId: Long?,
    onSelect: (Chapter) -> Unit,
    onAdd: () -> Unit,
    onDelete: (Chapter) -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(NoveluneColors.SurfaceContainer, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .padding(horizontal = 22.dp, vertical = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Chapters", style = NoveluneTypography.titleLarge, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
                    IconButton(onClick = onAdd, modifier = Modifier.size(44.dp).background(NoveluneColors.Primary, CircleShape)) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add chapter", tint = NoveluneColors.OnPrimary)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(44.dp).background(NoveluneColors.SurfaceContainerHigh, CircleShape)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = NoveluneColors.TextSecondary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    chapters.forEach { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClickLabel = ch.title) { onSelect(ch) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("${chapterNumber(chapters, ch)}", style = NoveluneTypography.labelMedium, color = NoveluneColors.TextDim, modifier = Modifier.width(28.dp))
                            Text(ch.title, style = NoveluneTypography.bodyLarge, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f), maxLines = 2)
                            StatusChip(ch.status)
                            IconButton(onClick = { onDelete(ch) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete chapter", tint = NoveluneColors.TextDim, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (chapters.isEmpty()) {
                        Text("No chapters yet", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim, modifier = Modifier.padding(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewSheet(
    chapter: Chapter?,
    text: String,
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    center: Boolean,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxSize().background(NoveluneColors.Background).padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.size(44.dp).background(NoveluneColors.SurfaceContainerHigh, CircleShape)) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = NoveluneColors.OnBackground)
                }
                Spacer(Modifier.width(10.dp))
                Text("Preview", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                Text(
                    text = chapter?.title ?: "Untitled",
                    style = NoveluneTypography.headlineLarge,
                    color = NoveluneColors.OnBackground
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = text,
                    style = NoveluneTypography.bodyLarge.copy(
                        fontFamily = FontFamilyLiterata,
                        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
                        fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
                        textDecoration = if (underline) androidx.compose.ui.text.style.TextDecoration.Underline else androidx.compose.ui.text.style.TextDecoration.None,
                        textAlign = if (center) TextAlign.Center else TextAlign.Start,
                        letterSpacing = 0.2.sp,
                        lineHeight = 30.sp
                    ),
                    color = NoveluneColors.OnBackground
                )
            }
        }
    }
}

private fun chapterNumber(chapters: List<Chapter>, ch: Chapter): Int =
    chapters.sortedBy { it.sortOrder }.indexOf(ch) + 1
