package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.BibleType
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.countWords
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.StatusChip
import com.novelune.ui.components.pressClickable
import com.novelune.ui.illustration.WavyProgressIndicator
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Tools launched from the editor's tools drawer. */
enum class EditorTool(val title: String, val icon: ImageVector) {
    Chapters("Chapters", Icons.Rounded.AutoStories),
    Backlog("Backlog", Icons.Rounded.ListAlt),
    Find("Find & replace", Icons.Rounded.Search),
    Search("Search", Icons.Rounded.ManageSearch),
    Bible("Story Bible", Icons.Rounded.MenuBook),
    Plan("Plan", Icons.Rounded.Checklist),
    Proofread("Proofread", Icons.Rounded.VolumeUp),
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

private fun tapToDismiss() = Modifier.clickable(
    interactionSource = MutableInteractionSource(),
    indication = null
) { }

/**
 * Bottom tool sheet: 85% of screen height, pinned header, one vertical scroll body,
 * non-bouncy scrim fade and slide handled by the caller.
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
            .clickable(onClickLabel = "Close tool") { onClose() }
    ) {
        Column(
            modifier = Modifier
                .then(panelEnter)
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(NoveluneColors.SurfaceContainer)
                .then(tapToDismiss())
        ) {
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(NoveluneColors.OutlineVariant)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(NoveluneColors.PrimaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tool.icon, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = tool.title,
                    style = NoveluneTypography.titleLarge.copy(fontFamily = FontFamilyLiterata),
                    color = NoveluneColors.OnSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = NoveluneColors.TextSecondary, modifier = Modifier.size(22.dp))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(1.dp)
                    .background(NoveluneColors.OutlineVariant)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(16.dp))
                content()
                Spacer(Modifier.height(24.dp))
            }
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
        Text(
            "No chapters yet. Add your first page to start writing.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )
        Spacer(Modifier.height(14.dp))
    }

    chapters.sortedBy { it.sortOrder }.forEachIndexed { index, ch ->
        val active = ch.id == activeId
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .clip(NoveluneShapes.medium)
                .background(if (active) NoveluneColors.PrimaryContainer else NoveluneColors.Surface)
                .pressClickable(onClickLabel = ch.title) { onSelect(ch) }
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "${index + 1}",
                style = NoveluneTypography.labelMedium,
                color = if (active) NoveluneColors.OnPrimaryContainer else NoveluneColors.TextDim,
                modifier = Modifier.width(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    ch.title,
                    style = NoveluneTypography.titleSmall.copy(fontFamily = FontFamilyLiterata),
                    color = if (active) NoveluneColors.OnPrimaryContainer else NoveluneColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val chapterTags = tags[ch.id].orEmpty()
                val tagText = if (chapterTags.isEmpty()) {
                    ""
                } else {
                    " · " + chapterTags.take(2).joinToString(" ") { "#$it" } +
                        if (chapterTags.size > 2) " (+${chapterTags.size - 2})" else ""
                }
                Text(
                    "${countWords(ch.content)} words$tagText",
                    style = NoveluneTypography.bodySmall,
                    color = if (active) NoveluneColors.OnPrimaryContainer.copy(alpha = 0.8f) else NoveluneColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusChip(ch.status)
            IconButton(onClick = { onDelete(ch) }, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Delete chapter",
                    tint = if (active) NoveluneColors.OnPrimaryContainer else NoveluneColors.TextDim,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(
            text = "New chapter",
            onClick = onAdd,
            variant = PillVariant.Primary,
            height = 48.dp,
            modifier = Modifier.weight(1f),
            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimary, modifier = Modifier.size(18.dp)) }
        )
        PillButton(
            text = "Order & edit",
            onClick = onOpenFull,
            variant = PillVariant.Outlined,
            height = 48.dp,
            modifier = Modifier.weight(1f)
        )
    }
}

// ---------- Story Bible panel ----------

private val BIBLE_PANEL_SECTIONS = listOf(
    BibleType.Worldbuilding to "Worldbuilding",
    BibleType.Characters to "Characters",
    BibleType.Plot to "Plot Overview",
    BibleType.Themes to "Themes & Motifs",
    BibleType.Elements to "Important Elements"
)

@Composable
fun BiblePanel(
    entries: List<BibleEntry>,
    onOpenFull: () -> Unit
) {
    if (entries.isEmpty()) {
        Text(
            "Your Story Bible is empty. Open the full Story Bible to add characters, places and lore.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )
        Spacer(Modifier.height(14.dp))
    }

    BIBLE_PANEL_SECTIONS.forEach { (type, title) ->
        val sectionEntries = entries.filter { it.type == type }.sortedBy { it.sortOrder }
        if (sectionEntries.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = NoveluneTypography.titleSmall,
                    color = NoveluneColors.Primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${sectionEntries.size}",
                    style = NoveluneTypography.labelMedium,
                    color = NoveluneColors.TextDim
                )
            }
            Spacer(Modifier.height(8.dp))
            sectionEntries.take(8).forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(NoveluneShapes.small)
                        .background(NoveluneColors.Surface)
                        .padding(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(34.dp)
                            .background(NoveluneColors.Primary, RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (entry.title.isNotBlank()) {
                            Text(
                                entry.title,
                                style = NoveluneTypography.bodyMedium.copy(fontFamily = FontFamilyLiterata, fontWeight = FontWeight.Medium),
                                color = NoveluneColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (entry.summary.isNotBlank()) {
                            Text(
                                entry.summary,
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.TextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
            if (sectionEntries.size > 8) {
                Text(
                    "and ${sectionEntries.size - 8} more in the full Story Bible",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    PillButton(
        text = "Open full Story Bible",
        onClick = onOpenFull,
        variant = PillVariant.Outlined,
        height = 48.dp,
        modifier = Modifier.fillMaxWidth(),
        leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
    )
}

// ---------- Plan panel ----------

private val PLAN_TEMPLATES = listOf(
    "Three-act" to """ACT I — Setup
- Opening hook
- Inciting incident
- Break into Act II

ACT II — Confrontation
- Rising action and midpoint turn
- All is lost

ACT III — Resolution
- Final confrontation
- Closing image""",
    "Scene beats" to """1.
2.
3.
4.
5.""",
    "Goals" to """Protagonist goal:
Antagonist goal:
Supporting goal:"""
)

/** Per-book writing plan: free text with quick-insert templates, saved to prefs. */
@Composable
fun PlanPanel(repository: NoveluneRepository, bookId: Long) {
    var plan by remember { mutableStateOf("") }
    var savedPlan by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(bookId) {
        loaded = false
        val stored = repository.prefs.bookPlan(bookId).first()
        plan = stored
        savedPlan = stored
        loaded = true
    }
    LaunchedEffect(plan, loaded) {
        if (!loaded) return@LaunchedEffect
        delay(600)
        repository.prefs.setBookPlan(bookId, plan)
        savedPlan = plan
    }

    Text(
        "Outline, beats, notes — whatever keeps you on track.",
        style = NoveluneTypography.bodyMedium,
        color = NoveluneColors.TextSecondary
    )
    Spacer(Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PLAN_TEMPLATES.forEach { (label, template) ->
            PillChip(
                label = label,
                onClick = {
                    plan = if (plan.isBlank()) template else plan.trimEnd() + "\n\n" + template
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Spacer(Modifier.height(12.dp))

    OutlinedTextField(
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
        shape = NoveluneShapes.medium,
        textStyle = NoveluneTypography.bodyMedium.copy(fontFamily = FontFamilyLiterata, color = NoveluneColors.OnSurface),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NoveluneColors.Primary,
            unfocusedBorderColor = NoveluneColors.Outline,
            focusedContainerColor = NoveluneColors.Surface,
            unfocusedContainerColor = NoveluneColors.Surface,
            focusedTextColor = NoveluneColors.OnSurface,
            unfocusedTextColor = NoveluneColors.OnSurface,
            cursorColor = NoveluneColors.Primary
        )
    )

    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            if (loaded && plan == savedPlan) "Saved" else "Saving…",
            style = NoveluneTypography.bodySmall,
            color = NoveluneColors.TextSecondary
        )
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
    liveWords: Int,
    activeChapterId: Long? = null
) {
    val todayWords by repository.todayWords().collectAsState(initial = 0)
    val dailyGoal by repository.prefs.dailyGoal.collectAsState(initial = 500)
    val bookWords = chapters.sumOf { ch -> if (ch.id == activeChapterId) liveWords else countWords(ch.content) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StatRow(label = "This chapter", value = "$liveWords words")
        StatRow(label = "Book total", value = "$bookWords words")
        StatRow(label = "Chapters", value = "${chapters.size}")
        if (bookWords > 0) {
            StatRow(label = "Estimated reading time", value = "≈ ${((bookWords + 199) / 200).coerceAtLeast(1)} min")
        }
    }

    Spacer(Modifier.height(18.dp))
    SectionLabel("Today")
    Spacer(Modifier.height(8.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$todayWords / $dailyGoal",
            style = NoveluneTypography.headlineMedium.copy(fontFamily = FontFamilyLiterata, lineHeight = 32.sp),
            color = NoveluneColors.OnSurface,
            modifier = Modifier.weight(1f)
        )
        if (dailyGoal > 0 && todayWords >= dailyGoal) {
            PillChip("Goal reached", onClick = null, selected = true)
        }
    }
    Spacer(Modifier.height(12.dp))
    val progress = if (dailyGoal <= 0) 0f else todayWords.toFloat() / dailyGoal.toFloat()
    WavyProgressIndicator(
        progress = progress.coerceIn(0f, 1f),
        modifier = Modifier.fillMaxWidth(),
        height = 18.dp
    )
    Spacer(Modifier.height(8.dp))
    Text(
        if (dailyGoal > 0 && todayWords >= dailyGoal) "Daily goal reached — well done."
        else "${(dailyGoal - todayWords).coerceAtLeast(0)} words to your daily goal",
        style = NoveluneTypography.bodySmall,
        color = NoveluneColors.TextSecondary
    )
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoveluneShapes.small)
            .background(NoveluneColors.Surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
            color = NoveluneColors.OnSurface,
            maxLines = 1
        )
    }
}

// ---------- Tools drawer ----------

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

private val TOOL_SUBTITLES = mapOf(
    EditorTool.Backlog to "Scene ideas waiting their turn",
    EditorTool.Chapters to "Jump between chapters",
    EditorTool.Find to "Search and replace in this chapter",
    EditorTool.Search to "Find words across the whole book",
    EditorTool.Bible to "Characters, world and plot",
    EditorTool.Plan to "Outlines, beats and notes",
    EditorTool.Proofread to "Listen to your chapter read aloud",
    EditorTool.Spell to "Catch typos and pick suggestions",
    EditorTool.Stats to "Words, daily goal and progress",
    EditorTool.Analysis to "Readability and word habits",
    EditorTool.Timer to "Pomodoro focus sprints",
    EditorTool.Inspire to "Prompts, names and tropes"
)

/**
 * Full-screen alphabetical tools directory with a right-edge A–Z scrubber.
 */
@Composable
fun ToolsDrawer(
    onSelectTool: (EditorTool) -> Unit,
    onAction: (DrawerAction) -> Unit,
    onClose: () -> Unit
) {
    val rows = remember {
        buildList {
            EditorTool.entries.forEach { tool ->
                add(DrawerRow(tool.title.first().uppercaseChar(), tool.icon, tool.title, TOOL_SUBTITLES[tool] ?: "", DrawerTarget.Tool(tool)))
            }
            add(DrawerRow('F', Icons.Rounded.Visibility, "Focus mode", "Hide every control except the page", DrawerTarget.Action(DrawerAction.Focus)))
            add(DrawerRow('N', Icons.Rounded.Add, "New chapter", "Start a blank page", DrawerTarget.Action(DrawerAction.NewChapter)))
            add(DrawerRow('P', Icons.Rounded.Book, "Preview", "Read as a reader would", DrawerTarget.Action(DrawerAction.Preview)))
        }.sortedWith(compareBy({ it.letter }, { it.label }))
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
        if (index >= 0) scope.launch { listState.scrollToItem(index) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tools", style = NoveluneTypography.headlineLarge.copy(fontFamily = FontFamilyLiterata), color = NoveluneColors.OnBackground)
                    Text(
                        "Everything for the desk, A to Z",
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextSecondary
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(NoveluneColors.SurfaceContainer)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = NoveluneColors.OnSurface)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 44.dp, top = 6.dp, bottom = 20.dp)
            ) {
                itemsIndexed(flat, key = { _, item ->
                    when (item) {
                        is DrawerFlat.Header -> "h-${item.letter}"
                        is DrawerFlat.Item -> "i-${item.row.label}"
                    }
                }) { _, entry ->
                    when (entry) {
                        is DrawerFlat.Header -> {
                            Text(
                                entry.letter.toString(),
                                style = NoveluneTypography.titleLarge.copy(fontFamily = FontFamilyLiterata, color = NoveluneColors.Primary),
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp)
                            )
                        }
                        is DrawerFlat.Item -> {
                            val row = entry.row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(NoveluneShapes.medium)
                                    .background(NoveluneColors.SurfaceContainer)
                                    .pressClickable(onClickLabel = row.label) {
                                        when (val target = row.target) {
                                            is DrawerTarget.Tool -> onSelectTool(target.tool)
                                            is DrawerTarget.Action -> onAction(target.action)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                    Icon(row.icon, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(21.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.label, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface)
                                    if (row.subtitle.isNotBlank()) {
                                        Text(row.subtitle, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                                    }
                                }
                                Icon(
                                    Icons.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = NoveluneColors.TextDim,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // right-edge A–Z scrubber (kept inside status & navigation bars)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .statusBarsPadding()
                .navigationBarsPadding()
                .fillMaxHeight()
                .padding(top = 68.dp, bottom = 16.dp)
                .width(36.dp)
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
                            delay(650)
                            if (scrub == letter) scrub = null
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(modifier = Modifier.fillMaxHeight()) {
                ('A'..'Z').forEach { c ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            c.toString(),
                            style = NoveluneTypography.labelSmall,
                            color = when {
                                c == scrub -> NoveluneColors.Primary
                                rows.any { it.letter == c } -> NoveluneColors.TextSecondary
                                else -> NoveluneColors.TextDim.copy(alpha = 0.45f)
                            }
                        )
                    }
                }
            }
        }

        scrub?.let { letter ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(NoveluneColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    letter.toString(),
                    style = NoveluneTypography.displayMedium.copy(fontFamily = FontFamilyLiterata),
                    color = NoveluneColors.OnPrimaryContainer
                )
            }
        }
    }
}
