package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.countWords
import com.novelune.domain.model.mentionRegex
import com.novelune.domain.model.names
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.StatusChip
import com.novelune.ui.theme.NoveluneColors
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.graphics.graphicsLayer
import com.novelune.ui.components.pressClickable
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tools launched from the editor's Niagara-style drawer. */
enum class EditorTool(val title: String, val icon: ImageVector) {
    Ai("AI assistant", Icons.Rounded.AutoAwesome),
    Chapters("Chapters", Icons.Rounded.AutoStories),
    Backlog("Backlog", Icons.Rounded.ListAlt),
    Find("Find & replace", Icons.Rounded.Search),
    Search("Search", Icons.Rounded.ManageSearch),
    Bible("Story Bible", Icons.Rounded.MenuBook),
    Plan("Plan", Icons.Rounded.Checklist),
    Proofread("Proofread", Icons.Rounded.Mic),
    Spell("Spell check", Icons.Rounded.Spellcheck),
    Stats("Stats", Icons.Rounded.BarChart),
    Analysis("Style analysis", Icons.Rounded.Lightbulb),
    Timer("Timer", Icons.Rounded.Timer),
    Inspire("Inspire", Icons.Rounded.AutoAwesome)
}

/** Non-panel actions offered from the tools drawer. */
sealed interface DrawerAction {
    object Focus : DrawerAction
    object NewChapter : DrawerAction
    object Preview : DrawerAction
}

/**
 * Overlay panel for the active tool: dimmed scrim (tap to close) plus a 300dp sheet
 * anchored to the left edge (opened from the tools drawer).
 */
@Composable
fun EditorToolPanel(
    tool: EditorTool,
    onClose: () -> Unit,
    panelEnter: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClickLabel = "Close panel") { onClose() }
    ) {
        Column(
            modifier = Modifier
                .then(panelEnter)
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(300.dp)
                .background(NoveluneColors.SurfaceContainerHighest)
                .clickable { } // consume taps inside the panel so the scrim stays put
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NoveluneColors.PrimaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        tool.icon,
                        contentDescription = null,
                        tint = NoveluneColors.Primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    tool.title,
                    style = NoveluneTypography.titleLarge,
                    color = NoveluneColors.OnBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = NoveluneColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                content = content
            )
        }
    }
}

// ---------- Chapters panel ----------

@Composable
fun ChaptersPanel(
    chapters: List<Chapter>,
    activeId: Long?,
    tags: Map<Long, List<String>> = emptyMap(),
    onSelect: (Chapter) -> Unit,
    onAdd: () -> Unit,
    onDelete: (Chapter) -> Unit,
    onOpenFull: () -> Unit
) {
    if (chapters.isEmpty()) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(MotionTokens.enter()) +
                slideInVertically(animationSpec = MotionTokens.enter()) { fullHeight -> fullHeight / 8 }
        ) {
            Column {
                Text(
                    "No chapters yet — add your first one to start writing.",
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextSecondary
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    chapters.sortedBy { it.sortOrder }.forEach { ch ->
        val active = ch.id == activeId
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoveluneShapes.small)
                .background(if (active) NoveluneColors.PrimaryContainer else NoveluneColors.Surface)
                .clickable(onClickLabel = ch.title) { onSelect(ch) }
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "${chapterPosition(chapters, ch)}",
                style = NoveluneTypography.labelMedium,
                color = if (active) NoveluneColors.OnPrimaryContainer else NoveluneColors.TextDim
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    ch.title,
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.OnBackground,
                    maxLines = 1
                )
                val chapterTags = tags[ch.id].orEmpty()
                val tagText = if (chapterTags.isEmpty()) {
                    ""
                } else {
                    " · " + chapterTags.take(2).joinToString(" ") { "#$it" } +
                        if (chapterTags.size > 2) " +${chapterTags.size - 2}" else ""
                }
                Text(
                    "${countWords(ch.content)} words$tagText",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim,
                    maxLines = 1
                )
            }
            StatusChip(ch.status)
            IconButton(onClick = { onDelete(ch) }, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Delete chapter",
                    tint = NoveluneColors.TextDim,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }

    Spacer(Modifier.height(6.dp))
    ChapterPanelFooterButtons(onAdd = onAdd, onOpenFull = onOpenFull)
}

@Composable
private fun ChapterPanelFooterButtons(onAdd: () -> Unit, onOpenFull: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        com.novelune.ui.components.PillButton(
            text = "New chapter",
            onClick = onAdd,
            variant = com.novelune.ui.components.PillVariant.Outlined,
            colors = com.novelune.ui.components.PillColors.ghost(),
            height = 42.dp,
            modifier = Modifier.weight(1f)
        )
        com.novelune.ui.components.PillButton(
            text = "Manage",
            onClick = onOpenFull,
            variant = com.novelune.ui.components.PillVariant.Outlined,
            colors = com.novelune.ui.components.PillColors.ghost(),
            height = 42.dp,
            modifier = Modifier.weight(1f)
        )
    }
}

// ---------- Story Bible panel ----------

@Composable
fun BiblePanel(
    entries: List<BibleEntry>,
    chapterText: String,
    onOpenEntry: (Long) -> Unit,
    onOpenFull: () -> Unit
) {
    if (entries.isEmpty()) {
        Text(
            "Your Story Bible is empty. Open the full Bible to start building your world.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )
        Spacer(Modifier.height(12.dp))
    }

    // Entries named in the open chapter, found off the main thread.
    val inChapter by produceState(emptyList<BibleEntry>(), entries, chapterText) {
        value = withContext(Dispatchers.Default) {
            entries.filter { mentionRegex(it.names())?.containsMatchIn(chapterText) == true }
        }
    }
    if (inChapter.isNotEmpty()) {
        SectionLabel("In this chapter")
        Spacer(Modifier.height(6.dp))
        inChapter.forEach { BiblePanelRow(it, onOpenEntry) }
        Spacer(Modifier.height(8.dp))
    }

    BIBLE_SECTIONS.forEach { section ->
        val sectionEntries = entries.filter { it.type == section.type }.sortedBy { it.sortOrder }
        if (sectionEntries.isNotEmpty()) {
            SectionLabel(section.title)
            Spacer(Modifier.height(6.dp))
            sectionEntries.forEach { BiblePanelRow(it, onOpenEntry) }
            Spacer(Modifier.height(8.dp))
        }
    }

    com.novelune.ui.components.PillButton(
        text = "Open full Story Bible →",
        onClick = onOpenFull,
        variant = com.novelune.ui.components.PillVariant.Outlined,
        colors = com.novelune.ui.components.PillColors.ghost(),
        height = 44.dp,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun BiblePanelRow(entry: BibleEntry, onOpen: (Long) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoveluneShapes.small)
            .clickable(onClickLabel = "Open ${entry.title}") { onOpen(entry.id) }
            .padding(vertical = 5.dp)
    ) {
        Text(
            if (entry.status.isBlank()) entry.title else "${entry.title} · ${entry.status}",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.OnBackground,
            maxLines = 1
        )
        if (entry.summary.isNotBlank()) {
            Text(
                entry.summary,
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim,
                maxLines = 2
            )
        }
    }
}

// ---------- Plan panel ----------

private val PLAN_TEMPLATES = listOf(
    "Three-act" to """ACT I — Setup
• Opening hook
• Inciting incident
• Break into Act II

ACT II — Confrontation
• Rising action, midpoint flip
• All is lost

ACT III — Resolution
• Final confrontation
• Closing image""",
    "Scene beats" to """1.
2.
3.
4.
5.""",
    "Character goals" to """Protagonist — goal:
Antagonist — goal:
Supporting — goal:"""
)

/** Per-book writing plan: free text with quick-insert templates, saved to prefs. */
@Composable
fun PlanPanel(repository: NoveluneRepository, bookId: Long) {
    var plan by remember { mutableStateOf("") }
    // Save guard: never write before the stored plan has been read, otherwise the
    // initial "" would overwrite an existing plan if the load is slower than the debounce.
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(bookId) {
        loaded = false
        plan = repository.prefs.bookPlan(bookId).first()
        loaded = true
    }
    LaunchedEffect(plan, loaded) {
        if (!loaded) return@LaunchedEffect
        delay(600) // debounce keystrokes
        repository.prefs.setBookPlan(bookId, plan)
    }

    Text(
        "Outline, beats, notes — whatever keeps you on track.",
        style = NoveluneTypography.bodyMedium,
        color = NoveluneColors.TextSecondary
    )
    Spacer(Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PLAN_TEMPLATES.forEach { (label, template) ->
            com.novelune.ui.components.PillChip(
                label = label,
                onClick = {
                    plan = if (plan.isBlank()) template else plan.trimEnd() + "\n\n" + template
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Spacer(Modifier.height(10.dp))

    androidx.compose.material3.OutlinedTextField(
        value = plan,
        onValueChange = { plan = it.take(20_000) },
        modifier = Modifier.fillMaxWidth(),
        placeholder = {
            Text(
                "Start with a template above, or write freely…",
                style = NoveluneTypography.bodyMedium,
                color = NoveluneColors.TextDim
            )
        },
        minLines = 10,
        shape = NoveluneShapes.small,
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NoveluneColors.Primary,
            unfocusedBorderColor = NoveluneColors.Outline,
            focusedContainerColor = NoveluneColors.Surface,
            unfocusedContainerColor = NoveluneColors.Surface,
            focusedTextColor = NoveluneColors.OnBackground,
            unfocusedTextColor = NoveluneColors.OnBackground,
            cursorColor = NoveluneColors.Primary
        )
    )

    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(
            "${plan.length}/20,000",
            style = NoveluneTypography.bodySmall,
            color = NoveluneColors.TextDim
        )
    }
}

// ---------- Stats panel ----------

@Composable
fun StatsPanel(
    repository: NoveluneRepository,
    chapters: List<Chapter>,
    liveWords: Int
) {
    val todayWords by repository.todayWords().collectAsState(initial = 0)
    val dailyGoal by repository.prefs.dailyGoal.collectAsState(initial = 500)
    val bookWords = chapters.sumOf { countWords(it.content) }

    StatRow(label = "This chapter", value = "$liveWords words")
    StatRow(label = "Book total", value = "$bookWords words")
    StatRow(label = "Chapters", value = "${chapters.size}")
    StatRow(label = "Reading time", value = "≈ ${((bookWords + 199) / 200).coerceAtLeast(1)} min")

    Spacer(Modifier.height(14.dp))
    SectionLabel("Today")
    Spacer(Modifier.height(8.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$todayWords / $dailyGoal",
            style = NoveluneTypography.headlineMedium.copy(lineHeight = 30.sp),
            color = NoveluneColors.OnBackground,
            modifier = Modifier.weight(1f)
        )
        if (todayWords >= dailyGoal) {
            com.novelune.ui.components.PillChip("Goal hit!", onClick = null, selected = true)
        }
    }
    Spacer(Modifier.height(10.dp))
    val progress = if (dailyGoal <= 0) 0f else todayWords.toFloat() / dailyGoal.toFloat()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(NoveluneColors.SurfaceContainerHighest)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(10.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(NoveluneColors.Primary)
        )
    }
    Spacer(Modifier.height(6.dp))
    Text(
        if (todayWords >= dailyGoal) "Daily goal reached — nice work."
        else "${dailyGoal - todayWords} words to your goal",
        style = NoveluneTypography.bodySmall,
        color = NoveluneColors.TextDim
    )
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoveluneShapes.small)
            .background(NoveluneColors.Surface)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = NoveluneTypography.titleSmall,
            color = NoveluneColors.OnBackground
        )
    }
    Spacer(Modifier.height(6.dp))
}

private fun chapterPosition(chapters: List<Chapter>, ch: Chapter): Int =
    chapters.sortedBy { it.sortOrder }.indexOf(ch) + 1

// ---------- Niagara-style tools drawer ----------

private data class DrawerRow(
    val letter: Char,
    val icon: ImageVector,
    val label: String,
    val subtitle: String,
    val target: DrawerTarget
)

private sealed interface DrawerTarget {
    data class Tool(val tool: EditorTool) : DrawerTarget
    data class Action(val action: DrawerAction) : DrawerTarget
}

private sealed interface DrawerFlat {
    data class Header(val letter: Char) : DrawerFlat
    data class Item(val row: DrawerRow) : DrawerFlat
}

/**
 * Full-screen, Niagara-launcher-style tools list: alphabetical rows grouped under
 * big letter headers, with an A–Z scrubber hugging the right edge — drag it to
 * jump between letters while a large letter bubble follows your finger.
 */
@Composable
fun ToolsDrawer(
    onSelectTool: (EditorTool) -> Unit,
    onAction: (DrawerAction) -> Unit,
    onClose: () -> Unit
) {
    val rows = remember {
        listOf(
            DrawerRow('A', Icons.Rounded.AutoAwesome, "AI assistant", "Optional online writing help", DrawerTarget.Tool(EditorTool.Ai)),
            DrawerRow('B', Icons.Rounded.ListAlt, "Backlog", "Ideas for future scenes", DrawerTarget.Tool(EditorTool.Backlog)),
            DrawerRow('C', Icons.Rounded.AutoStories, "Chapters", "Jump, add or reorder", DrawerTarget.Tool(EditorTool.Chapters)),
            DrawerRow('F', Icons.Rounded.Search, "Find & replace", "Search this chapter, even with regex", DrawerTarget.Tool(EditorTool.Find)),
            DrawerRow('F', Icons.Rounded.Visibility, "Focus mode", "Hide every control", DrawerTarget.Action(DrawerAction.Focus)),
            DrawerRow('I', Icons.Rounded.AutoAwesome, "Inspire", "Prompts, names & tropes", DrawerTarget.Tool(EditorTool.Inspire)),
            DrawerRow('N', Icons.Rounded.Add, "New chapter", "Start the next one", DrawerTarget.Action(DrawerAction.NewChapter)),
            DrawerRow('P', Icons.Rounded.Checklist, "Plan", "Outline, beats, notes", DrawerTarget.Tool(EditorTool.Plan)),
            DrawerRow('P', Icons.Rounded.Book, "Preview", "Read as a reader would", DrawerTarget.Action(DrawerAction.Preview)),
            DrawerRow('P', Icons.Rounded.Mic, "Proofread", "Hear the chapter read aloud", DrawerTarget.Tool(EditorTool.Proofread)),
            DrawerRow('S', Icons.Rounded.ManageSearch, "Search", "Find text in any chapter", DrawerTarget.Tool(EditorTool.Search)),
            DrawerRow('S', Icons.Rounded.Spellcheck, "Spell check", "Fix typos with suggestions", DrawerTarget.Tool(EditorTool.Spell)),
            DrawerRow('S', Icons.Rounded.BarChart, "Stats", "Words and daily goal", DrawerTarget.Tool(EditorTool.Stats)),
            DrawerRow('S', Icons.Rounded.MenuBook, "Story Bible", "Characters, world, plot", DrawerTarget.Tool(EditorTool.Bible)),
            DrawerRow('S', Icons.Rounded.Lightbulb, "Style analysis", "Readability & word habits", DrawerTarget.Tool(EditorTool.Analysis)),
            DrawerRow('T', Icons.Rounded.Timer, "Timer", "Pomodoro focus sprints", DrawerTarget.Tool(EditorTool.Timer))
        )
    }
    val flat = remember(rows) {
        buildList<DrawerFlat> {
            var current: Char? = null
            rows.forEach { row ->
                if (row.letter != current) {
                    add(DrawerFlat.Header(row.letter))
                    current = row.letter
                }
                add(DrawerFlat.Item(row))
            }
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var scrub by remember { mutableStateOf<Char?>(null) }

    fun letterAt(y: Float, height: Float): Char {
        if (height <= 0f) return 'A'
        val index = ((y / height) * 26f).toInt().coerceIn(0, 25)
        return ('A'.code + index).toChar()
    }

    fun jumpTo(letter: Char) {
        var index = flat.indexOfFirst { it is DrawerFlat.Header && it.letter >= letter }
        if (index < 0) index = flat.indexOfLast { it is DrawerFlat.Header }
        if (index >= 0) scope.launch { listState.animateScrollToItem(index) }
    }

    Box(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 22.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tools", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground)
                    Text(
                        "Alphabetical — drag the right edge to jump",
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextDim
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = NoveluneColors.TextSecondary)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 40.dp)
            ) {
                itemsIndexed(flat) { index, entry ->
                    when (entry) {
                        is DrawerFlat.Header -> {
                            Text(
                                entry.letter.toString(),
                                style = NoveluneTypography.headlineLarge,
                                color = NoveluneColors.Primary,
                                modifier = Modifier.padding(top = 14.dp, bottom = 2.dp, start = 4.dp)
                            )
                        }
                        is DrawerFlat.Item -> {
                            val row = entry.row
                            var shown by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) {
                                delay((index * 24L).coerceAtMost(320L))
                                shown = true
                            }
                            val reveal by animateFloatAsState(
                                targetValue = if (shown) 1f else 0f,
                                animationSpec = MotionTokens.enter(MotionTokens.SHORT + 100),
                                label = "drawer-row"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = reveal
                                        translationY = (1f - reveal) * 26.dp.toPx()
                                    }
                                    .clip(NoveluneShapes.small)
                                    .pressClickable {
                                        when (val target = row.target) {
                                            is DrawerTarget.Tool -> onSelectTool(target.tool)
                                            is DrawerTarget.Action -> onAction(target.action)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(NoveluneColors.SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(row.icon, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.label, style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
                                    Text(row.subtitle, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                                }
                                Icon(
                                    Icons.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = NoveluneColors.TextDim,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }

        // right-edge A–Z scrubber
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(34.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            val letter = letterAt(pos.y, size.height.toFloat())
                            scrub = letter
                            jumpTo(letter)
                        },
                        onDragEnd = { scrub = null },
                        onDragCancel = { scrub = null }
                    ) { change, _ ->
                        change.consume()
                        val letter = letterAt(change.position.y, size.height.toFloat())
                        if (letter != scrub) {
                            scrub = letter
                            jumpTo(letter)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val letter = letterAt(pos.y, size.height.toFloat())
                        scrub = letter
                        jumpTo(letter)
                        scope.launch {
                            delay(700)
                            if (scrub == letter) scrub = null
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(modifier = Modifier.fillMaxHeight().padding(vertical = 10.dp)) {
                ('A'..'Z').forEach { c ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            c.toString(),
                            style = NoveluneTypography.labelSmall,
                            color = when {
                                c == scrub -> NoveluneColors.Primary
                                rows.any { it.letter == c } -> NoveluneColors.TextSecondary
                                else -> NoveluneColors.TextDim.copy(alpha = 0.35f)
                            }
                        )
                    }
                }
            }
        }

        // large letter bubble while scrubbing
        scrub?.let { letter ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(NoveluneColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    letter.toString(),
                    style = NoveluneTypography.headlineLarge,
                    color = NoveluneColors.OnPrimaryContainer
                )
            }
        }
    }
}
