package com.novelune.ui.screen

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.Genre
import com.novelune.domain.model.countWords
import com.novelune.domain.model.customGenreKey
import com.novelune.domain.model.genreDisplayName
import com.novelune.ui.components.AddGenreDialog
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.StatusChip
import com.novelune.ui.components.pressClickable
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.WavyProgressIndicator
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/** Deferred jump into a chapter chosen from the book-wide search panel. */
private data class ChapterJump(val chapterId: Long, val start: Int, val end: Int)

private const val UNDO_LIMIT = 50

/**
 * Editor — the page is the screen: Literata manuscript field, calm top bar with
 * chapter jump and status menus, slim right tools handle, quick format ribbon,
 * bottom tool sheets, focus mode and a plain-text honest formatting style preview.
 */
@Composable
fun EditorScreen(
    repository: NoveluneRepository,
    bookId: Long,
    onBack: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenBible: () -> Unit
) {
    val viewModel: EditorViewModel = viewModel(
        factory = remember(repository, bookId) { AppViewModelFactory(repository, bookId) }
    )
    val book by viewModel.book.collectAsState()
    val chapters by viewModel.chapters.collectAsState()
    val activeChapter by viewModel.activeChapter.collectAsState()
    val savedFlash by viewModel.savedFlash.collectAsState()
    val bibleEntries by viewModel.bibleEntries.collectAsState()
    val penName by repository.prefs.penName.collectAsState(initial = "")
    val customGenres by repository.prefs.customGenres.collectAsState(initial = emptyList())
    val textSizeSp by repository.prefs.editorTextSize.collectAsState(initial = 17f)
    val lineSpacing by repository.prefs.editorLineSpacing.collectAsState(initial = 1.85f)
    val marginDp by repository.prefs.editorMargin.collectAsState(initial = 22f)
    val chapterTags by repository.prefs.chapterTags.collectAsState(initial = emptyMap())
    val backlog by repository.prefs.bookBacklog(bookId).collectAsState(initial = emptyList())
    val bookTargets by repository.prefs.bookTargets.collectAsState(initial = emptyMap())
    val sprintHistory by repository.prefs.sprintHistory.collectAsState(initial = emptyList())
    val pomodoroDone by repository.prefs.pomodorosToday.collectAsState(initial = 0)

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    // Pomodoro clock lives here (not inside a panel) so it survives closing the panel
    val pomodoro = remember { PomodoroClock() }
    val beep = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }.getOrNull()
    }
    DisposableEffect(beep) { onDispose { beep?.release() } }
    LaunchedEffect(pomodoro.running, pomodoro.onBreak, pomodoro.workMinutes) {
        if (!pomodoro.running) return@LaunchedEffect
        while (pomodoro.running && pomodoro.remaining > 0) {
            delay(1_000)
            if (pomodoro.running) pomodoro.remaining -= 1
        }
        if (pomodoro.running) {
            beep?.startTone(ToneGenerator.TONE_PROP_ACK, 350)
            val wasWork = pomodoro.complete()
            if (wasWork) coroutineScope.launch { repository.prefs.recordPomodoro(pomodoro.workMinutes) }
        }
    }

    var activeTool by remember { mutableStateOf<EditorTool?>(null) }
    var lastTool by remember { mutableStateOf<EditorTool?>(null) }
    var showDrawer by remember { mutableStateOf(false) }
    var showParams by remember { mutableStateOf(false) }
    var focusMode by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }
    var showAddGenre by remember { mutableStateOf(false) }
    var pendingDeleteChapter by remember { mutableStateOf<Chapter?>(null) }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }
    var underline by remember { mutableStateOf(false) }
    var centerText by remember { mutableStateOf(false) }
    var pendingJump by remember { mutableStateOf<ChapterJump?>(null) }
    var chapterMenu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { mutableStateListOf<TextFieldValue>() }

    val liveTextState = remember { mutableStateOf(TextFieldValue("")) }

    fun pushUndo(snapshot: TextFieldValue) {
        undoStack.add(snapshot)
        while (undoStack.size > UNDO_LIMIT) undoStack.removeAt(0)
    }

    val activeChapterKey = activeChapter?.id ?: -1L

    // Reset the in-memory text only when the chapter identity changes (never while typing in it)
    LaunchedEffect(activeChapterKey) {
        val ch = chapters.firstOrNull { it.id == activeChapterKey }
        val content = if (ch != null) (viewModel.pendingTextFor(ch.id) ?: ch.content) else ""
        val jump = pendingJump
        liveTextState.value = if (jump != null && jump.chapterId == activeChapterKey) {
            pendingJump = null
            val s = jump.start.coerceIn(0, content.length)
            val e = jump.end.coerceIn(s, content.length)
            TextFieldValue(content, selection = TextRange(s, e))
        } else {
            TextFieldValue(content, selection = TextRange(content.length))
        }
        undoStack.clear()
        redoStack.clear()
    }

    DisposableEffect(viewModel) {
        onDispose { viewModel.flushOnExit() }
    }

    val doUndo = {
        if (undoStack.isNotEmpty()) {
            val prev = undoStack.removeAt(undoStack.lastIndex)
            redoStack.add(liveTextState.value)
            liveTextState.value = TextFieldValue(prev.text, selection = TextRange(prev.selection.start.coerceIn(0, prev.text.length), prev.selection.end.coerceIn(0, prev.text.length)))
            viewModel.onContentChanged(prev.text)
        }
    }
    val doRedo = {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.removeAt(redoStack.lastIndex)
            pushUndo(liveTextState.value)
            liveTextState.value = next
            viewModel.onContentChanged(next.text)
        }
    }

    val applyReplaceRange = { start: Int, end: Int, replacement: String ->
        val current = liveTextState.value
        pushUndo(current)
        redoStack.clear()
        val safeS = start.coerceIn(0, current.text.length)
        val safeE = end.coerceIn(safeS, current.text.length)
        val newText = current.text.substring(0, safeS) + replacement + current.text.substring(safeE)
        liveTextState.value = TextFieldValue(newText, selection = TextRange((safeS + replacement.length).coerceAtMost(newText.length)))
        viewModel.onContentChanged(newText)
    }
    val applyReplaceAll = { ranges: List<Pair<Int, Int>>, replacement: String ->
        val current = liveTextState.value
        pushUndo(current)
        redoStack.clear()
        val sb = StringBuilder()
        var last = 0
        ranges.forEach { (s, e) ->
            val safeS = s.coerceIn(last, current.text.length)
            val safeE = e.coerceIn(safeS, current.text.length)
            sb.append(current.text, last, safeS)
            sb.append(replacement)
            last = safeE
        }
        sb.append(current.text, last.coerceIn(0, current.text.length), current.text.length)
        val newText = sb.toString()
        liveTextState.value = TextFieldValue(newText, selection = TextRange(current.selection.start.coerceAtMost(newText.length)))
        viewModel.onContentChanged(newText)
    }
    val applyJump = { start: Int, end: Int ->
        val current = liveTextState.value
        val s = start.coerceIn(0, current.text.length)
        val e = end.coerceIn(s, current.text.length)
        liveTextState.value = TextFieldValue(current.text, selection = TextRange(s, e))
    }

    val words = countWords(liveTextState.value.text)
    val orderedChapters = remember(chapters) { chapters.sortedBy { it.sortOrder } }
    val chapterPos = activeChapter?.let { ch -> orderedChapters.indexOfFirst { it.id == ch.id } + 1 } ?: 0
    val currentStatus = chapters.firstOrNull { it.id == activeChapterKey }?.status
    val liveBookWords = chapters.sumOf { ch -> if (ch.id == activeChapter?.id) words else countWords(ch.content) }

    val textStyle = NoveluneTypography.bodyLarge.copy(
        color = NoveluneColors.OnBackground,
        fontFamily = FontFamilyLiterata,
        fontSize = textSizeSp.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None,
        textAlign = if (centerText) TextAlign.Center else TextAlign.Start,
        lineHeight = (textSizeSp * lineSpacing).sp,
        letterSpacing = 0.1.sp
    )

    // System back closes overlays first, then focus mode, otherwise flushes & leaves
    BackHandler {
        when {
            showCoverDialog -> showCoverDialog = false
            showPreview -> showPreview = false
            showParams -> showParams = false
            showDrawer -> showDrawer = false
            activeTool != null -> activeTool = null
            focusMode -> focusMode = false
            else -> {
                viewModel.flushOnExit()
                onBack()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NoveluneColors.Background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (!event.isCtrlPressed && !event.isMetaPressed) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.B -> { bold = !bold; true }
                        Key.I -> { italic = !italic; true }
                        Key.U -> { underline = !underline; true }
                        Key.Z -> {
                            if (event.isShiftPressed) doRedo() else doUndo()
                            true
                        }
                        Key.Y -> { doRedo(); true }
                        Key.F -> { activeTool = EditorTool.Find; true }
                        else -> false
                    }
                }
        ) {
            // Top bar — back, chapter jump dropdown, status dropdown, parameters
            AnimatedVisibility(
                visible = !focusMode,
                enter = fadeIn(MotionTokens.enter()),
                exit = fadeOut(MotionTokens.exit())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconPill("Back", onClick = {
                        focusManager.clearFocus()
                        viewModel.flushOnExit()
                        onBack()
                    }, size = 42.dp, colors = PillColors(NoveluneColors.SurfaceContainer, NoveluneColors.OnSurface)) {
                        Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null, tint = NoveluneColors.OnSurface, modifier = Modifier.size(24.dp))
                    }

                    // Chapter jump pill + DropdownMenu
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(NoveluneColors.SurfaceContainer)
                                .pressClickable(onClickLabel = "Jump to chapter") { chapterMenu = true }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (activeChapter != null) {
                                    if (chapterPos > 0) "Ch. $chapterPos · ${activeChapter?.title}" else (activeChapter?.title ?: "")
                                } else {
                                    "Chapters"
                                },
                                style = NoveluneTypography.labelLarge,
                                color = NoveluneColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 136.dp)
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = NoveluneColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(expanded = chapterMenu, onDismissRequest = { chapterMenu = false }) {
                            orderedChapters.forEachIndexed { idx, ch ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${idx + 1}. ${ch.title}",
                                            style = NoveluneTypography.bodyMedium,
                                            color = if (ch.id == activeChapterKey) NoveluneColors.Primary else NoveluneColors.OnSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    trailingIcon = if (ch.id == activeChapterKey) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                                    } else null,
                                    onClick = {
                                        chapterMenu = false
                                        focusManager.clearFocus()
                                        viewModel.selectChapter(ch.id)
                                    }
                                )
                            }
                            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).height(1.dp).background(NoveluneColors.OutlineVariant))
                            DropdownMenuItem(
                                text = { Text("All chapters & order", style = NoveluneTypography.bodyMedium, color = NoveluneColors.Primary) },
                                leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    chapterMenu = false
                                    viewModel.flushOnExit()
                                    onOpenChapters()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("New chapter", style = NoveluneTypography.bodyMedium, color = NoveluneColors.Primary) },
                                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    chapterMenu = false
                                    viewModel.addChapter()
                                }
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    if (currentStatus != null && activeChapter != null) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clickable(onClickLabel = "Chapter status") { statusMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                StatusChip(currentStatus)
                            }
                            DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                                ChapterStatus.entries.forEach { st ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                st.displayName,
                                                style = NoveluneTypography.bodyMedium,
                                                color = if (st == currentStatus) NoveluneColors.Primary else NoveluneColors.OnSurface
                                            )
                                        },
                                        trailingIcon = if (st == currentStatus) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                                        } else null,
                                        onClick = {
                                            statusMenu = false
                                            viewModel.setChapterStatus(activeChapterKey, st)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    IconPill("Parameters", onClick = {
                        focusManager.clearFocus()
                        showParams = true
                    }, size = 42.dp, colors = PillColors(NoveluneColors.SurfaceContainer, NoveluneColors.OnSurface)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = NoveluneColors.OnSurface, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Chapter title whisper above the manuscript when not in focus mode
            AnimatedVisibility(
                visible = !focusMode && activeChapter != null,
                enter = fadeIn(MotionTokens.enter()),
                exit = fadeOut(MotionTokens.exit())
            ) {
                Text(
                    text = activeChapter?.title.orEmpty(),
                    style = NoveluneTypography.titleMedium.copy(fontFamily = FontFamilyLiterata),
                    color = NoveluneColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = (marginDp.coerceAtLeast(16f) + 8f).dp).padding(top = 6.dp)
                )
            }

            // Page area: manuscript + slim right tools handle
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                BasicEditor(
                    text = liveTextState.value,
                    textStyle = textStyle,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = marginDp.dp)
                        .padding(top = 12.dp, bottom = 20.dp),
                    onTextChanged = { newValue ->
                        val prev = liveTextState.value
                        if (prev.text != newValue.text) {
                            pushUndo(prev)
                            redoStack.clear()
                            liveTextState.value = newValue
                            viewModel.onContentChanged(newValue.text)
                        } else if (prev.selection != newValue.selection || prev.composition != newValue.composition) {
                            liveTextState.value = newValue
                        }
                    }
                )

                if (!focusMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(width = 20.dp, height = 64.dp)
                            .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                            .background(NoveluneColors.SurfaceContainer)
                            .clickable(onClickLabel = "Open tools drawer") {
                                focusManager.clearFocus()
                                showDrawer = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = "Tools", tint = NoveluneColors.Primary, modifier = Modifier.size(14.dp))
                    }
                }

                // Autosave flash — non-bouncy fade
                AnimatedVisibility(
                    visible = savedFlash && !focusMode,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
                    enter = fadeIn(MotionTokens.enter()),
                    exit = fadeOut(MotionTokens.exit())
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(NoveluneColors.PrimaryContainer)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(14.dp))
                        Text("Saved", style = NoveluneTypography.labelSmall, color = NoveluneColors.OnPrimaryContainer)
                    }
                }
            }

            // Bottom format ribbon + live word count
            AnimatedVisibility(
                visible = !focusMode,
                enter = fadeIn(MotionTokens.enter()),
                exit = fadeOut(MotionTokens.exit())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FormatIcon(Icons.Rounded.Undo, "Undo", enabled = undoStack.isNotEmpty(), active = false) { doUndo() }
                    FormatIcon(Icons.Rounded.Redo, "Redo", enabled = redoStack.isNotEmpty(), active = false) { doRedo() }
                    Box(modifier = Modifier.padding(horizontal = 2.dp).width(1.dp).height(20.dp).background(NoveluneColors.OutlineVariant))
                    FormatLetter("B", "Bold text style", bold = bold, enabled = true) { bold = !bold }
                    FormatLetter("I", "Italic text style", bold = italic, italic = true) { italic = !italic }
                    FormatLetter("U", "Underlined text style", bold = underline, underline = true) { underline = !underline }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (centerText) NoveluneColors.Primary else NoveluneColors.SurfaceContainer)
                            .pressClickable(onClickLabel = "Center text style") { centerText = !centerText },
                        contentAlignment = Alignment.Center
                    ) {
                        CenterLinesIcon(tint = if (centerText) NoveluneColors.OnPrimary else NoveluneColors.TextSecondary)
                    }
                    Box(modifier = Modifier.padding(horizontal = 4.dp).width(1.dp).height(20.dp).background(NoveluneColors.OutlineVariant))
                    Text(
                        text = "$words ${if (words == 1) "word" else "words"}",
                        style = NoveluneTypography.labelMedium,
                        color = NoveluneColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        // Focus mode keeps only a quiet exit pill in the corner
        AnimatedVisibility(
            visible = focusMode,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 10.dp, end = 12.dp),
            enter = fadeIn(MotionTokens.enter()),
            exit = fadeOut(MotionTokens.exit())
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(NoveluneColors.SurfaceContainer)
                    .pressClickable(onClickLabel = "Exit focus mode") { focusMode = false }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(16.dp))
                Text("Exit focus", style = NoveluneTypography.labelSmall, color = NoveluneColors.OnSurface)
            }
        }

        // Selected tool bottom sheet (one vertical scroll inside; panels add none)
        val currentTool = activeTool
        if (currentTool != null) lastTool = currentTool
        val panelTool = currentTool ?: lastTool
        if (panelTool != null) {
            AnimatedVisibility(
                visible = currentTool != null && !focusMode,
                enter = fadeIn(MotionTokens.enter()),
                exit = fadeOut(MotionTokens.exit())
            ) {
                EditorToolPanel(
                    tool = panelTool,
                    onClose = { activeTool = null },
                    panelEnter = Modifier.animateEnterExit(
                        enter = slideInVertically(MotionTokens.enter()) { fullHeight -> fullHeight },
                        exit = slideOutVertically(MotionTokens.exit()) { fullHeight -> fullHeight }
                    )
                ) {
                    when (panelTool) {
                        EditorTool.Chapters -> ChaptersPanel(
                            chapters = chapters,
                            activeId = activeChapter?.id,
                            tags = chapterTags,
                            onSelect = { ch ->
                                focusManager.clearFocus()
                                viewModel.selectChapter(ch.id)
                                activeTool = null
                            },
                            onAdd = { viewModel.addChapter() },
                            onDelete = { ch -> pendingDeleteChapter = ch },
                            onOpenFull = {
                                activeTool = null
                                viewModel.flushOnExit()
                                onOpenChapters()
                            }
                        )

                        EditorTool.Bible -> BiblePanel(
                            entries = bibleEntries,
                            onOpenFull = {
                                activeTool = null
                                viewModel.flushOnExit()
                                onOpenBible()
                            }
                        )

                        EditorTool.Plan -> PlanPanel(repository = repository, bookId = bookId)

                        EditorTool.Spell -> SpellPanel(
                            text = liveTextState.value.text,
                            onReplace = { issue, suggestion ->
                                val current = liveTextState.value
                                val updated = replaceWordNear(current.text, issue.word, issue.offset, suggestion)
                                if (updated != current.text) {
                                    pushUndo(current)
                                    redoStack.clear()
                                    liveTextState.value = TextFieldValue(
                                        updated,
                                        selection = TextRange(current.selection.start.coerceAtMost(updated.length))
                                    )
                                    viewModel.onContentChanged(updated)
                                }
                            }
                        )

                        EditorTool.Stats -> StatsPanel(
                            repository = repository,
                            chapters = chapters,
                            liveWords = words,
                            activeChapterId = activeChapter?.id
                        )

                        EditorTool.Find -> FindPanel(
                            text = liveTextState.value.text,
                            onJump = applyJump,
                            onReplace = applyReplaceRange,
                            onReplaceAll = applyReplaceAll
                        )

                        EditorTool.Proofread -> ProofreadPanel(text = liveTextState.value.text)

                        EditorTool.Analysis -> AnalysisPanel(text = liveTextState.value.text)

                        EditorTool.Search -> SearchPanel(
                            chapters = chapters.map { ch ->
                                if (ch.id == activeChapter?.id) ch.copy(content = liveTextState.value.text) else ch
                            },
                            tags = chapterTags,
                            onOpen = { id, start, end ->
                                activeTool = null
                                if (id == activeChapterKey) {
                                    applyJump(start, end)
                                } else {
                                    pendingJump = ChapterJump(id, start, end)
                                    viewModel.selectChapter(id)
                                }
                            }
                        )

                        EditorTool.Timer -> PomodoroPanel(
                            clock = pomodoro,
                            doneToday = pomodoroDone,
                            history = sprintHistory,
                            onWorkLength = { minutes -> pomodoro.selectWorkMinutes(minutes) }
                        )

                        EditorTool.Backlog -> BacklogPanel(
                            items = backlog,
                            onAdd = { item ->
                                coroutineScope.launch { repository.prefs.setBookBacklog(bookId, backlog + item) }
                            },
                            onRemove = { index ->
                                coroutineScope.launch {
                                    repository.prefs.setBookBacklog(bookId, backlog.filterIndexed { i, _ -> i != index })
                                }
                            },
                            onPromote = { index ->
                                val promoted = backlog.getOrNull(index)
                                if (promoted != null) {
                                    viewModel.addChapter(promoted)
                                    coroutineScope.launch {
                                        repository.prefs.setBookBacklog(bookId, backlog.filterIndexed { i, _ -> i != index })
                                    }
                                }
                            }
                        )

                        EditorTool.Inspire -> InspirePanel()
                    }
                }
            }
        }

        // Full-screen tools drawer — non-bouncy
        AnimatedVisibility(
            visible = showDrawer,
            enter = fadeIn(MotionTokens.enter()) + slideInVertically(MotionTokens.enter()) { it / 4 },
            exit = fadeOut(MotionTokens.exit()) + slideOutVertically(MotionTokens.exit()) { it / 4 }
        ) {
            ToolsDrawer(
                onSelectTool = { tool ->
                    showDrawer = false
                    activeTool = tool
                },
                onAction = { action ->
                    showDrawer = false
                    when (action) {
                        DrawerAction.Focus -> {
                            activeTool = null
                            focusMode = true
                        }
                        DrawerAction.NewChapter -> viewModel.addChapter()
                        DrawerAction.Preview -> showPreview = true
                    }
                },
                onClose = { showDrawer = false }
            )
        }

        // Parameters sheet
        AnimatedVisibility(
            visible = showParams,
            enter = fadeIn(MotionTokens.enter()),
            exit = fadeOut(MotionTokens.exit())
        ) {
            EditorParamsSheet(
                sheetEnter = Modifier.animateEnterExit(
                    enter = slideInVertically(MotionTokens.enter()) { fullHeight -> fullHeight },
                    exit = slideOutVertically(MotionTokens.exit()) { fullHeight -> fullHeight }
                ),
                onClose = { showParams = false },
                onFocus = {
                    showParams = false
                    activeTool = null
                    focusMode = true
                },
                onPreview = {
                    showParams = false
                    showPreview = true
                },
                onNewChapter = {
                    showParams = false
                    viewModel.addChapter()
                },
                onOpenChapters = {
                    showParams = false
                    viewModel.flushOnExit()
                    onOpenChapters()
                },
                chapterSlot = {
                    val ch = activeChapter
                    if (ch != null) {
                        val chapterId = ch.id
                        val currentTags = chapterTags[chapterId].orEmpty()

                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                            background = NoveluneColors.Surface
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                ChapterTitleEditor(
                                    chapterId = chapterId,
                                    title = ch.title,
                                    onCommit = { newTitle ->
                                        viewModel.updateChapterMeta(chapterId, newTitle, ch.status)
                                    }
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Status", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.weight(1f))
                                    Box {
                                        var chipMenu by remember { mutableStateOf(false) }
                                        StatusChip(ch.status, modifier = Modifier.clickable(onClickLabel = "Change status") { chipMenu = true })
                                        DropdownMenu(expanded = chipMenu, onDismissRequest = { chipMenu = false }) {
                                            ChapterStatus.entries.forEach { st ->
                                                DropdownMenuItem(
                                                    text = { Text(st.displayName, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnSurface) },
                                                    onClick = {
                                                        chipMenu = false
                                                        viewModel.setChapterStatus(chapterId, st)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Chapter tags", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface, modifier = Modifier.weight(1f))
                                    Text("Tap a tag to remove", style = NoveluneTypography.labelSmall, color = NoveluneColors.TextDim)
                                }
                                Spacer(Modifier.height(8.dp))

                                var tagDraft by remember(chapterId) { mutableStateOf("") }
                                if (currentTags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        currentTags.forEach { tag ->
                                            PillChip(
                                                label = "#$tag",
                                                onClick = {
                                                    coroutineScope.launch {
                                                        repository.prefs.setChapterTags(chapterId, currentTags.filter { it != tag })
                                                    }
                                                },
                                                selected = false
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = tagDraft,
                                        onValueChange = { tagDraft = it.take(24).replace('\n', ' ') },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("New tag", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim) },
                                        singleLine = true,
                                        shape = NoveluneShapes.medium,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            val t = tagDraft.trim()
                                            if (t.isNotEmpty() && t !in currentTags) {
                                                coroutineScope.launch { repository.prefs.setChapterTags(chapterId, currentTags + t) }
                                            }
                                            tagDraft = ""
                                        }),
                                        colors = paperFieldColors()
                                    )
                                    PillButton(
                                        text = "Add",
                                        onClick = {
                                            val t = tagDraft.trim()
                                            if (t.isNotEmpty() && t !in currentTags) {
                                                coroutineScope.launch { repository.prefs.setChapterTags(chapterId, currentTags + t) }
                                            }
                                            tagDraft = ""
                                        },
                                        enabled = tagDraft.isNotBlank(),
                                        height = 48.dp
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        PillButton(
                            text = "Open full chapter list",
                            onClick = {
                                viewModel.flushOnExit()
                                onOpenChapters()
                            },
                            variant = PillVariant.Outlined,
                            height = 44.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            "No chapter yet — create one to start writing.",
                            style = NoveluneTypography.bodyMedium,
                            color = NoveluneColors.TextSecondary
                        )
                    }
                },
                typographySlot = {
                    SectionLabel("Text size")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Small" to 15f, "Medium" to 17f, "Large" to 21f).forEach { (label, sizeVal) ->
                            PillChip(
                                label = label,
                                onClick = { coroutineScope.launch { repository.prefs.setEditorTextSize(sizeVal) } },
                                selected = kotlin.math.abs(textSizeSp - sizeVal) < 0.1f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SectionLabel("Line spacing")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Compact" to 1.5f, "Normal" to 1.85f, "Loose" to 2.2f).forEach { (label, spVal) ->
                            PillChip(
                                label = label,
                                onClick = { coroutineScope.launch { repository.prefs.setEditorLineSpacing(spVal) } },
                                selected = kotlin.math.abs(lineSpacing - spVal) < 0.05f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SectionLabel("Margins")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Narrow" to 14f, "Normal" to 22f, "Wide" to 34f).forEach { (label, mVal) ->
                            PillChip(
                                label = label,
                                onClick = { coroutineScope.launch { repository.prefs.setEditorMargin(mVal) } },
                                selected = kotlin.math.abs(marginDp - mVal) < 0.5f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                },
                formatSlot = {
                    FormatToolbar(
                        bold = bold,
                        italic = italic,
                        underline = underline,
                        center = centerText,
                        onBold = { bold = !bold },
                        onItalic = { italic = !italic },
                        onUnderline = { underline = !underline },
                        onCenter = { centerText = !centerText },
                        onUndo = doUndo,
                        onRedo = doRedo,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Styling shapes your editor and preview view; chapter text is stored as plain text.",
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextDim
                    )
                },
                bookSlot = {
                    val b = book
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 72.dp)
                                .clip(NoveluneShapes.small)
                                .pressClickable(enabled = b != null, onClickLabel = "Customize cover") {
                                    if (b != null) {
                                        showParams = false
                                        showCoverDialog = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (b != null) {
                                BookCover(book = b, modifier = Modifier.fillMaxSize())
                            } else {
                                Box(modifier = Modifier.fillMaxSize().background(NoveluneColors.SurfaceContainer), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = NoveluneColors.TextDim)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            InlineBookTitle(
                                title = b?.title ?: "",
                                onChange = { viewModel.updateBookTitle(it) }
                            )
                            Text(
                                text = "by ${penName.ifBlank { "you" }}",
                                style = NoveluneTypography.bodySmall.copy(fontFamily = FontFamilyLiterata),
                                color = NoveluneColors.TextSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                text = "Tap cover for Cover Studio",
                                style = NoveluneTypography.labelSmall,
                                color = NoveluneColors.TextDim,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    // Multi-genre selection
                    Spacer(Modifier.height(18.dp))
                    SectionLabel("Genres (pick one or more)")
                    Spacer(Modifier.height(10.dp))
                    val selectedKeys = b?.genres?.ifEmpty { listOf(Genre.Fantasy.name) } ?: listOf(Genre.Fantasy.name)
                    val genreOptions = remember(customGenres, selectedKeys) {
                        val built = Genre.entries.map { it.name to it.displayName }
                        val custom = customGenres.map { customGenreKey(it) to genreDisplayName(customGenreKey(it)) }
                        val known = (built.map { it.first } + custom.map { it.first }).toSet()
                        val extra = selectedKeys.filter { it !in known }.map { it to genreDisplayName(it) }
                        built + custom + extra
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        genreOptions.forEach { (key, label) ->
                            val selected = key in selectedKeys
                            PillChip(
                                label = label,
                                onClick = {
                                    val next = if (selected) selectedKeys.filter { it != key } else selectedKeys + key
                                    if (next.isNotEmpty()) viewModel.updateGenres(next)
                                },
                                selected = selected
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = "New genre",
                        onClick = { showAddGenre = true },
                        variant = PillVariant.Outlined,
                        height = 44.dp,
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                    )

                    // Word target
                    Spacer(Modifier.height(20.dp))
                    SectionLabel("Book word target")
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("None" to 0, "25k" to 25_000, "50k" to 50_000, "100k" to 100_000).forEach { (label, value) ->
                            PillChip(
                                label = label,
                                onClick = {
                                    val current = bookTargets[bookId] ?: 0
                                    coroutineScope.launch { repository.prefs.setBookTarget(bookId, if (current == value) 0 else value) }
                                },
                                selected = (bookTargets[bookId] ?: 0) == value,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    val target = bookTargets[bookId] ?: 0
                    if (target > 0) {
                        Spacer(Modifier.height(10.dp))
                        val pct = (liveBookWords.toFloat() / target * 100f).coerceIn(0f, 100f).toInt()
                        WavyProgressIndicator(
                            progress = (liveBookWords.toFloat() / target).coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth(),
                            height = 16.dp,
                            flowing = false
                        )
                        Text(
                            "$liveBookWords / $target words · $pct%",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    // Chapter tools — duplicate, share, export (always using live text!)
                    val ch = activeChapter
                    if (ch != null) {
                        val markdownLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.CreateDocument("text/markdown")
                        ) { uri ->
                            if (uri == null) return@rememberLauncherForActivityResult
                            val titleNow = ch.title
                            val bodyNow = liveTextState.value.text
                            coroutineScope.launch(Dispatchers.IO) {
                                runCatching {
                                    context.contentResolver.openOutputStream(uri)?.use { out ->
                                        out.write("# $titleNow\n\n$bodyNow".toByteArray(Charsets.UTF_8))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        SectionLabel("Chapter tools")
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillButton(
                                text = "Duplicate chapter",
                                onClick = {
                                    showParams = false
                                    viewModel.saveNow(ch.id, liveTextState.value.text)
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val contentNow = liveTextState.value.text
                                        val newId = repository.addChapter(bookId, "${ch.title} (copy)")
                                        repository.updateChapterContent(newId, contentNow)
                                        val copiedTags = chapterTags[ch.id].orEmpty()
                                        if (copiedTags.isNotEmpty()) repository.prefs.setChapterTags(newId, copiedTags)
                                        viewModel.selectChapter(newId)
                                    }
                                },
                                variant = PillVariant.Outlined,
                                height = 46.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PillButton(
                                text = "Share as text",
                                onClick = {
                                    val titleNow = ch.title
                                    val bodyNow = liveTextState.value.text
                                    runCatching {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, titleNow)
                                            putExtra(Intent.EXTRA_TEXT, "$titleNow\n\n$bodyNow")
                                        }
                                        context.startActivity(Intent.createChooser(send, "Share chapter"))
                                    }
                                },
                                variant = PillVariant.Outlined,
                                height = 46.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PillButton(
                                text = "Export Markdown",
                                onClick = {
                                    val safeName = ch.title
                                        .replace(Regex("[^A-Za-z0-9 _-]"), "")
                                        .trim()
                                        .ifBlank { "chapter" }
                                    markdownLauncher.launch("$safeName.md")
                                },
                                variant = PillVariant.Outlined,
                                height = 46.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            )
        }
    }

    // Add custom genre (multi-genre aware: adds to selected genres)
    if (showAddGenre) {
        AddGenreDialog(
            onAdd = { name ->
                val clean = repository.prefs.addCustomGenre(name)
                if (clean != null) {
                    val key = customGenreKey(clean)
                    val existing = book?.genres?.ifEmpty { listOf(Genre.Fantasy.name) } ?: listOf(Genre.Fantasy.name)
                    viewModel.updateGenres((existing + key).distinct())
                    true
                } else {
                    false
                }
            },
            onDismiss = { showAddGenre = false }
        )
    }

    pendingDeleteChapter?.let { ch ->
        ConfirmDeleteDialog(
            title = "Delete this chapter?",
            message = "This permanently deletes “${ch.title}” and its content.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                pendingDeleteChapter = null
                viewModel.deleteChapter(ch.id)
            },
            onDismiss = { pendingDeleteChapter = null }
        )
    }

    if (showPreview) {
        PreviewSheet(
            chapter = activeChapter,
            text = liveTextState.value.text,
            penName = penName,
            textSizeSp = textSizeSp,
            lineSpacing = lineSpacing,
            marginDp = marginDp,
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
            defaultGenreKey = book!!.genreKey,
            initialKind = book!!.coverKind,
            initialImagePath = book!!.coverImagePath,
            initialColor = book!!.coverColor,
            initialEffect = book!!.coverEffect,
            initialText = book!!.coverText,
            initialTextColor = book!!.coverTextColor,
            onSave = { kind, imagePath, color, effect, text, textColor ->
                showCoverDialog = false
                val old = book!!.coverImagePath
                coroutineScope.launch(Dispatchers.IO) {
                    repository.updateBookCover(bookId, kind, imagePath, color, effect, text, textColor)
                    if (old != null && old != imagePath) {
                        runCatching {
                            val coversDir = File(context.filesDir, "covers").canonicalFile
                            val candidate = File(old).canonicalFile
                            if (candidate.parentFile == coversDir) candidate.delete()
                        }
                    }
                }
            },
            onClose = { showCoverDialog = false },
            authorName = penName
        )
    }
}

@Composable
private fun CenterLinesIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp, 14.dp)) {
        val w = size.width
        val sw = 2.dp.toPx()
        val ys = listOf(size.height * 0.12f, size.height * 0.38f, size.height * 0.64f, size.height * 0.90f)
        val fractions = listOf(1f, 0.62f, 1f, 0.62f)
        ys.forEachIndexed { i, y ->
            val lw = w * fractions[i]
            val left = (w - lw) / 2f
            drawLine(
                color = tint,
                start = Offset(left, y),
                end = Offset(left + lw, y),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun paperFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NoveluneColors.Primary,
    unfocusedBorderColor = NoveluneColors.Outline,
    focusedContainerColor = NoveluneColors.SurfaceContainer,
    unfocusedContainerColor = NoveluneColors.SurfaceContainer,
    focusedTextColor = NoveluneColors.OnSurface,
    unfocusedTextColor = NoveluneColors.OnSurface,
    cursorColor = NoveluneColors.Primary
)

@Composable
private fun ChapterTitleEditor(chapterId: Long, title: String, onCommit: (String) -> Unit) {
    var draft by remember(chapterId) { mutableStateOf(title) }
    var focused by remember(chapterId) { mutableStateOf(false) }
    LaunchedEffect(title, chapterId) {
        if (!focused) draft = title
    }
    val commit: () -> Unit = {
        val clean = draft.trim().ifBlank { title }
        draft = clean
        if (clean != title) onCommit(clean)
    }
    OutlinedTextField(
        value = draft,
        onValueChange = { draft = it },
        label = { Text("Chapter title", style = NoveluneTypography.bodySmall) },
        singleLine = true,
        shape = NoveluneShapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { st ->
                val was = focused
                focused = st.isFocused
                if (was && !st.isFocused) commit()
            },
        textStyle = TextStyle(fontFamily = FontFamilyLiterata, fontSize = 17.sp, color = NoveluneColors.OnSurface),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit() }),
        trailingIcon = {
            IconButton(onClick = { commit() }) {
                Icon(Icons.Rounded.Check, contentDescription = "Save title", tint = NoveluneColors.Primary)
            }
        },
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
}

/**
 * Slide-up parameters bottom sheet: pinned header, one bounded scroll column.
 */
@Composable
private fun EditorParamsSheet(
    sheetEnter: Modifier = Modifier,
    onClose: () -> Unit,
    onFocus: () -> Unit,
    onPreview: () -> Unit,
    onNewChapter: () -> Unit,
    onOpenChapters: () -> Unit,
    chapterSlot: @Composable ColumnScope.() -> Unit,
    typographySlot: @Composable ColumnScope.() -> Unit,
    formatSlot: @Composable ColumnScope.() -> Unit,
    bookSlot: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClickLabel = "Close parameters") { onClose() }
    ) {
        Column(
            modifier = Modifier
                .then(sheetEnter)
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(NoveluneColors.SurfaceContainer)
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { }
        ) {
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(NoveluneColors.OutlineVariant))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Parameters",
                    style = NoveluneTypography.titleLarge.copy(fontFamily = FontFamilyLiterata),
                    color = NoveluneColors.OnSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = NoveluneColors.TextSecondary)
                }
            }
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(NoveluneColors.OutlineVariant))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(16.dp))
                chapterSlot()
                Spacer(Modifier.height(20.dp))
                typographySlot()
                Spacer(Modifier.height(20.dp))
                SectionLabel("Text styling")
                Spacer(Modifier.height(8.dp))
                formatSlot()
                Spacer(Modifier.height(20.dp))
                SectionLabel("Book")
                Spacer(Modifier.height(10.dp))
                bookSlot()
                Spacer(Modifier.height(20.dp))
                SectionLabel("Actions")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(
                        text = "Preview",
                        onClick = onPreview,
                        variant = PillVariant.Outlined,
                        height = 46.dp,
                        modifier = Modifier.weight(1f)
                    )
                    PillButton(
                        text = "New chapter",
                        onClick = onNewChapter,
                        height = 46.dp,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimary, modifier = Modifier.size(18.dp)) }
                    )
                }
                Spacer(Modifier.height(10.dp))
                PillButton(
                    text = "Focus mode",
                    onClick = onFocus,
                    variant = PillVariant.Outlined,
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Keyboard: Ctrl+B/I/U text style · Ctrl+Z undo · Ctrl+Y redo · Ctrl+F find",
                    style = NoveluneTypography.labelSmall,
                    color = NoveluneColors.TextDim,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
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
    canUndo: Boolean,
    canRedo: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoveluneShapes.medium)
            .background(NoveluneColors.Surface)
            .padding(vertical = 8.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FormatIcon(Icons.Rounded.Undo, "Undo", enabled = canUndo, active = false) { onUndo() }
        FormatIcon(Icons.Rounded.Redo, "Redo", enabled = canRedo, active = false) { onRedo() }
        Box(modifier = Modifier.width(1.dp).height(22.dp).background(NoveluneColors.OutlineVariant))
        FormatLetter("B", "Bold", bold = bold, enabled = true, onClick = onBold)
        FormatLetter("I", "Italic", bold = italic, enabled = true, italic = true, onClick = onItalic)
        FormatLetter("U", "Underline", bold = underline, enabled = true, underline = true, onClick = onUnderline)
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (center) NoveluneColors.Primary else Color.Transparent)
                .clickable(onClickLabel = "Center text") { onCenter() },
            contentAlignment = Alignment.Center
        ) {
            CenterLinesIcon(tint = if (center) NoveluneColors.OnPrimary else NoveluneColors.TextSecondary)
        }
    }
}

@Composable
private fun FormatLetter(
    letter: String,
    label: String,
    bold: Boolean = false,
    enabled: Boolean = true,
    italic: Boolean = false,
    underline: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (bold) NoveluneColors.Primary else NoveluneColors.SurfaceContainer)
            .pressClickable(onClickLabel = label, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            letter,
            style = TextStyle(
                fontFamily = FontFamilyLiterata,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None
            ),
            color = if (bold) NoveluneColors.OnPrimary else if (enabled) NoveluneColors.OnSurface else NoveluneColors.TextDim
        )
    }
}

@Composable
private fun FormatIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (active) NoveluneColors.Primary else NoveluneColors.SurfaceContainer)
            .pressClickable(onClickLabel = label, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = when {
                !enabled -> NoveluneColors.TextDim
                active -> NoveluneColors.OnPrimary
                else -> NoveluneColors.OnSurface
            },
            modifier = Modifier.size(20.dp)
        )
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
            shape = NoveluneShapes.small,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                onChange(text.trim())
                editing = false
            }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                focusedTextColor = NoveluneColors.OnSurface,
                unfocusedTextColor = NoveluneColors.OnSurface,
                cursorColor = NoveluneColors.Primary
            ),
            textStyle = TextStyle(fontFamily = FontFamilyLiterata, fontSize = 16.sp, color = NoveluneColors.OnSurface),
            trailingIcon = {
                IconButton(onClick = {
                    onChange(text.trim())
                    editing = false
                }) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = NoveluneColors.Primary)
                }
            }
        )
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title.ifBlank { "Untitled book" },
                style = NoveluneTypography.titleLarge.copy(fontFamily = FontFamilyLiterata),
                color = NoveluneColors.OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).pressClickable(onClickLabel = "Edit book title") { editing = true }
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Rounded.Edit,
                contentDescription = "Edit book title",
                tint = NoveluneColors.TextSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClickLabel = "Edit book title") { editing = true }
            )
        }
    }
}

/** Full-bleed editor text field — no card chrome; the caller supplies insets. */
@Composable
private fun BasicEditor(
    text: TextFieldValue,
    textStyle: TextStyle,
    modifier: Modifier,
    onTextChanged: (TextFieldValue) -> Unit
) {
    BasicTextField(
        value = text,
        onValueChange = onTextChanged,
        modifier = modifier,
        textStyle = textStyle,
        cursorBrush = SolidColor(NoveluneColors.Primary),
        singleLine = false,
        decorationBox = { innerTextField ->
            Box {
                innerTextField()
                if (text.text.isEmpty()) {
                    Text("Start writing…", style = textStyle, color = NoveluneColors.TextDim)
                }
            }
        }
    )
}

@Composable
private fun PreviewSheet(
    chapter: Chapter?,
    text: String,
    penName: String,
    textSizeSp: Float,
    lineSpacing: Float,
    marginDp: Float,
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    center: Boolean,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NoveluneColors.Background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconPill("Back to editing", onClick = onClose, size = 42.dp, colors = PillColors(NoveluneColors.SurfaceContainer, NoveluneColors.OnSurface)) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null, tint = NoveluneColors.OnSurface)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "Reader preview",
                    style = NoveluneTypography.headlineMedium.copy(fontFamily = FontFamilyLiterata),
                    color = NoveluneColors.OnBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${countWords(text)} words",
                    style = NoveluneTypography.labelMedium,
                    color = NoveluneColors.TextSecondary
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 36.dp, start = (marginDp / 3f).dp, end = (marginDp / 3f).dp),
                horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Text(
                    text = chapter?.title ?: "Preview",
                    style = NoveluneTypography.headlineLarge.copy(fontFamily = FontFamilyLiterata),
                    color = NoveluneColors.OnBackground,
                    textAlign = if (center) TextAlign.Center else TextAlign.Start
                )
                if (penName.isNotBlank()) {
                    Text(
                        text = "by $penName",
                        style = NoveluneTypography.bodyMedium.copy(fontFamily = FontFamilyLiterata),
                        color = NoveluneColors.TextSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(vertical = 18.dp)
                        .width(48.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(NoveluneColors.Primary)
                )
                if (text.isBlank()) {
                    Text(
                        "This page is still blank.",
                        style = NoveluneTypography.bodyLarge.copy(fontFamily = FontFamilyLiterata, fontStyle = FontStyle.Italic),
                        color = NoveluneColors.TextDim
                    )
                } else {
                    Text(
                        text = text,
                        style = NoveluneTypography.bodyLarge.copy(
                            fontFamily = FontFamilyLiterata,
                            fontSize = textSizeSp.sp,
                            lineHeight = (textSizeSp * lineSpacing).sp,
                            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
                            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                            textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None,
                            textAlign = if (center) TextAlign.Center else TextAlign.Start,
                            letterSpacing = 0.1.sp
                        ),
                        color = NoveluneColors.OnBackground
                    )
                }
            }
        }
    }
}
