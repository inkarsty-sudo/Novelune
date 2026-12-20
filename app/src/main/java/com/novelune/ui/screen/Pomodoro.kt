package com.novelune.ui.screen

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.prefs.Sprint
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.WavyProgressIndicator
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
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

/** Sidebar panel: pomodoro focus sprint — countdown, wavy progress, presets and history. */
@Composable
fun PomodoroPanel(
    clock: PomodoroClock,
    doneToday: Int,
    history: List<Sprint>,
    onWorkLength: (Int) -> Unit
) {
    Column {
        Text(
            if (clock.onBreak) "Break — step away from the page for a moment."
            else "A focused writing sprint. The clock keeps ticking while you write, even when this panel is closed.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )

        Spacer(Modifier.height(20.dp))

        Text(
            clockLabel(clock.remaining),
            style = NoveluneTypography.headlineLarge.copy(fontFamily = FontFamilyLiterata, fontSize = 56.sp, lineHeight = 60.sp),
            color = NoveluneColors.Primary
        )
        Text(
            if (clock.onBreak) "Break · ${PomodoroClock.BREAK_MINUTES} min" else "Writing sprint · ${clock.workMinutes} min",
            style = NoveluneTypography.labelMedium,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(Modifier.height(16.dp))

        val barFraction by animateFloatAsState(
            targetValue = clock.elapsed.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 1000, easing = LinearEasing),
            label = "pomodoro-progress"
        )
        WavyProgressIndicator(
            progress = barFraction,
            modifier = Modifier.fillMaxWidth(),
            height = 22.dp,
            flowing = clock.running
        )

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                text = if (clock.running) "Pause" else "Start",
                onClick = { if (clock.running) clock.pause() else clock.start() },
                height = 48.dp,
                modifier = Modifier.weight(1f)
            )
            PillButton(
                text = "Reset",
                onClick = { clock.reset() },
                variant = PillVariant.Outlined,
                height = 48.dp,
                modifier = Modifier.weight(1f)
            )
        }

        if (!clock.running && !clock.onBreak) {
            Spacer(Modifier.height(20.dp))
            Text("Work length", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

        Spacer(Modifier.height(22.dp))

        SectionLabel("Today")
        Spacer(Modifier.height(8.dp))
        Text(
            when (doneToday) {
                0 -> "No pomodoros yet — the first one starts here."
                1 -> "1 pomodoro finished today."
                else -> "$doneToday pomodoros finished today."
            },
            style = NoveluneTypography.bodyMedium,
            color = if (doneToday > 0) NoveluneColors.OnSurface else NoveluneColors.TextDim
        )

        if (history.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionLabel("Recent sprints")
            Spacer(Modifier.height(8.dp))
            val fmt = remember(history) { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }
            history.take(5).forEach { s ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .background(NoveluneColors.Surface, shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${s.minutes} min focus", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnSurface)
                    Text(
                        fmt.format(Date(s.endedAt)),
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextSecondary
                    )
                }
            }
        }
    }
}
