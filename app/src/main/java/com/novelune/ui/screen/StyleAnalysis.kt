package com.novelune.ui.screen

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography

/** Words too common to say anything about style. */
private val STOPWORDS = setOf(
    "the", "and", "that", "with", "this", "from", "was", "were", "have", "has", "had",
    "you", "your", "but", "not", "are", "for", "they", "said", "them", "his", "her",
    "she", "him", "its", "our", "out", "one", "all", "can", "who", "how", "when",
    "what", "where", "been", "would", "could", "there", "their", "about", "which",
    "will", "into", "than", "then", "these", "those", "he", "we", "us",
    "on", "as", "at", "by", "an", "a", "of", "to", "in", "is", "it", "or", "if", "so", "do",
    "no", "up", "down", "i", "my", "me", "be", "am", "being", "did", "does", "done",
    "get", "got", "like", "just", "over", "also", "more", "most", "some", "any", "very"
)

internal data class StyleReport(
    val wordCount: Int,
    val charCount: Int,
    val paragraphCount: Int,
    val sentenceCount: Int,
    val avgSentenceWords: Double,
    val shortestSentenceWords: Int,
    val longestSentenceWords: Int,
    val fleschEase: Double,
    val fkGrade: Double,
    val topWords: List<Pair<String, Int>>
)

/** Very rough syllable counter: vowel groups, silent-e adjustment, floor of 1. */
private fun syllables(word: String): Int {
    val w = word.lowercase().filter { it.isLetter() }
    if (w.isEmpty()) return 0
    var count = 0
    var prevVowel = false
    for (ch in w) {
        val vowel = ch in "aeiouy"
        if (vowel && !prevVowel) count++
        prevVowel = vowel
    }
    if (w.length > 2 && w.endsWith("e") && !w.endsWith("le") && count > 1) count--
    return count.coerceAtLeast(1)
}

/** Pure-text style analysis: readability, sentence stats, most-used words. */
internal fun analyzeStyle(text: String): StyleReport? {
    val paragraphs = text.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
    val words = text.split(Regex("\\s+")).filter { w -> w.any { it.isLetter() } }
    if (words.isEmpty()) return null

    val sentences = text
        .split(Regex("(?<=[.!?…])\\s+"))
        .map { it.trim() }
        .filter { s -> s.any { it.isLetter() } }
    val sentenceWordCounts = sentences.map { s ->
        s.split(Regex("\\s+")).count { w -> w.any { it.isLetter() } }
    }

    val syllableTotal = words.sumOf { syllables(it) }
    val sentencesForCalc = sentences.size.coerceAtLeast(1)
    val wordsPerSentence = words.size.toDouble() / sentencesForCalc
    val syllablesPerWord = syllableTotal.toDouble() / words.size
    val fleschEase = 206.835 - 1.015 * wordsPerSentence - 84.6 * syllablesPerWord
    val fkGrade = 0.39 * wordsPerSentence + 11.8 * syllablesPerWord - 15.59

    val frequencies = words
        .map { w -> w.lowercase().trim { !it.isLetter() } }
        .filter { it.length >= 3 && it !in STOPWORDS }
        .groupingBy { it }
        .eachCount()
    val topWords = frequencies.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(5)
        .map { it.key to it.value }

    return StyleReport(
        wordCount = words.size,
        charCount = text.length,
        paragraphCount = paragraphs.size,
        sentenceCount = sentences.size,
        avgSentenceWords = if (sentences.isEmpty()) 0.0 else words.size.toDouble() / sentences.size,
        shortestSentenceWords = sentenceWordCounts.minOrNull() ?: 0,
        longestSentenceWords = sentenceWordCounts.maxOrNull() ?: 0,
        fleschEase = fleschEase,
        fkGrade = fkGrade,
        topWords = topWords
    )
}

private fun easeLabel(ease: Double): String = when {
    ease >= 80 -> "Very easy"
    ease >= 60 -> "Easy"
    ease >= 50 -> "Standard"
    ease >= 30 -> "Difficult"
    else -> "Very difficult"
}

/** Sidebar panel: readability, sentence-length stats and most-used words. */
@Composable
fun AnalysisPanel(text: String) {
    val report = remember(text) { analyzeStyle(text) }

    if (report == null) {
        Text(
            "Write a little first — the analysis appears here as the chapter grows.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )
        return
    }

    Column {
        SectionLabel("Readability")
        Spacer(Modifier.height(8.dp))
        AnalysisRow(label = "Reading ease", value = "${report.fleschEase.toInt()}")
        AnalysisRow(label = "Style", value = easeLabel(report.fleschEase))
        AnalysisRow(
            label = "Grade level",
            value = if (report.sentenceCount == 0) "—" else "%.1f".format(report.fkGrade)
        )
        Text(
            "Higher reading-ease scores read more smoothly.",
            style = NoveluneTypography.bodySmall,
            color = NoveluneColors.TextDim,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
        )

        Spacer(Modifier.height(14.dp))
        SectionLabel("Sentences")
        Spacer(Modifier.height(8.dp))
        AnalysisRow(label = "Average length", value = "${"%.0f".format(report.avgSentenceWords)} words")
        AnalysisRow(
            label = "Shortest to longest",
            value = "${report.shortestSentenceWords}–${report.longestSentenceWords}"
        )
        AnalysisRow(label = "Total sentences", value = "${report.sentenceCount}")

        Spacer(Modifier.height(14.dp))
        SectionLabel("Most used words")
        Spacer(Modifier.height(8.dp))
        if (report.topWords.isEmpty()) {
            Text(
                "Nothing stands out yet.",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim
            )
        } else {
            report.topWords.forEach { (word, count) ->
                AnalysisRow(label = word, value = "×$count")
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionLabel("Totals")
        Spacer(Modifier.height(8.dp))
        AnalysisRow(label = "Words", value = "${report.wordCount}")
        AnalysisRow(label = "Paragraphs", value = "${report.paragraphCount}")
        AnalysisRow(label = "Characters", value = "${report.charCount}")
    }
}

@Composable
private fun AnalysisRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(NoveluneShapes.small)
            .background(NoveluneColors.Surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            label,
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = NoveluneTypography.titleSmall,
            color = NoveluneColors.OnSurface,
            textAlign = TextAlign.End,
            maxLines = 2
        )
    }
}
