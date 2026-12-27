package com.novelune.domain.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** The home greeting nudge must be stable within a day and rotate over time. */
class DailyNudgeTest {

    @Test
    fun sameDayAlwaysGivesTheSameNudge() {
        val morning = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 4, 7, 30, 0)
        }
        val lateNight = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 4, 23, 55, 0)
        }
        assertEquals(dailyNudge(morning), dailyNudge(lateNight))
    }

    @Test
    fun nudgesRotateAndAreNeverBlank() {
        val seen = HashSet<String>()
        val cal = Calendar.getInstance()
        for (offset in 0 until 14) {
            cal.set(2026, Calendar.JANUARY, 1, 9, 0, 0)
            cal.add(Calendar.DAY_OF_YEAR, offset)
            val nudge = dailyNudge(cal)
            assertTrue(nudge.isNotBlank())
            seen.add(nudge)
        }
        assertTrue("expected more than one nudge across two weeks", seen.size > 1)
    }
}
