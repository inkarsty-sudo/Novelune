package com.novelune.domain.helpers

import org.junit.Assert.assertEquals
import org.junit.Test

class RevisionInsightsTest {
    @Test fun emptyTextHasZeroEstimates() {
        val result = revisionInsights(" \n\t")
        assertEquals(0, result.readingMinutes)
        assertEquals(0, result.speakingMinutes)
        assertEquals(0, result.uniqueWords)
        assertEquals(0, result.charactersWithoutWhitespace)
    }

    @Test fun repeatedWordsAreCaseInsensitiveAndUnicodeAware() {
        val result = revisionInsights("Été été. Don't don't stop.")
        assertEquals(listOf("don't" to 1, "été" to 1), result.repeatedWords)
        assertEquals(3, result.uniqueWords)
        assertEquals(1, result.readingMinutes)
    }

    @Test fun longParagraphAndTimeThresholds() {
        val text = List(201) { "word$it" }.joinToString(" ")
        val result = revisionInsights(text)
        assertEquals(1, result.longParagraphs)
        assertEquals(2, result.readingMinutes)
        assertEquals(2, result.speakingMinutes)
    }

    @Test fun paragraphThresholdIsStrict() {
        val paragraph = List(150) { "word" }.joinToString(" ")
        assertEquals(0, revisionInsights("$paragraph\r\n\r\nshort").longParagraphs)
    }
}
