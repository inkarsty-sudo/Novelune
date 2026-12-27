package com.novelune.domain.helpers

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** "yyyy-MM-dd" in the device timezone. */
fun todayKey(): String = dateKey(Calendar.getInstance().time)

fun dateKey(date: Date): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

fun greetingFor(now: Calendar = Calendar.getInstance()): String = when (now.get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

/** "Today", "Yesterday", or a formatted date. */
fun friendlyDate(timestamp: Long, now: Calendar = Calendar.getInstance()): String {
    if (timestamp <= 0) return "Never"
    val cal = Calendar.getInstance()
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

    cal.timeInMillis = timestamp
    if (sameDay(cal, today)) return "Today"
    if (sameDay(cal, yesterday)) return "Yesterday"

    val diffMs = cal.timeInMillis - today.timeInMillis
    val dayDiff = Math.floorDiv(diffMs, 24L * 60 * 60 * 1000).toInt()
    return when {
        dayDiff == -2 -> "2 days ago"
        dayDiff == -3 -> "3 days ago"
        dayDiff == -4 -> "4 days ago"
        dayDiff == -5 -> "5 days ago"
        dayDiff == -6 -> "6 days ago"
        dayDiff in -13..-7 -> "1 week ago"
        dayDiff in -27..-14 -> "2 weeks ago"
        dayDiff in -59..-28 -> "3 weeks ago"
        dayDiff in -90..-60 -> "1 month ago"
        else -> SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(timestamp))
    }
}

private fun sameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

/** Format "yyyy-MM-dd" into a friendly label like "Today", "Yesterday" or "Jan 4". */
fun friendlyShortDate(dateKey: String): String {
    return when {
        dateKey == todayKey() -> "Today"
        dateKey == dateKey(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time) -> "Yesterday"
        else -> {
            try {
                val parts = dateKey.split("-")
                val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                "${months[parts[1].toInt() - 1]} ${parts[2].toInt()}"
            } catch (e: Exception) {
                dateKey
            }
        }
    }
}

/** Small, encouraging lines shown under the home greeting — one per day. */
private val NUDGES = listOf(
    "Let's keep your stories alive.",
    "One scene is enough for today.",
    "The middle is where it gets good.",
    "Write the messy version first.",
    "Your characters have been waiting.",
    "Small words, stacked high.",
    "Say it plainly, then make it sing.",
    "Somebody out there needs this chapter."
)

/** A gentle nudge for today — deterministic per day, no randomness on recomposition. */
fun dailyNudge(now: Calendar = Calendar.getInstance()): String {
    val seed = now.get(Calendar.YEAR) * 366 + now.get(Calendar.DAY_OF_YEAR)
    return NUDGES[Math.floorMod(seed, NUDGES.size)]
}

/** Editorial long date for page eyebrows, e.g. "Friday, 26 December". */
fun editorialDate(now: Calendar = Calendar.getInstance()): String =
    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now.time)

/** "Today · 14:32", "Yesterday · 09:12" or "Jan 4 · 08:20" — used for snapshots. */
fun timeLabel(timestamp: Long): String {
    val day = friendlyShortDate(dateKey(Date(timestamp)))
    val clock = SimpleDateFormat("HH:mm", Locale.US).format(Date(timestamp))
    return "$day · $clock"
}

/** A day key N days ago from today. */
fun daysAgoKey(n: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -n)
    return dateKey(cal.time)
}

/** Streak: number of consecutive days (including today) that have word counts > 0. */
fun dayStreak(datesWithWords: Set<String>): Int {
    var streak = 0
    val cal = Calendar.getInstance()
    while (true) {
        if (dateKey(cal.time) in datesWithWords) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        } else {
            break
        }
    }
    return streak
}
