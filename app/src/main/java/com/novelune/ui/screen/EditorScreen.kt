package com.novelune.ui.screen

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import com.novelune.domain.model.Genre
import com.novelune.domain.model.countWords
import com.novelune.domain.model.customGenreKey
import com.novelune.domain.model.genreDisplayName
import com.novelune.ui.components.AddGenreDialog
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.StatusChip
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.reducedMotionEnabled
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import androidx.lifecycle.viewmodel.compose.viewModel
import android.media.AudioManager
import android.media.ToneGenerator

/** Deferred jump into a chapter chosen from the book-wide search panel. */
private data class ChapterJump(val chapterId: Long, val start: Int, val end: Int)

/**
 * Editor — the text field IS the screen. Controls float above it:
 * back / chapter pill / parameters (top), a Niagara-style tools handle on the
 * right edge, and an optional focus mode that hides all of it.
 */
@Composable
fun EditorScreen(
    repository: NoveluneRepository,
    bookId: Long,
    initialChapterId: Long = -1L,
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

    val coroutineScope = remember { CoroutineScope(Dispatchers.IO) }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val pomodoroDone by repository.prefs.pomodorosToday.collectAsState(initial = 0)

    // pomodoro clock lives here (not in the panel) so it survives panel close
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
    var pendingDeleteChapter by remember { mutableStateOf<com.novelune.domain.model.Chapter?>(null) }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }
    var underline by remember { mutableStateOf(false) }
    var centerText by remember { mutableStateOf(false) }
    var pendingJump by remember { mutableStateOf<ChapterJump?>(null) }

    val undoStack = remember { androidx.compose.runtime.mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { androidx.compose.runtime.mutableStateListOf<TextFieldValue>() }

    val liveTextState = remember { mutableStateOf(TextFieldValue("")) }

    // Deep link (from global search): open the requested chapter once it has loaded
    var initialChapterApplied by remember(initialChapterId) { mutableStateOf(false) }
    LaunchedEffect(initialChapterId, chapters) {
        if (!initialChapterApplied && initialChapterId > 0 && chapters.any { it.id == initialChapterId }) {
            initialChapterApplied = true
            viewModel.selectChapter(initialChapterId)
        }
    }

    // Reset the in-memory text only when the chapter identity changes
    val activeChapterKey = activeChapter?.id ?: -1L
    LaunchedEffect(activeChapterKey) {
        val ch = chapters.firstOrNull { it.id == activeChapterKey }
        val content = ch?.content ?: ""
        val jump = pendingJump
        liveTextState.value = if (jump != null && jump.chapterId == activeChapterKey) {
            pendingJump = null
            val s = jump.start.coerceIn(0, content.length)
            val e = jump.end.coerceIn(s, content.length)
            TextFieldValue(content, selection = TextRange(s, e))
        } else {
            TextFieldValue(content)
        }
        undoStack.clear()
        redoStack.clear()
    }

    val doUndo = {
        if (undoStack.isNotEmpty()) {
            val prev = undoStack.removeLast()
            redoStack.add(liveTextState.value)
            liveTextState.value = prev
            viewModel.onContentChanged(prev.text)
        }
    }
    val doRedo = {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.removeLast()
            undoStack.add(liveTextState.value)
            liveTextState.value = next
            viewModel.onContentChanged(next.text)
        }
    }

    // find & replace — one undoable step per operation, cursor follows the edit
    val applyReplaceRange = { start: Int, end: Int, replacement: String ->
        val current = liveTextState.value
        if (undoStack.size <= 30 && current.text.isNotBlank()) undoStack.add(current)
        redoStack.clear()
        val newText = current.text.substring(0, start) + replacement + current.text.substring(end)
        liveTextState.value = TextFieldValue(newText, selection = TextRange(start + replacement.length))
        viewModel.onContentChanged(newText)
    }
    val applyReplaceAll = { ranges: List<Pair<Int, Int>>, replacement: String ->
        val current = liveTextState.value
        if (undoStack.size <= 30 && current.text.isNotBlank()) undoStack.add(current)
        redoStack.clear()
        val sb = StringBuilder()
        var last = 0
        ranges.forEach { (s, e) ->
            if (s < last) return@forEach
            sb.append(current.text, last, s)
            sb.append(replacement)
            last = e
        }
        sb.append(current.text, last, current.text.length)
        val newText = sb.toString()
        liveTextState.value = TextFieldValue(
            newText,
            selection = TextRange(current.selection.start.coerceAtMost(newText.length))
        )
        viewModel.onContentChanged(newText)
    }
    val applyJump = { start: Int, end: Int ->
        val current = liveTextState.value
        liveTextState.value = TextFieldValue(current.text, selection = TextRange(start, end))
    }

    val words = countWords(liveTextState.value.text)
    // the counter creeps up instead of jumping — every word lands with weight
    val animatedWords by animateIntAsState(
        targetValue = words,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 520f),
        label = "word-count"
    )
    val chapterPos = activeChapter?.let { ch ->
        chapters.sortedBy { it.sortOrder }.indexOf(ch) + 1
    } ?: 0
    val currentStatus = chapters.firstOrNull { it.id == activeChapterKey }?.status

    val textStyle = NoveluneTypography.bodyLarge.copy(
        fontFamily = FontFamilyLiterata,
        fontSize = textSizeSp.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
        textDecoration = if (underline) androidx.compose.ui.text.style.TextDecoration.Underline else androidx.compose.ui.text.style.TextDecoration.None,
        textAlign = if (centerText) TextAlign.Center else TextAlign.Start,
        lineHeight = (textSizeSp * lineSpacing).sp,
        letterSpacing = 0.1.sp
    )

    // system back closes the topmost overlay first, otherwise leaves the editor
    BackHandler(enabled = showParams || showDrawer || activeTool != null) {
        when {
            showParams -> showParams = false
            showDrawer -> showDrawer = false
            else -> activeTool = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        NoveluneColors.SurfaceContainer.copy(alpha = 0.5f),
                        NoveluneColors.Background
                    ),
                    startY = 0f,
                    endY = 900f
                )
            )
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
        // ── full-bleed text field: the whole screen is the page ──
        BasicEditor(
            text = liveTextState.value,
            textStyle = textStyle,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = marginDp.dp)
                .padding(top = 54.dp, bottom = 58.dp),
            onTextChanged = { newValue ->
                val prev = liveTextState.value
                if (prev.text != newValue.text) {
                    if (undoStack.size <= 30 && prev.text.isNotBlank()) undoStack.add(prev)
                    redoStack.clear()
                    liveTextState.value = newValue
                    viewModel.onContentChanged(newValue.text)
                } else if (prev.selection != newValue.selection || prev.composition != newValue.composition) {
                    liveTextState.value = newValue
                }
            }
        )

        // floating word count (bottom-right, over the page margin)
        if (!focusMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "$animatedWords ${if (animatedWords == 1) "word" else "words"}",
                        style = NoveluneTypography.labelMedium,
                        color = NoveluneColors.OnBackground
                    )
                }
            }
        }

        // floating top controls: back · chapter pill · parameters
        if (!focusMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp),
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

                Spacer(Modifier.weight(1f))

                if (activeChapter != null && currentStatus != null) {
                    Row(
                        modifier = Modifier
                            .background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))
                            .clickable(onClickLabel = "Chapters") {
                                focusManager.clearFocus()
                                activeTool = EditorTool.Chapters
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Ch. $chapterPos",
                            style = NoveluneTypography.labelMedium,
                            color = NoveluneColors.TextSecondary
                        )
                        StatusChip(currentStatus)
                    }
                }

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        showParams = true
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .background(NoveluneColors.SurfaceContainer, CircleShape)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Parameters", tint = NoveluneColors.OnBackground)
                }
            }
        }

        // focus mode keeps only a faint exit control
        if (focusMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Focus mode", style = NoveluneTypography.labelMedium, color = NoveluneColors.TextDim)
                IconButton(
                    onClick = { focusMode = false },
                    modifier = Modifier
                        .size(44.dp)
                        .background(NoveluneColors.SurfaceContainer, CircleShape)
                ) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = "Exit focus mode", tint = NoveluneColors.Primary)
                }
            }
        }

        // right-edge handle → Niagara-style tools drawer (breathes softly to invite a tap)
        if (!focusMode && !showDrawer && !showParams && activeTool == null) {
            val handleReduce = reducedMotionEnabled()
            val handleTransition = rememberInfiniteTransition(label = "tools-handle")
            val handlePulse by handleTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(3200, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "tools-handle-pulse"
            )
            val breathe = if (handleReduce) 1f else 0.96f + 0.08f * handlePulse
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .graphicsLayer {
                        scaleY = breathe
                        alpha = 0.88f + 0.12f * (if (handleReduce) 1f else handlePulse)
                    }
                    .size(width = 30.dp, height = 108.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                    .background(NoveluneColors.SurfaceContainerHigh)
                    .clickable(onClickLabel = "Tools") {
                        focusManager.clearFocus()
                        showDrawer = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Apps, contentDescription = "Tools", tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp))
            }
        }

        // autosave flash
        AnimatedVisibility(
            visible = savedFlash,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 112.dp),
            enter = fadeIn(MotionTokens.enter()) +
                scaleIn(initialScale = 0.9f, animationSpec = MotionTokens.enter()) +
                slideInVertically(animationSpec = MotionTokens.enter()) { fullHeight -> -fullHeight / 2 },
            exit = fadeOut(MotionTokens.exit()) +
                scaleOut(targetScale = 0.9f, animationSpec = MotionTokens.exit()) +
                slideOutVertically(animationSpec = MotionTokens.exit()) { fullHeight -> -fullHeight / 2 }
        ) {
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .background(NoveluneColors.PrimaryContainer, RoundedCornerShape(100.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(16.dp))
                Text("Saved", style = NoveluneTypography.labelMedium, color = NoveluneColors.OnPrimaryContainer)
            }
        }

        // selected tool → slide-in panel (animated both ways now)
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
                    panelEnter = Modifier.animateEnterExit(
                        enter = slideInHorizontally(MotionTokens.enter()) { fullWidth -> -fullWidth },
                        exit = slideOutHorizontally(MotionTokens.exit()) { fullWidth -> -fullWidth }
                    ),
                    onClose = { activeTool = null }
                ) {
                    when (panelTool) {
                    EditorTool.Chapters -> ChaptersPanel(
                        chapters = chapters,
                        activeId = activeChapter?.id,
                        tags = chapterTags,
                        onSelect = { ch ->
                            viewModel.selectChapter(ch.id)
                            activeTool = null
                        },
                        onAdd = { viewModel.addChapter() },
                        onDelete = { ch -> pendingDeleteChapter = ch },
                        onOpenFull = {
                            activeTool = null
                            onOpenChapters()
                        }
                    )

                    EditorTool.Bible -> BiblePanel(
                        entries = bibleEntries,
                        onOpenFull = {
                            activeTool = null
                            onOpenBible()
                        }
                    )

                    EditorTool.Plan -> PlanPanel(
                        repository = repository,
                        bookId = bookId
                    )

                    EditorTool.Spell -> SpellPanel(
                        text = liveTextState.value.text,
                        onReplace = { issue, suggestion ->
                            val current = liveTextState.value
                            val updated = replaceWordNear(current.text, issue.word, issue.offset, suggestion)
                            if (updated != current.text) {
                                if (undoStack.size <= 30 && current.text.isNotBlank()) undoStack.add(current)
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
                        liveWords = words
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
                        chapters = chapters,
                        tags = chapterTags,
                        onOpen = { id, start, end ->
                            activeTool = null
                            if (id == activeChapterKey) {
                                val t = liveTextState.value.text
                                val s = start.coerceIn(0, t.length)
                                val e = end.coerceIn(s, t.length)
                                liveTextState.value = TextFieldValue(t, selection = TextRange(s, e))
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
                        onPromote = { item ->
                            viewModel.addChapter(item)
                            coroutineScope.launch {
                                repository.prefs.setBookBacklog(bookId, backlog.filter { b -> b != item })
                            }
                        }
                    )

                    EditorTool.Inspire -> InspirePanel()

                    EditorTool.Versions -> VersionsPanel(
                        repository = repository,
                        chapter = activeChapter,
                        liveContent = liveTextState.value.text,
                        liveWords = words,
                        onRestored = { content ->
                            liveTextState.value = TextFieldValue(
                                content,
                                selection = TextRange(content.length)
                            )
                            viewModel.onContentChanged(content)
                        }
                    )
                }
                }
            }
        }

        // Niagara-style tools drawer (alphabetical list + edge letter scrubber)
        AnimatedVisibility(
            visible = showDrawer,
            enter = fadeIn(MotionTokens.enter()) +
                scaleIn(initialScale = 0.96f, animationSpec = MotionTokens.enter()),
            exit = fadeOut(MotionTokens.exit()) +
                scaleOut(targetScale = 0.96f, animationSpec = MotionTokens.exit())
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

        // parameters sheet (top-right Tune button)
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
                textSize = textSizeSp,
                onTextSize = { v -> coroutineScope.launch { repository.prefs.setEditorTextSize(v) } },
                lineSpacing = lineSpacing,
                onLineSpacing = { v -> coroutineScope.launch { repository.prefs.setEditorLineSpacing(v) } },
                margin = marginDp,
                onMargin = { v -> coroutineScope.launch { repository.prefs.setEditorMargin(v) } },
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
                chapterSlot = {
                    if (activeChapter != null) {
                        var showTagInput by remember { mutableStateOf(false) }
                        var tagDraft by remember { mutableStateOf("") }
                        val chapterId = activeChapter?.id ?: -1L
                        val currentTags = chapterTags[chapterId].orEmpty()

                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                            background = NoveluneColors.Surface
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClickLabel = "Chapters") {
                                            showParams = false
                                            activeTool = EditorTool.Chapters
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Ch. $chapterPos — ${activeChapter?.title ?: "Untitled"}",
                                            style = NoveluneTypography.bodyMedium,
                                            color = NoveluneColors.OnBackground,
                                            maxLines = 1
                                        )
                                        Text(
                                            "$words ${if (words == 1) "word" else "words"}",
                                            style = NoveluneTypography.bodySmall,
                                            color = NoveluneColors.TextDim
                                        )
                                    }
                                    activeChapter?.let { ch ->
                                        StatusChip(
                                            ch.status,
                                            modifier = Modifier.clickable(onClickLabel = "Change status") {
                                                viewModel.setChapterStatus(ch.id, nextStatus(ch.status))
                                            }
                                        )
                                    }
                                }

                                // chapter tags
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Tags",
                                        style = NoveluneTypography.labelMedium,
                                        color = NoveluneColors.TextDim,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))
                                            .clickable(onClickLabel = "Add tag") {
                                                showTagInput = true
                                                tagDraft = ""
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text("＋ Add", style = NoveluneTypography.labelMedium, color = NoveluneColors.Primary)
                                    }
                                }
                                if (currentTags.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        currentTags.chunked(3).forEach { rowTags ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                rowTags.forEach { tag ->
                                                    Row(
                                                        modifier = Modifier
                                                            .background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(100.dp))
                                                            .clickable(onClickLabel = "Remove tag $tag") {
                                                                if (chapterId >= 0) {
                                                                    val remaining = currentTags.filterNot { it == tag }
                                                                    coroutineScope.launch {
                                                                        repository.prefs.setChapterTags(chapterId, remaining)
                                                                    }
                                                                }
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text("#$tag", style = NoveluneTypography.labelMedium, color = NoveluneColors.OnBackground)
                                                        Icon(
                                                            Icons.Rounded.Close,
                                                            contentDescription = null,
                                                            tint = NoveluneColors.TextDim,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (showTagInput) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = tagDraft,
                                            onValueChange = { tagDraft = it.take(24) },
                                            modifier = Modifier.weight(1f),
                                            placeholder = {
                                                Text("Tag name", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                                            },
                                            singleLine = true,
                                            shape = NoveluneShapes.small,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = NoveluneColors.Primary,
                                                unfocusedBorderColor = NoveluneColors.Outline,
                                                focusedContainerColor = NoveluneColors.SurfaceContainer,
                                                unfocusedContainerColor = NoveluneColors.SurfaceContainer,
                                                focusedTextColor = NoveluneColors.OnBackground,
                                                unfocusedTextColor = NoveluneColors.OnBackground,
                                                cursorColor = NoveluneColors.Primary
                                            )
                                        )
                                        PillButton(
                                            text = "Add",
                                            onClick = {
                                                val t = tagDraft.trim()
                                                if (t.isNotEmpty() && chapterId >= 0) {
                                                    coroutineScope.launch {
                                                        repository.prefs.setChapterTags(chapterId, currentTags + t)
                                                    }
                                                }
                                                tagDraft = ""
                                                showTagInput = false
                                            },
                                            enabled = tagDraft.isNotBlank(),
                                            height = 40.dp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    } else {
                        Text(
                            "No chapter yet — create one from the tools drawer.",
                            style = NoveluneTypography.bodyMedium,
                            color = NoveluneColors.TextSecondary
                        )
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
                        enabled = activeChapter != null
                    )
                },
                bookSlot = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp, 64.dp)
                                .clip(NoveluneShapes.small)
                                .clickable(onClickLabel = "Change cover", enabled = book != null) {
                                    if (book != null) showCoverDialog = true
                                }
                        ) {
                            if (book != null) {
                                BookCover(book = book!!, modifier = Modifier.fillMaxSize())
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(NoveluneColors.SurfaceContainerHigh, NoveluneShapes.small),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = NoveluneColors.TextDim, modifier = Modifier.size(18.dp))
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
                                color = NoveluneColors.TextDim,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            GenreChip(
                                primaryKey = book?.genreKey ?: Genre.Fantasy.name,
                                customGenres = customGenres,
                                onSelectKey = { key -> viewModel.updateGenreKey(key) },
                                onAddCustom = { showAddGenre = true }
                            )
                        }
                    }

                    // word target — the book's finish line
                    Spacer(Modifier.height(14.dp))
                    SectionLabel("Word target")
                    Spacer(Modifier.height(8.dp))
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
                        Spacer(Modifier.height(8.dp))
                        val bookWords = chapters.sumOf { countWords(it.content) }
                        val pct = (bookWords.toFloat() / target * 100f).coerceIn(0f, 100f).toInt()
                        Text(
                            "$bookWords / $target words — $pct%",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextSecondary
                        )
                    }

                    // chapter tools — duplicate, share, export
                    val toolChapterId = activeChapter?.id ?: -1L
                    if (toolChapterId != -1L) {
                        Spacer(Modifier.height(16.dp))
                        SectionLabel("Chapter tools")
                        Spacer(Modifier.height(8.dp))
                        val markdownLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.CreateDocument("text/markdown")
                        ) { uri ->
                            if (uri == null) return@rememberLauncherForActivityResult
                            coroutineScope.launch {
                                val ch = repository.chapters(bookId).first().firstOrNull { it.id == toolChapterId }
                                    ?: return@launch
                                runCatching {
                                    context.contentResolver.openOutputStream(uri)?.use { out ->
                                        out.write("# ${ch.title}\n\n${ch.content}".toByteArray(Charsets.UTF_8))
                                    }
                                }
                            }
                        }
                        PillButton(
                            text = "Duplicate chapter",
                            onClick = {
                                coroutineScope.launch {
                                    val ch = repository.chapters(bookId).first().firstOrNull { it.id == toolChapterId }
                                        ?: return@launch
                                    val newId = repository.addChapter(bookId, "${ch.title} (copy)")
                                    repository.updateChapterContent(newId, ch.content)
                                    viewModel.selectChapter(newId)
                                }
                            },
                            variant = PillVariant.Outlined,
                            colors = PillColors.ghost(),
                            height = 44.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = "Share as text",
                            onClick = {
                                coroutineScope.launch {
                                    val ch = repository.chapters(bookId).first().firstOrNull { it.id == toolChapterId }
                                        ?: return@launch
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${ch.title}\n\n${ch.content}")
                                    }
                                    context.startActivity(Intent.createChooser(send, "Share chapter"))
                                }
                            },
                            variant = PillVariant.Outlined,
                            colors = PillColors.ghost(),
                            height = 44.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = "Export Markdown",
                            onClick = {
                                val safeName = (activeChapter?.title ?: "chapter")
                                    .replace(Regex("[^A-Za-z0-9 _-]"), "")
                                    .trim()
                                    .ifBlank { "chapter" }
                                markdownLauncher.launch("$safeName.md")
                            },
                            variant = PillVariant.Outlined,
                            colors = PillColors.ghost(),
                            height = 44.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = "Version history",
                            onClick = {
                                showParams = false
                                activeTool = EditorTool.Versions
                            },
                            variant = PillVariant.Outlined,
                            colors = PillColors.ghost(),
                            height = 44.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            )
        }
    } // end root box

    // add custom genre (from the parameters genre chip)
    if (showAddGenre) {
        AddGenreDialog(
            onAdd = { name ->
                val clean = repository.prefs.addCustomGenre(name)
                if (clean != null) {
                    viewModel.updateGenreKey(customGenreKey(clean))
                    true
                } else {
                    false
                }
            },
            onDismiss = { showAddGenre = false }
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
            text = liveTextState.value.text,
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
                coroutineScope.launch {
                    repository.updateBookCover(bookId, kind, imagePath, color, effect, text, textColor)
                    if (old != null && old != imagePath) File(old).delete()
                }
            },
            onClose = { showCoverDialog = false }
        )
    }
}

/**
 * Slide-up parameters sheet: chapter, text size, formatting, book details,
 * actions and a keyboard-shortcuts hint.
 */
@Composable
private fun EditorParamsSheet(
    sheetEnter: Modifier = Modifier,
    textSize: Float,
    onTextSize: (Float) -> Unit,
    lineSpacing: Float,
    onLineSpacing: (Float) -> Unit,
    margin: Float,
    onMargin: (Float) -> Unit,
    onClose: () -> Unit,
    onFocus: () -> Unit,
    onPreview: () -> Unit,
    onNewChapter: () -> Unit,
    chapterSlot: @Composable ColumnScope.() -> Unit,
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
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(NoveluneColors.SurfaceContainerHighest)
                .clickable { } // consume taps inside the sheet
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // drag handle
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .background(NoveluneColors.OutlineVariant, CircleShape)
                )
            }
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Parameters",
                    style = NoveluneTypography.titleLarge,
                    color = NoveluneColors.OnBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = NoveluneColors.Primary)
                }
            }
            Spacer(Modifier.height(12.dp))

            chapterSlot()
            Spacer(Modifier.height(16.dp))

            SectionLabel("Text size")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(
                    label = "Small",
                    onClick = { onTextSize(15f) },
                    selected = textSize == 15f,
                    modifier = Modifier.weight(1f)
                )
                PillChip(
                    label = "Medium",
                    onClick = { onTextSize(17f) },
                    selected = textSize == 17f,
                    modifier = Modifier.weight(1f)
                )
                PillChip(
                    label = "Large",
                    onClick = { onTextSize(21f) },
                    selected = textSize == 21f,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))

            SectionLabel("Line spacing")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(
                    label = "Compact",
                    onClick = { onLineSpacing(1.5f) },
                    selected = lineSpacing == 1.5f,
                    modifier = Modifier.weight(1f)
                )
                PillChip(
                    label = "Normal",
                    onClick = { onLineSpacing(1.85f) },
                    selected = lineSpacing == 1.85f,
                    modifier = Modifier.weight(1f)
                )
                PillChip(
                    label = "Loose",
                    onClick = { onLineSpacing(2.2f) },
                    selected = lineSpacing == 2.2f,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))

            SectionLabel("Margins")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(
                    label = "Narrow",
                    onClick = { onMargin(14f) },
                    selected = margin == 14f,
                    modifier = Modifier.weight(1f)
                )
                PillChip(
                    label = "Normal",
                    onClick = { onMargin(22f) },
                    selected = margin == 22f,
                    modifier = Modifier.weight(1f)
                )
                PillChip(
                    label = "Wide",
                    onClick = { onMargin(34f) },
                    selected = margin == 34f,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))

            SectionLabel("Formatting")
            Spacer(Modifier.height(8.dp))
            formatSlot()
            Spacer(Modifier.height(16.dp))

            SectionLabel("Book")
            Spacer(Modifier.height(8.dp))
            bookSlot()
            Spacer(Modifier.height(16.dp))

            SectionLabel("Actions")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(
                    text = "Preview",
                    onClick = onPreview,
                    variant = PillVariant.Ghost,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
                PillButton(
                    text = "New chapter",
                    onClick = onNewChapter,
                    height = 46.dp,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.Primary) }
                )
            }
            Spacer(Modifier.height(8.dp))
            PillButton(
                text = "Focus mode",
                onClick = onFocus,
                variant = PillVariant.Outlined,
                colors = com.novelune.ui.components.PillColors.ghost(),
                height = 46.dp,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, tint = NoveluneColors.Primary) }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Keyboard: Ctrl+B / I / U format · Ctrl+Z undo · Ctrl+Y redo",
                style = NoveluneTypography.labelSmall,
                color = NoveluneColors.TextDim,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun GenreChip(
    primaryKey: String,
    customGenres: List<String>,
    onSelectKey: (String) -> Unit,
    onAddCustom: () -> Unit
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
            Text(genreDisplayName(primaryKey), style = NoveluneTypography.labelLarge, color = NoveluneColors.OnBackground)
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = NoveluneColors.TextSecondary, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Genre.entries.forEach { g ->
                DropdownMenuItem(
                    text = { Text(g.displayName, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
                    onClick = {
                        onSelectKey(g.name)
                        expanded = false
                    }
                )
            }
            customGenres.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
                    onClick = {
                        onSelectKey(customGenreKey(name))
                        expanded = false
                    }
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .height(1.dp)
                    .background(NoveluneColors.OutlineVariant)
            )
            DropdownMenuItem(
                text = {
                    Text(
                        "＋ Add custom genre…",
                        style = NoveluneTypography.bodyMedium,
                        color = NoveluneColors.Primary
                    )
                },
                onClick = {
                    expanded = false
                    onAddCustom()
                }
            )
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
            .background(NoveluneColors.Surface, NoveluneShapes.medium)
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
            shape = NoveluneShapes.small,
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
            if (text.text.isEmpty()) {
                Text("Start writing…", style = textStyle, color = NoveluneColors.TextDim)
            }
            innerTextField()
        }
    )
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

/** Cycles a chapter's status chip: Draft → Revision → Done → Draft. */
private fun nextStatus(s: ChapterStatus): ChapterStatus = when (s) {
    ChapterStatus.Draft -> ChapterStatus.Revision
    ChapterStatus.Revision -> ChapterStatus.Done
    ChapterStatus.Done -> ChapterStatus.Draft
}
