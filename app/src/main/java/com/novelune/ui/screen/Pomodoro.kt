package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.data.prefs.Sprint
import androidx.compose.runtime.remember
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pomodoro session clock. Held by the editor (not the panel) so the countdown
 * keeps running while the tool panel is closed.
 */
class PomodoroClock {
    var workMinutes by mutableStateOf(25)
    var onBreak by mutableStateOf(false)
    var running by mutableStateOf(false)
    var remaining by mutableStateOf(25 * 60)

    val totalSeconds: Int get() = (if (onBreak) BREAK_MINUTES else workMinutes) * 60

    /** 0f..1f elapsed fraction for the progress bar. */
    val elapsed: Float
        get() = if (totalSeconds == 0) 0f else (totalSeconds - remaining).coerceAtLeast(0).toFloat() / totalSeconds

    fun selectWorkMinutes(minutes: Int) {
        if (!running && !onBreak) {
            workMinutes = minutes
            remaining = minutes * 60
        }
    }

    fun start() { running = true }
    fun pause() { running = false }
    fun reset() {
        running = false
        remaining = totalSeconds
    }

    /** Flips work ↔ break at zero. Returns true when a work session just finished. */
    fun complete(): Boolean {
        val wasWork = !onBreak
        onBreak = !onBreak
        remaining = totalSeconds
        running = false
        return wasWork
    }

    companion object {
        const val BREAK_MINUTES = 5
    }
}

private fun clockLabel(totalSeconds: Int): String =
    "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)

/**
 * Sidebar panel: pomodoro focus sprint — countdown with progress, start/pause,
 * reset, work-length presets and today's completed count.
 */
@Composable
fun PomodoroPanel(
    clock: PomodoroClock,
    doneToday: Int,
    history: List<Sprint>,
    onWorkLength: (Int) -> Unit
) {
    Column {
        Text(
            if (clock.onBreak) "Break — step away from the page." else "Focused writing sprint. The clock keeps ticking while you write.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )

        Spacer(Modifier.height(16.dp))

        Text(
            clockLabel(clock.remaining),
            style = NoveluneTypography.headlineLarge.copy(fontSize = 44.sp, lineHeight = 50.sp),
            color = NoveluneColors.OnBackground
        )
        Text(
            if (clock.onBreak) "Break · ${PomodoroClock.BREAK_MINUTES} min" else "Work · ${clock.workMinutes} min",
            style = NoveluneTypography.labelMedium,
            color = NoveluneColors.TextDim,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(Modifier.height(14.dp))

        val barFraction by animateFloatAsState(
            targetValue = clock.elapsed.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
            label = "pomodoro-progress"
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(NoveluneColors.SurfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction)
                    .height(10.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(NoveluneColors.Primary)
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(
                text = if (clock.running) "Pause" else "Start",
                onClick = { if (clock.running) clock.pause() else clock.start() },
                height = 46.dp,
                modifier = Modifier.weight(1f)
            )
            PillButton(
                text = "Reset",
                onClick = { clock.reset() },
                variant = com.novelune.ui.components.PillVariant.Ghost,
                height = 46.dp,
                modifier = Modifier.weight(1f)
            )
        }

        if (!clock.running && !clock.onBreak) {
            Spacer(Modifier.height(16.dp))
            Text("Work length", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 50).forEach { minutes ->
                    PillChip(
                        label = "$minutes min",
                        onClick = { onWorkLength(minutes) },
                        selected = clock.workMinutes == minutes,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        SectionLabel("Today")
        Spacer(Modifier.height(6.dp))
        Text(
            when (doneToday) {
                0 -> "No pomodoros yet — the first one starts here."
                1 -> "1 pomodoro finished."
                else -> "$doneToday pomodoros finished."
            },
            style = NoveluneTypography.bodyMedium,
            color = if (doneToday > 0) NoveluneColors.OnBackground else NoveluneColors.TextDim
        )

        if (history.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            SectionLabel("Recent sprints")
            Spacer(Modifier.height(6.dp))
            val fmt = remember(history) { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }
            history.take(5).forEach { s ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${s.minutes} min focus", style = NoveluneTypography.bodySmall, color = NoveluneColors.OnBackground)
                    Text(
                        fmt.format(Date(s.endedAt)),
                        style = NoveluneTypography.labelMedium,
                        color = NoveluneColors.TextDim
                    )
                }
            }
        }
    }
}
