package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.countWords
import com.novelune.ui.components.PillChip
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes

/** One match of the query inside one chapter, with a snippet for the result row. */
internal data class BookSearchHit(
    val chapterId: Long,
    val chapterTitle: String,
    val chapterPos: Int,
    val start: Int,
    val end: Int,
    val snippetBefore: String,
    val match: String,
    val snippetAfter: String
)

private const val MAX_HITS = 100
private const val SNIPPET_PAD = 36

/** Case-insensitive literal search across every chapter, capped at [MAX_HITS]. */
internal fun searchBook(chapters: List<Chapter>, query: String): List<BookSearchHit> {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return emptyList()
    val sorted = chapters.sortedBy { it.sortOrder }
    val hits = mutableListOf<BookSearchHit>()
    for ((index, chapter) in sorted.withIndex()) {
        val text = chapter.content
        val haystack = text.lowercase()
        var at = haystack.indexOf(needle)
        while (at >= 0 && hits.size < MAX_HITS) {
            val from = (at - SNIPPET_PAD).coerceAtLeast(0)
            val matchEnd = (at + needle.length).coerceAtMost(text.length)
            val to = (matchEnd + SNIPPET_PAD).coerceAtMost(text.length)
            hits.add(
                BookSearchHit(
                    chapterId = chapter.id,
                    chapterTitle = chapter.title,
                    chapterPos = index + 1,
                    start = at,
                    end = matchEnd,
                    snippetBefore = text.substring(from, at),
                    match = text.substring(at, matchEnd),
                    snippetAfter = text.substring(matchEnd, to)
                )
            )
            at = haystack.indexOf(needle, startIndex = matchEnd)
        }
        if (hits.size >= MAX_HITS) break
    }
    return hits
}

/**
 * Sidebar panel: search every chapter at once (optional tag filter), with
 * highlighted snippets — tapping a hit jumps to that chapter and selects the match.
 */
@Composable
fun SearchPanel(
    chapters: List<Chapter>,
    tags: Map<Long, List<String>>,
    onOpen: (chapterId: Long, start: Int, end: Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var tagFilter by remember { mutableStateOf<String?>(null) }

    val hits = remember(chapters, query) { searchBook(chapters, query) }
    val availableTags = remember(tags, chapters) {
        chapters.flatMap { tags[it.id].orEmpty() }.distinct().sorted()
    }
    val shown = if (tagFilter == null) hits else hits.filter { tagFilter in tags[it.chapterId].orEmpty() }
    val chapterCount = shown.map { it.chapterId }.distinct().size
    val matchedWords = remember(shown) {
        val ids = shown.map { it.chapterId }.toSet()
        chapters.filter { it.id in ids }.sumOf { countWords(it.content) }
    }

    Column {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Search every chapter…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim)
            },
            singleLine = true,
            shape = NoveluneShapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                focusedTextColor = NoveluneColors.OnBackground,
                unfocusedTextColor = NoveluneColors.OnBackground,
                cursorColor = NoveluneColors.Primary
            )
        )

        if (availableTags.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                availableTags.chunked(3).forEach { rowTags ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowTags.forEach { tag ->
                            PillChip(
                                label = "#$tag",
                                onClick = { tagFilter = if (tagFilter == tag) null else tag },
                                selected = tagFilter == tag,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        // pad the row so short tag rows keep equal columns
                        repeat(3 - rowTags.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            when {
                query.isBlank() -> "Type to search ${chapters.size} chapter${if (chapters.size == 1) "" else "s"}"
                shown.isEmpty() -> if (tagFilter != null) "No results for this tag" else "No results"
                else -> "${shown.size} result${if (shown.size == 1) "" else "s"} in $chapterCount chapter${if (chapterCount == 1) "" else "s"} · $matchedWords words"
            },
            style = NoveluneTypography.bodyMedium,
            color = if (query.isNotBlank() && shown.isEmpty()) NoveluneColors.TextDim else NoveluneColors.OnBackground
        )

        if (query.isNotBlank() && tagFilter != null) {
            Text(
                "Filtered by #$tagFilter",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.Primary
            )
        }

        Spacer(Modifier.height(8.dp))

        shown.take(30).forEach { hit ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(NoveluneShapes.small)
                    .background(NoveluneColors.Surface)
                    .clickable(onClickLabel = "Open match") {
                        onOpen(hit.chapterId, hit.start, hit.end)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Ch. ${hit.chapterPos} — ${hit.chapterTitle}",
                        style = NoveluneTypography.labelMedium,
                        color = NoveluneColors.Primary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        buildAnnotatedString {
                            append(hit.snippetBefore)
                            withStyle(
                                SpanStyle(
                                    color = NoveluneColors.OnBackground,
                                    background = NoveluneColors.PrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            ) { append(hit.match) }
                            append(hit.snippetAfter)
                        },
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextSecondary,
                        maxLines = 2
                    )
                }
            }
        }

        if (shown.size > 30) {
            Text(
                "+${shown.size - 30} more — refine your search",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim
            )
        }
    }
}
