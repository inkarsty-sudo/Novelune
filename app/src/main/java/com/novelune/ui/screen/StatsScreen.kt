package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.novelune.ui.theme.MotionTokens
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.key
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.dateKey
import com.novelune.domain.model.Achievements
import com.novelune.domain.helpers.friendlyShortDate
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PageBackground
import com.novelune.ui.components.PageHeader
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.TwinkleSparkle
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.StatsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.width

/** Stats — daily words bar chart (7/30 days), streak sparkle, per-book totals. */
@Composable
fun StatsScreen(
    repository: NoveluneRepository
) {
    val viewModel: StatsViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository) { AppViewModelFactory(repository) }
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

    // unlock any achievements the current stats satisfy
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

    var daysWindow by remember { mutableStateOf(7) }
    val days = sessions.takeLast(daysWindow)
    val maxWords = maxOf(1, days.maxOfOrNull { it.second } ?: 1)

    PageBackground(glowHeight = 420.dp) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        PageHeader(
            eyebrow = "Progress",
            title = "Stats",
            subtitle = "How you're writing.",
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 12.dp)
        )

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(14.dp))

            // streak card
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainerHigh) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TwinkleSparkle(
                        modifier = Modifier.size(30.dp),
                        color = NoveluneColors.Primary,
                        size = 30.dp
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$streakAnimated day streak", style = NoveluneTypography.headlineMedium.copy(lineHeight = 30.sp), color = NoveluneColors.OnBackground)
                        Text("Words written today: $todayWords", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary)
                    }
                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(32.dp))
                }
            }

            Spacer(Modifier.height(14.dp))

            // all-time total
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("All-time words", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                        Text("Everything you've written in Novelune", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                        Text(
                            "≈ ${((allTimeWords + 199) / 200).coerceAtLeast(1)} min read at 200 wpm",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextSecondary
                        )
                    }
                    Text(
                        java.text.NumberFormat.getIntegerInstance().format(allTimeAnimated),
                        style = NoveluneTypography.titleLarge.copy(fontSize = 20.sp),
                        color = NoveluneColors.Primary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Chart
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Daily words", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
                        PillChip("7", onClick = { daysWindow = 7 }, selected = daysWindow == 7)
                        PillChip("30", onClick = { daysWindow = 30 }, selected = daysWindow == 30)
                    }
                    Spacer(Modifier.height(16.dp))
                    key(daysWindow) {
                        var grow by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { grow = true }
                        val chartProgress by animateFloatAsState(
                            targetValue = if (grow) 1f else 0f,
                            animationSpec = MotionTokens.Standard,
                            label = "chart-grow"
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        ) {
                            if (days.isEmpty()) return@Canvas
                            val n = days.size
                            val barSlot = size.width / n.toFloat()
                            val barWidth = (barSlot * 0.52f).coerceAtMost(28.dp.toPx())
                            val maxStart = if (n > 1) 0.4f * (n - 1) / n else 0f
                            val span = (1f - maxStart).coerceAtLeast(0.01f)
                            days.forEachIndexed { i, (date, words) ->
                                val start = if (n > 1) 0.4f * i / n else 0f
                                val barP = ((chartProgress - start) / span).coerceIn(0f, 1f)
                                val barHeight = size.height * (words.toFloat() / maxWords.toFloat()) * barP
                                val x = i * barSlot + (barSlot - barWidth) / 2f
                                val y = size.height - barHeight
                                drawRoundRect(
                                    color = NoveluneColors.Primary,
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (days.isEmpty()) {
                        Text("No data yet — start writing!", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim)
                    } else {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        days.forEach { (date, _) ->
                            Text(
                                text = friendlyShortDate(date),
                                style = NoveluneTypography.labelMedium,
                                color = NoveluneColors.TextDim
                            )
                        }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // activity heatmap — last 12 weeks
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Activity", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
                        Text("last 12 weeks", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                    }
                    Spacer(Modifier.height(14.dp))

                    val heatmap = remember(sessions84) {
                        val map = sessions84.toMap()
                        val base = java.util.Calendar.getInstance().apply {
                            add(java.util.Calendar.DAY_OF_YEAR, -83)
                        }
                        Array(7) { IntArray(12) { -1 } }.also { grid ->
                            repeat(84) { offset ->
                                val cal = base.clone() as java.util.Calendar
                                cal.add(java.util.Calendar.DAY_OF_YEAR, offset)
                                val row = cal.get(java.util.Calendar.DAY_OF_WEEK) - 1
                                val col = offset / 7
                                grid[row][col] = map[dateKey(cal.time)] ?: 0
                            }
                        }
                    }
                    val goal = dailyGoal.coerceAtLeast(1)
                    val dayLabels = listOf("", "M", "", "W", "", "F", "")

                    heatmap.forEachIndexed { row, cells ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                dayLabels[row],
                                style = NoveluneTypography.labelMedium,
                                color = NoveluneColors.TextDim,
                                modifier = Modifier.width(14.dp)
                            )
                            cells.forEachIndexed { col, words ->
                                if (words < 0) {
                                    Box(modifier = Modifier.size(18.dp))
                                } else {
                                    val color = when {
                                        words <= 0 -> NoveluneColors.SurfaceContainerHigh
                                        words < goal / 2 -> NoveluneColors.Primary.copy(alpha = 0.35f)
                                        words < goal -> NoveluneColors.Primary.copy(alpha = 0.65f)
                                        else -> NoveluneColors.Primary
                                    }
                                    var shown by remember { mutableStateOf(false) }
                                    LaunchedEffect(Unit) {
                                        delay(col * 28L)
                                        shown = true
                                    }
                                    val cell by animateFloatAsState(
                                        targetValue = if (shown) 1f else 0f,
                                        animationSpec = MotionTokens.enter(MotionTokens.SHORT + 100),
                                        label = "heat-cell"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .graphicsLayer {
                                                alpha = cell
                                                scaleX = 0.4f + 0.6f * cell
                                                scaleY = 0.4f + 0.6f * cell
                                            }
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(color)
                                    )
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
                        Text("Less", style = NoveluneTypography.labelMedium, color = NoveluneColors.TextDim)
                        Spacer(Modifier.width(6.dp))
                        listOf(
                            NoveluneColors.SurfaceContainerHigh,
                            NoveluneColors.Primary.copy(alpha = 0.35f),
                            NoveluneColors.Primary.copy(alpha = 0.65f),
                            NoveluneColors.Primary
                        ).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(c)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("More", style = NoveluneTypography.labelMedium, color = NoveluneColors.TextDim)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // per-book totals
            // achievements
            SectionLabel("Achievements")
            Spacer(Modifier.height(10.dp))
            Achievements.all.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { a ->
                        val got = a.id in unlocked
                        AppCard(
                            modifier = Modifier.weight(1f),
                            background = if (got) NoveluneColors.PrimaryContainer else NoveluneColors.Surface
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Icon(
                                    if (got) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (got) NoveluneColors.OnPrimaryContainer else NoveluneColors.TextDim,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    a.title,
                                    style = NoveluneTypography.labelLarge,
                                    color = if (got) NoveluneColors.OnBackground else NoveluneColors.TextSecondary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    a.description,
                                    style = NoveluneTypography.bodySmall,
                                    color = NoveluneColors.TextDim,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                    if (row.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(6.dp))
            SectionLabel("Per book")
            Spacer(Modifier.height(10.dp))
            perBook.forEach { total ->
                AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), background = NoveluneColors.Surface) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.PrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(total.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, maxLines = 1)
                            Text("${total.chapters} ${if (total.chapters == 1) "chapter" else "chapters"}", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                        Text("${total.words}", style = NoveluneTypography.titleLarge.copy(fontSize = 20.sp), color = NoveluneColors.Primary)
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
    }
}
