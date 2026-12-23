package com.novelune.domain.helpers

import java.util.Locale
import kotlin.math.ceil

/** Lightweight, language-independent prompts for a human editing pass, not corrections. */
data class RevisionInsights(
    val readingMinutes: Int,
    val speakingMinutes: Int,
    val uniqueWords: Int,
    val repeatedWords: List<Pair<String, Int>>,
    val longParagraphs: Int,
    val charactersWithoutWhitespace: Int
)

private val WORD = Regex("[\\p{L}\\p{N}]+(?:['’][\\p{L}\\p{N}]+)*")

fun revisionInsights(text: String): RevisionInsights {
    val words = WORD.findAll(text).map { it.value.lowercase(Locale.ROOT) }.toList()
    val repeats = words.zipWithNext().filter { (a, b) -> a == b }
        .groupingBy { it.first }.eachCount().entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { it.key to it.value }
    val paragraphs = text.split(Regex("\\r?\\n\\s*\\r?\\n"))
    return RevisionInsights(
        readingMinutes = ceil(words.size / 200.0).toInt(),
        speakingMinutes = ceil(words.size / 130.0).toInt(),
        uniqueWords = words.toSet().size,
        repeatedWords = repeats,
        longParagraphs = paragraphs.count { WORD.findAll(it).count() > 150 },
        charactersWithoutWhitespace = text.count { !it.isWhitespace() }
    )
}
