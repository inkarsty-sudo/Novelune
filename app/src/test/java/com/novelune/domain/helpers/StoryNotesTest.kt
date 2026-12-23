package com.novelune.domain.helpers

import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.BibleType
import com.novelune.domain.model.EntryField
import com.novelune.domain.model.EntryRelation
import com.novelune.domain.model.TimelineEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryNotesTest {
    private val mira = BibleEntry(
        1, 1, BibleType.Characters, "Mira", "A thief", "", 0,
        aliases = "the fox", status = "Missing", fields = listOf(EntryField("Goal", "Escape"), EntryField("Age", ""))
    )
    private val port = BibleEntry(2, 1, BibleType.Locations, "Port Vale", "", "", 1)
    private val secret = BibleEntry(3, 1, BibleType.Characters, "Aldric", "The hidden king", "", 2)
    private val entries = listOf(mira, port, secret)
    private val relations = listOf(EntryRelation(1, 1, 1, 2, "lives in"))
    private val events = listOf(
        TimelineEvent(1, 1, "Fire", "Year 1", "It burns", null, 0, listOf(1)),
        TimelineEvent(2, 1, "Coronation", "", "", null, 1, listOf(3))
    )

    @Test fun onlyEntriesNamedInTheTextAreShared() {
        val notes = buildStoryNotes("The fox ran.", entries, relations, events, 10_000)
        assertEquals(listOf("Mira"), notes.titles)
        listOf("Status: Missing", "Goal: Escape", "Mira — lives in — Port Vale", "Year 1 — Fire. It burns").forEach {
            assertTrue(it, it in notes.text)
        }
        assertFalse("Aldric" in notes.text || "Coronation" in notes.text || "Age" in notes.text)
    }

    @Test fun nothingNamedMeansNothingShared() {
        assertEquals(StoryNotes(emptyList(), ""), buildStoryNotes("Rain.", entries, relations, events, 10_000))
    }

    @Test fun limitDropsWholeEntriesAndTheirTitles() {
        val long = mira.copy(notes = "x".repeat(500))
        val notes = buildStoryNotes("Mira in Port Vale", listOf(long, port), emptyList(), emptyList(), 200)
        assertEquals(listOf("Port Vale"), notes.titles)
        assertTrue(notes.text.length <= 200)
    }
}
