package com.novelune.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.dateKey
import com.novelune.domain.model.Achievements
import com.novelune.domain.helpers.friendlyShortDate
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.SegmentOption
import com.novelune.ui.components.SegmentedPillGroup
import com.novelune.ui.components.ShapeBadge
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.pressClickable
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.WavyProgressIndicator
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.StatsViewModel
import java.text.NumberFormat

/** Stats — streak, daily bar chart (7/30), 12-week calendar heatmap, milestone tiles, per-book totals. */
@Composable
fun StatsScreen(
    repository: NoveluneRepository
) {
    val viewModel: StatsViewModel = viewModel(
        factory = remember(repository) { AppViewModelFactory(repository) }
    )
    val todayWords by viewModel.todayWords.collectAsState()
    val sessions by viewModel.sessions30.collectAsState()
    val sessions84 by viewModel.sessions84.collectAsState()
    val dailyGoal by repository.prefs.dailyGoal.collectAsState(initial = 500)
    val perBook by viewModel.perBook.collectAsState()
    val allChapters by viewModel.allChapters.collectAsState()
    val streak by viewModel.streak.collectAsState()
    val allTimeWords by viewModel.allTimeWords.collectAsState()
    val unlocked by repository.prefs.unlockedAchievements.collectAsState(initial = emptySet())
    val sprintsTotal by repository.prefs.sprintsTotal.collectAsState(initial = 0)
    val hasBackup by repository.prefs.hasBackup.collectAsState(initial = false)

    LaunchedEffect(allTimeWords, streak, allChapters.size, perBook.size, sprintsTotal, hasBackup) {
        val satisfied = Achievements.satisfied(
            totalWords = allTimeWords,
            streak = streak,
            chapters = allChapters.size,
            sprints = sprintsTotal,
            books = perBook.size,
            hasBackup = hasBackup
        )
        val fresh = satisfied.filterNot { it in unlocked }
        if (fresh.isNotEmpty()) repository.prefs.unlockAchievements(fresh)
    }
    val streakAnimated by animateIntAsState(streak, MotionTokens.ease(), label = "streak-count")
    val allTimeAnimated by animateIntAsState(allTimeWords, MotionTokens.ease(), label = "total-count")

    var daysWindow by remember { mutableIntStateOf(7) }
    val days = remember(sessions, daysWindow) { sessions.takeLast(daysWindow) }
    val maxWords = remember(days) { maxOf(dailyGoal, days.maxOfOrNull { it.second } ?: 0, 1) }
    val fmt = remember { NumberFormat.getIntegerInstance() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 22.dp).padding(top = 14.dp, bottom = 6.dp)) {
            Text("Stats", style = NoveluneTypography.headlineLarge, color = NoveluneColors.OnBackground)
            Text("Quiet proof of pages turning.", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(top = 2.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // Streak card — warm tonal surface
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.PrimaryContainer) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShapeBadge(
                        kind = ExpressiveKind.Sunny,
                        size = 52.dp,
                        container = NoveluneColors.WarmGlow
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = NoveluneColors.IllDark,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$streakAnimated day streak", style = NoveluneTypography.headlineMedium.copy(lineHeight = 30.sp), color = NoveluneColors.OnPrimaryContainer)
                        Text("Words written today: ${fmt.format(todayWords)}", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnPrimaryContainer.copy(alpha = 0.85f))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // All-time total (hide reading-min estimate when 0)
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(percent = 50)).background(NoveluneColors.SurfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("All-time words", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface)
                        if (allTimeWords > 0) {
                            val mins = (allTimeWords + 199) / 200
                            Text(
                                "≈ $mins ${if (mins == 1) "min" else "mins"} read at 200 wpm",
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.TextSecondary
                            )
                        } else {
                            Text("Write your first paragraph to begin counting.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                    }
                    Text(
                        fmt.format(allTimeAnimated),
                        style = NoveluneTypography.titleLarge.copy(fontSize = 20.sp),
                        color = NoveluneColors.Primary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Daily words bar chart with 7/30 segmented selector
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Daily words", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnSurface, modifier = Modifier.weight(1f))
                        WindowToggle(selected = daysWindow, onSelect = { daysWindow = it })
                    }
                    Spacer(Modifier.height(16.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp)
                    ) {
                        val n = days.size.coerceAtLeast(1)
                        val baseY = size.height - 2.dp.toPx()
                        val chartH = (baseY - 10.dp.toPx()).coerceAtLeast(10f)

                        // Baseline axis
                        drawLine(
                            color = NoveluneColors.OutlineVariant,
                            start = Offset(0f, baseY),
                            end = Offset(size.width, baseY),
                            strokeWidth = 1.5f.dp.toPx()
                        )

                        val barSlot = size.width / n.toFloat()
                        val barWidth = (barSlot * 0.56f).coerceAtMost(26.dp.toPx()).coerceAtLeast(4.dp.toPx())
                        days.forEachIndexed { i, (_, words) ->
                            if (words > 0) {
                                val barH = ((words.toFloat() / maxWords.toFloat()) * chartH).coerceIn(2.dp.toPx(), chartH)
                                val x = i * barSlot + (barSlot - barWidth) / 2f
                                val y = baseY - barH
                                drawRoundRect(
                                    color = if (days[i].first == dateKey(java.util.Date())) NoveluneColors.Primary else NoveluneColors.Primary.copy(alpha = 0.72f),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(minOf(barWidth * 0.4f, barH))
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    // ~5 date labels (or all 7 in 7-day mode) aligned across bar slots
                    val labelIndices = remember(days) {
                        val n = days.size
                        when {
                            n == 0 -> emptyList()
                            n <= 7 -> (0 until n).toList()
                            else -> listOf(0, n / 4, n / 2, (3 * n) / 4, n - 1).distinct()
                        }
                    }
                    if (daysWindow == 7) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            val byIndex = days.withIndex().associate { (i, d) -> i to d.first }
                            for (idx in 0 until 7) {
                                val d = byIndex[idx]
                                Text(
                                    text = if (d != null) shortDayLabel(d) else "",
                                    style = NoveluneTypography.labelSmall,
                                    color = if (idx == 6) NoveluneColors.Primary else NoveluneColors.TextSecondary,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (labelIndices.isNotEmpty()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    labelIndices.forEachIndexed { pos, idx ->
                                        val txt = days.getOrNull(idx)?.first?.let { shortDayLabel(it) } ?: ""
                                        Text(
                                            text = txt,
                                            style = NoveluneTypography.labelSmall,
                                            color = if (pos == labelIndices.lastIndex) NoveluneColors.Primary else NoveluneColors.TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Activity heatmap — 12 Monday-aligned weeks ending this week (future days left blank)
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Activity", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnSurface, modifier = Modifier.weight(1f))
                        Text("last 12 weeks", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                    }
                    Spacer(Modifier.height(14.dp))

                    val heatmap = remember(sessions84) {
                        val map = sessions84.toMap()
                        val todayKey = dateKey(java.util.Date())
                        val cal = java.util.Calendar.getInstance()
                        val mondayOffset = (cal.get(java.util.Calendar.DAY_OF_WEEK) - java.util.Calendar.MONDAY + 7) % 7
                        cal.add(java.util.Calendar.DAY_OF_YEAR, -mondayOffset)
                        cal.add(java.util.Calendar.WEEK_OF_YEAR, -11)
                        Array(7) { arrayOfNulls<Int>(12) }.also { grid ->
                            for (col in 0 until 12) {
                                for (row in 0 until 7) {
                                    val c = cal.clone() as java.util.Calendar
                                    c.add(java.util.Calendar.DAY_OF_YEAR, col * 7 + row)
                                    val key = dateKey(c.time)
                                    if (key <= todayKey) {
                                        grid[row][col] = map[key] ?: 0
                                    }
                                }
                            }
                        }
                    }
                    val goal = dailyGoal.coerceAtLeast(1)
                    val dayLabels = listOf("M", "", "W", "", "F", "", "")

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        heatmap.forEachIndexed { row, cells ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dayLabels[row],
                                    style = NoveluneTypography.labelSmall,
                                    color = NoveluneColors.TextDim,
                                    modifier = Modifier.width(14.dp)
                                )
                                cells.forEach { words ->
                                    if (words == null) {
                                        Box(modifier = Modifier.size(15.dp))
                                    } else {
                                        val c = when {
                                            words <= 0 -> NoveluneColors.SurfaceContainerHighest.copy(alpha = 0.6f)
                                            words < goal / 2 -> NoveluneColors.Primary.copy(alpha = 0.32f)
                                            words < goal -> NoveluneColors.Primary.copy(alpha = 0.65f)
                                            else -> NoveluneColors.Primary
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(c)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Less", style = NoveluneTypography.labelSmall, color = NoveluneColors.TextDim)
                        Spacer(Modifier.width(6.dp))
                        listOf(
                            NoveluneColors.SurfaceContainerHighest.copy(alpha = 0.6f),
                            NoveluneColors.Primary.copy(alpha = 0.32f),
                            NoveluneColors.Primary.copy(alpha = 0.65f),
                            NoveluneColors.Primary
                        ).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(c)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("More", style = NoveluneTypography.labelSmall, color = NoveluneColors.TextDim)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Achievements — tonal tiles with real progress toward next milestone
            SectionLabel("Achievements")
            Spacer(Modifier.height(10.dp))
            Achievements.all.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { a ->
                        val got = a.id in unlocked
                        AppCard(
                            modifier = Modifier.weight(1f),
                            background = if (got) NoveluneColors.PrimaryContainer else NoveluneColors.SurfaceContainer
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (got) {
                                        ShapeBadge(
                                            kind = achievementShapeKind(a.id),
                                            size = 52.dp,
                                            container = achievementColor(a.id)
                                        ) {
                                            Icon(
                                                achievementIcon(a.id),
                                                contentDescription = null,
                                                tint = NoveluneColors.IllDark,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    } else {
                                        ShapeBadge(
                                            kind = ExpressiveKind.Circle,
                                            size = 48.dp,
                                            container = NoveluneColors.SurfaceContainerHighest
                                        ) {
                                            Icon(
                                                Icons.Rounded.Lock,
                                                contentDescription = "Locked",
                                                tint = NoveluneColors.TextSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (got) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Unlocked", tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    a.title,
                                    style = NoveluneTypography.titleSmall,
                                    color = if (got) NoveluneColors.OnPrimaryContainer else NoveluneColors.OnSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    a.description,
                                    style = NoveluneTypography.bodySmall,
                                    color = if (got) NoveluneColors.OnPrimaryContainer.copy(alpha = 0.85f) else NoveluneColors.TextSecondary
                                )
                                if (!got) {
                                    val prog = milestoneProgress(a.id, allTimeWords, streak, allChapters.size, sprintsTotal, perBook.size, hasBackup)
                                    if (prog != null && prog.second > 1) {
                                        Spacer(Modifier.height(10.dp))
                                        WavyProgressIndicator(
                                            progress = (prog.first.toFloat() / prog.second.toFloat()).coerceIn(0f, 1f),
                                            modifier = Modifier.fillMaxWidth(),
                                            height = 10.dp,
                                            flowing = false
                                        )
                                        Text(
                                            "${fmt.format(prog.first)} / ${fmt.format(prog.second)}",
                                            style = NoveluneTypography.labelSmall,
                                            color = NoveluneColors.TextDim,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(6.dp))
            SectionLabel("Per book")
            Spacer(Modifier.height(10.dp))
            if (perBook.isEmpty()) {
                Text("Books you write will appear here.", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(vertical = 8.dp))
            }
            perBook.forEach { total ->
                AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), background = NoveluneColors.SurfaceContainer) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (total.book != null) {
                            BookCover(
                                book = total.book,
                                modifier = Modifier.width(40.dp).aspectRatio(2f / 3f),
                                compact = true
                            )
                        } else {
                            Box(modifier = Modifier.size(40.dp).background(NoveluneColors.SurfaceContainerHigh, RoundedCornerShape(4.dp)))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(total.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface, maxLines = 1)
                            Text("${total.chapters} ${if (total.chapters == 1) "chapter" else "chapters"}", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                        Text(fmt.format(total.words), style = NoveluneTypography.titleLarge.copy(fontSize = 20.sp), color = NoveluneColors.Primary)
                    }
                }
            }
            Spacer(Modifier.height(36.dp))
        }
    }
}

/** 7 / 30 day window selector — tonal pill track with ONE spring sliding pill. */
@Composable
private fun WindowToggle(selected: Int, onSelect: (Int) -> Unit) {
    SegmentedPillGroup(
        options = listOf(
            SegmentOption(7, "7 days"),
            SegmentOption(30, "30 days")
        ),
        selected = selected,
        onSelect = onSelect,
        modifier = Modifier.width(152.dp),
        height = 44.dp,
        showCheck = false
    )
}

private fun achievementShapeKind(id: String): ExpressiveKind = when (id) {
    "first_book" -> ExpressiveKind.Octagon
    "words_10k" -> ExpressiveKind.Cookie7
    "words_50k" -> ExpressiveKind.Clover4
    "words_100k" -> ExpressiveKind.VerySunny
    "streak_7" -> ExpressiveKind.Flower8
    "streak_30" -> ExpressiveKind.SoftBurst
    "chapters_50" -> ExpressiveKind.Arch
    "sprints_25" -> ExpressiveKind.Gem
    "backup_1" -> ExpressiveKind.Diamond
    else -> ExpressiveKind.Cookie12
}

private fun achievementColor(id: String): Color = when (id) {
    "first_book" -> Color(0xFF35B5A8)
    "words_10k" -> Color(0xFFE57BA8)
    "words_50k" -> Color(0xFFA372F5)
    "words_100k" -> Color(0xFFF2C46C)
    "streak_7" -> Color(0xFFE88A47)
    "streak_30" -> Color(0xFFE06379)
    "chapters_50" -> Color(0xFF5B9FE0)
    "sprints_25" -> Color(0xFF6CCB9B)
    "backup_1" -> Color(0xFF8FB8F0)
    else -> NoveluneColors.WarmGlow
}

private fun achievementIcon(id: String): ImageVector = when (id) {
    "first_book" -> Icons.Rounded.AutoStories
    "words_10k" -> Icons.Rounded.Edit
    "words_50k" -> Icons.Rounded.Star
    "words_100k" -> Icons.Rounded.EmojiEvents
    "streak_7", "streak_30" -> Icons.Rounded.LocalFireDepartment
    "chapters_50" -> Icons.Rounded.Save
    "sprints_25" -> Icons.Rounded.Timer
    "backup_1" -> Icons.Rounded.Save
    else -> Icons.Rounded.EmojiEvents
}

private fun shortDayLabel(key: String): String =
    try {
        val parts = key.split("-")
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        "${months[parts[1].toInt() - 1]} ${parts[2].toInt()}"
    } catch (_: Exception) {
        friendlyShortDate(key)
    }

/** Returns (current, target) milestone numbers for measurable achievements. */
private fun milestoneProgress(
    id: String,
    words: Int,
    streak: Int,
    chapters: Int,
    sprints: Int,
    books: Int,
    hasBackup: Boolean
): Pair<Int, Int>? = when (id) {
    "first_book" -> Pair(books.coerceIn(0, 1), 1)
    "words_10k" -> Pair(words.coerceIn(0, 10_000), 10_000)
    "words_50k" -> Pair(words.coerceIn(0, 50_000), 50_000)
    "words_100k" -> Pair(words.coerceIn(0, 100_000), 100_000)
    "streak_7" -> Pair(streak.coerceIn(0, 7), 7)
    "streak_30" -> Pair(streak.coerceIn(0, 30), 30)
    "chapters_50" -> Pair(chapters.coerceIn(0, 50), 50)
    "sprints_25" -> Pair(sprints.coerceIn(0, 25), 25)
    "backup_1" -> Pair(if (hasBackup) 1 else 0, 1)
    else -> null
}
