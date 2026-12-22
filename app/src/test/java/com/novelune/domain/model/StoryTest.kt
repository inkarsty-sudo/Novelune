package com.novelune.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StoryTest {

    private fun entry(title: String, aliases: String = "") =
        BibleEntry(1, 1, BibleType.Characters, title, "", "", 0, aliases = aliases)

    private fun chapter(id: Long, order: Int, content: String) =
        Chapter(id, 1, "Ch $id", content, order, ChapterStatus.Draft, 0)

    @Test fun namesCombineTitleAndAliasesAndSkipPlaceholders() {
        assertEquals(listOf("Mira Vale", "Mira"), entry("Mira Vale", " Mira, ,Mira ").names())
        assertEquals(emptyList<String>(), entry(UNTITLED_ENTRY).names())
        assertEquals(listOf("the captain"), entry("", "the captain").names())
    }

    @Test fun mentionsMatchWholeWordsOnly() {
        assertEquals(2, countMentions("Ana saw Ana's mother, Anabel, in Havana.", listOf("Ana")))
        assertEquals(1, countMentions("Élodie rit. Mélodie pleure.", listOf("Élodie")))
        assertEquals(1, countMentions("Il parle d'Aldric.", listOf("Aldric")))
    }

    @Test fun namesDoNotMatchEverydayWords() {
        assertEquals(1, countMentions("I will ask Will.", listOf("Will")))
    }

    @Test fun lowerCaseNamesMayStartASentence() {
        assertEquals(2, countMentions("The captain left. Then the captain died.", listOf("the captain")))
    }

    @Test fun overlappingNamesCountOnceAndSpanLineBreaks() {
        assertEquals(2, countMentions("Mira\nVale smiled. Mira left.", listOf("Mira", "Mira Vale")))
    }

    @Test fun regexCharactersInNamesAreLiteral() {
        assertEquals(1, countMentions("Agent K.(2) and KX2", listOf("K.(2)")))
        assertNull(mentionRegex(listOf(" ", "")))
    }

    @Test fun appearancesMergeMentionsWithManualLinksInReadingOrder() {
        val chapters = listOf(chapter(10, 2, "Mira."), chapter(11, 0, "nobody"), chapter(12, 1, "nobody"))
        val links = listOf(EntryChapterLink(1, 11), EntryChapterLink(2, 12))
        val result = chapterAppearances(entry("Mira"), chapters, links)
        assertEquals(listOf(11L, 10L), result.map { it.chapter.id })
        assertEquals(listOf(0, 1), result.map { it.mentions })
        assertEquals(listOf(true, false), result.map { it.linked })
    }

    @Test fun fieldEditsKeepTheirPosition() {
        val fields = listOf(EntryField("Age", "30"), EntryField("Goal", "Win"))
        assertEquals(listOf(EntryField("Age", "31"), EntryField("Goal", "Win")), fields.withValue("age", "31"))
        assertEquals("", fields.valueOf("Fear"))
        assertEquals(3, fields.withValue("Fear", "Heights").size)
    }
}
