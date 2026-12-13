package com.novelune.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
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
import com.novelune.domain.model.countWords
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.StatusChip
import com.novelune.ui.components.WavyProgressBar
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel

/** Editor — distraction-free serif page, autosave, focus mode, reader preview. */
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

    var showFocus by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }
    var underline by remember { mutableStateOf(false) }
    var centerText by remember { mutableStateOf(false) }

    // real undo snapshots
    val undoStack = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val redoStack = remember { androidx.compose.runtime.mutableStateListOf<String>() }

    val liveTextState = remember { mutableStateOf("") }

    // Reset the in-memory text only when the chapter identity changes
    val activeChapterKey = activeChapter?.id ?: -1L
    LaunchedEffect(activeChapterKey) {
        val ch = chapters.firstOrNull { it.id == activeChapterKey }
        liveTextState.value = ch?.content ?: ""
    }

    val words = countWords(liveTextState.value)
    val textStyle = NoveluneTypography.bodyLarge.copy(
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        textAlign = if (centerText) TextAlign.Center else TextAlign.Start,
        lineHeight = 31.sp,
        letterSpacing = 0.1.sp
    )

    Box(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
        // distraction-free editor surface
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp).padding(top = 48.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!showFocus) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconPill("Back", onClick = onBack, size = 46.dp, shape = RoundedCornerShape(100.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null, tint = NoveluneColors.OnBackground)
                    }
                    AppCard(modifier = Modifier.size(46.dp), background = NoveluneColors.SurfaceContainer) {
                        BookCover(
                            motif = book?.coverMotif ?: com.novelune.domain.model.CoverMotif.MoonCastle,
                            seed = book?.coverSeed ?: 7,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        InlineBookTitle(
                            title = book?.title ?: "",
                            onChange = { viewModel.updateBookTitle(it) }
                        )
                        Text(
                            text = book?.genre?.displayName ?: "",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextSecondary
                        )
                    }
                    FormatToggleButton(Icons.Rounded.LightMode) { showFocus = true }
                }
            }

            // autosave save pill
            val saveAnimation by animateFloatAsState(
                targetValue = if (savedFlash) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
                label = "save-pill"
            )
            if (!showFocus) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val targetSize = androidx.compose.ui.unit.Dp(48.dp.value + saveAnimation * 6.dp.value)
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .background(
                                if (savedFlash) NoveluneColors.PrimaryContainer else NoveluneColors.SurfaceContainerHigh,
                                RoundedCornerShape(100.dp)
                            )
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (savedFlash) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp))
                            Text("Saved", style = NoveluneTypography.labelMedium, color = NoveluneColors.OnPrimaryContainer)
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = NoveluneColors.TextSecondary, modifier = Modifier.size(18.dp))
                            Text("Autosaving…", style = NoveluneTypography.labelMedium, color = NoveluneColors.TextSecondary)
                        }
                    }
                }
            }

            // formatting toolbar (floating)
            if (!showFocus) {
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
                        if (undoStack.value.isNotEmpty()) {
                            val prev = undoStack.value.removeLast()
                            redoStack.value += liveTextState.value
                            liveTextState.value = prev
                            viewModel.onContentChanged(prev)
                        }
                    },
                    onRedo = {
                        if (redoStack.value.isNotEmpty()) {
                            val next = redoStack.value.removeLast()
                            undoStack.value += liveTextState.value
                            liveTextState.value = next
                            viewModel.onContentChanged(next)
                        }
                    },
                    enabled = activeChapter != null
                )
            }

            // editor canvas
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = if (showFocus) 40.dp else 0.dp)
            ) {
                Text(
                    text = activeChapter?.title ?: "Untitled chapter",
                    style = NoveluneTypography.headlineMedium.copy(lineHeight = 34.sp),
                    color = NoveluneColors.OnBackground,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                BasicEditor(
                    text = liveTextState.value,
                    textStyle = textStyle,
                    modifier = Modifier.weight(1f),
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
            }

            // word-count pill
            if (!showFocus) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
                    Row(
                        modifier = Modifier
                            .background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$words ${if (words == 1) "word" else "words"}", style = NoveluneTypography.labelMedium, color = NoveluneColors.OnBackground)
                    }
                }
            }

            // bottom bar
            if (!showFocus) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(text = "Chapters", onClick = { showChaptersSheet = true }, variant = com.novelune.ui.components.PillVariant.Secondary, height = 48.dp, leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.Primary) })
                    PillButton(text = "Preview", onClick = { showPreview = true }, variant = com.novelune.ui.components.PillVariant.Ghost, height = 48.dp)
                    Spacer(Modifier.weight(1f))
                    PillButton(
                        text = "Continue writing",
                        onClick = { /* stay in editor */ },
                        height = 48.dp,
                        modifier = Modifier.weight(1.4f)
                    )
                }
            } else {
                // focus mode: exit affordance
                Box(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
                    PillChip("Exit focus", onClick = { showFocus = false }, selected = true)
                }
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
            onDelete = { ch -> viewModel.deleteChapter(ch.id) },
            onClose = { showChaptersSheet = false }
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
}

@Composable
private fun FormatToggleButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))
            .clickable(onClickLabel = "Toggle") { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = "Toggle", tint = NoveluneColors.Primary)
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
            .padding(vertical = 6.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FormatIcon(Icons.Rounded.Undo, "Undo", enabled) { onUndo() }
        FormatIcon(Icons.Rounded.Redo, "Redo", enabled) { onRedo() }
        Spacer(Modifier.width(4.dp))
        FormatTextButton("B", "Bold", bold) { onBold() }
        FormatTextButton("I", "Italic", italic) { onItalic() }
        FormatTextButton("U", "Underline", underline) { onUnderline() }
        Spacer(Modifier.width(4.dp))
        FormatTextButton("≡", "Center", center) { onCenter() }
        Spacer(Modifier.weight(1f))
        FormatIcon(Icons.Rounded.Image, "Insert image", enabled) { /* stub */ }
    }
}

@Composable
private fun FormatTextButton(letter: String, label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(if (active) NoveluneColors.Primary else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(letter, style = NoveluneTypography.labelLarge, color = if (active) NoveluneColors.OnPrimary else NoveluneColors.TextSecondary, fontFamily = NoveluneTypography.labelLarge.fontFamily, fontWeight = FontWeight.SemiBold)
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
            .clip(RoundedCornerShape(100.dp))
            .background(if (bold) NoveluneColors.Primary else androidx.compose.ui.graphics.Color.Transparent)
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
            onTrailingIconClick = {},
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = TextFieldDefaults.colors(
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
    androidx.compose.foundation.BasicTextField(
        value = text,
        onValueChange = onTextChanged,
        modifier = modifier
            .background(NoveluneColors.Surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
        textStyle = textStyle,
        cursorBrush = androidx.compose.ui.graphics.SolidColor(NoveluneColors.Primary),
        singleLine = false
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
                    .background(NoveluneColors.SurfaceContainer, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Chapters", style = NoveluneTypography.titleLarge, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
                    IconButton(onClick = onAdd, modifier = Modifier.size(44.dp).background(NoveluneColors.Primary, RoundedCornerShape(100.dp))) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add chapter", tint = NoveluneColors.OnPrimary)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(44.dp).background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = NoveluneColors.TextSecondary)
                    }
                }
                Spacer(Modifier.height(10.dp))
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
                IconButton(onClick = onClose, modifier = Modifier.size(44.dp).background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = NoveluneColors.OnBackground)
                }
                Spacer(Modifier.width(10.dp))
                Text("Preview", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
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
                        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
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
