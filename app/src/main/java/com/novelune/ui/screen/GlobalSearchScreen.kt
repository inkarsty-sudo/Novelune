package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.Book
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.countWords
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.AuroraBackdrop
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.StaggeredReveal
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.LibraryViewModel

/** What the library-wide search should look through. */
enum class SearchScope(val label: String) {
    All("All"),
    Chapters("Chapters"),
    Books("Books"),
    Bible("Bible")
}

/** One chapter hit: where it lives plus a highlighted snippet. */
data class ChapterHit(
    val chapter: Chapter,
    val book: Book,
    val snippet: AnnotatedString,
    val matches: Int
)

/** One Story Bible hit. */
data class BibleHit(
    val entry: BibleEntry,
    val bookTitle: String,
    val snippet: AnnotatedString
)

/**
 * Global search — looks through every chapter, book title and Story Bible entry in
 * the library at once. Chapter hits jump straight to that chapter in the editor.
 */
@Composable
fun GlobalSearchScreen(
    repository: NoveluneRepository,
    onBack: () -> Unit,
    onOpenChapter: (bookId: Long, chapterId: Long) -> Unit,
    onOpenBook: (bookId: Long) -> Unit
) {
    val viewModel: LibraryViewModel = viewModel(
        factory = remember(repository) { AppViewModelFactory(repository) }
    )
    val books by viewModel.books.collectAsState()
    val chapterFlow = remember(repository) { repository.allChapters() }
    val bibleFlow = remember(repository) { repository.allBibleEntries() }
    val allChapters by chapterFlow.collectAsState(initial = emptyList())
    val allBible by bibleFlow.collectAsState(initial = emptyList())

    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(SearchScope.All) }

    val needle = query.trim()
    val booksById = remember(books) { books.associateBy { it.id } }

    val bookHits = remember(needle, books) {
        if (needle.isEmpty()) emptyList()
        else books.filter { it.title.contains(needle, ignoreCase = true) }.take(15)
    }

    val chapterHits = remember(needle, allChapters, booksById) {
        if (needle.isEmpty()) emptyList()
        else allChapters
            .mapNotNull { chapter ->
                val book = booksById[chapter.bookId] ?: return@mapNotNull null
                val inTitle = chapter.title.contains(needle, ignoreCase = true)
                val occurrences = countOccurrences(chapter.content, needle)
                if (!inTitle && occurrences == 0) return@mapNotNull null
                val snippet = snippetFor(chapter.content, needle)
                    ?: AnnotatedString(chapter.title)
                ChapterHit(chapter, book, snippet, occurrences)
            }
            .sortedByDescending { it.chapter.updatedAt }
            .take(30)
    }

    val bibleHits = remember(needle, allBible, booksById) {
        if (needle.isEmpty()) emptyList()
        else allBible
            .mapNotNull { entry ->
                val haystack = entry.title + " " + entry.summary + " " + entry.notes
                if (!haystack.contains(needle, ignoreCase = true)) return@mapNotNull null
                BibleHit(
                    entry = entry,
                    bookTitle = booksById[entry.bookId]?.title ?: "Book",
                    snippet = snippetFor(haystack, needle) ?: AnnotatedString(entry.title)
                )
            }
            .take(20)
    }

    val showChapters = scope == SearchScope.All || scope == SearchScope.Chapters
    val showBooks = scope == SearchScope.All || scope == SearchScope.Books
    val showBible = scope == SearchScope.All || scope == SearchScope.Bible
    val totalHits = (if (showChapters) chapterHits.size else 0) +
        (if (showBooks) bookHits.size else 0) +
        (if (showBible) bibleHits.size else 0)

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(180)
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
    ) {
        AuroraBackdrop(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .align(Alignment.TopCenter),
            strength = 0.13f
        )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 18.dp, top = 48.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = NoveluneColors.OnBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Search", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground)
                Text(
                    if (needle.isEmpty()) "Every chapter, book and bible entry"
                    else "$totalHits ${if (totalHits == 1) "match" else "matches"} across the library",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp)
                .focusRequester(focusRequester),
            placeholder = { Text("Search everything…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NoveluneColors.TextSecondary) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = NoveluneColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(100.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                focusedTextColor = NoveluneColors.OnBackground,
                unfocusedTextColor = NoveluneColors.OnBackground
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchScope.entries.forEach { option ->
                PillChip(
                    label = option.label,
                    onClick = { scope = option },
                    selected = scope == option
                )
            }
        }

        if (needle.isEmpty()) {
            SearchHint()
        } else if (totalHits == 0) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Nothing found", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Try a shorter word — search looks through full chapter text.",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 14.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showChapters && chapterHits.isNotEmpty()) {
                    item(key = "h-chapters") { SectionLabel("Chapters · ${chapterHits.size}") }
                    itemsIndexed(chapterHits, key = { _, hit -> "c" + hit.chapter.id }) { index, hit ->
                        StaggeredReveal(index = index, modifier = Modifier.fillMaxWidth()) {
                            SearchResultRow(
                                icon = Icons.Rounded.AutoStories,
                                title = hit.chapter.title,
                                subtitle = "${hit.book.title} · ${hit.matches} ${if (hit.matches == 1) "hit" else "hits"} · ${countWords(hit.chapter.content)} words",
                                snippet = hit.snippet,
                                onClick = { onOpenChapter(hit.book.id, hit.chapter.id) }
                            )
                        }
                    }
                }
                if (showBooks && bookHits.isNotEmpty()) {
                    item(key = "h-books") { SectionLabel("Books · ${bookHits.size}") }
                    itemsIndexed(bookHits, key = { _, book -> "b" + book.id }) { index, book ->
                        StaggeredReveal(index = index, modifier = Modifier.fillMaxWidth()) {
                            SearchResultRow(
                                icon = Icons.Rounded.Book,
                                title = book.title,
                                subtitle = "${book.genreName} · ${book.penName.ifBlank { "Unknown author" }}",
                                snippet = null,
                                onClick = { onOpenBook(book.id) }
                            )
                        }
                    }
                }
                if (showBible && bibleHits.isNotEmpty()) {
                    item(key = "h-bible") { SectionLabel("Story Bible · ${bibleHits.size}") }
                    itemsIndexed(bibleHits, key = { _, hit -> "s" + hit.entry.id }) { index, hit ->
                        StaggeredReveal(index = index, modifier = Modifier.fillMaxWidth()) {
                            SearchResultRow(
                                icon = Icons.Rounded.MenuBook,
                                title = hit.entry.title,
                                subtitle = "${hit.bookTitle} · ${hit.entry.type.displayName}",
                                snippet = hit.snippet,
                                onClick = { onOpenBook(hit.entry.bookId) }
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SearchHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .padding(top = 34.dp)
    ) {
        SectionLabel("Search the whole library")
        Spacer(Modifier.height(8.dp))
        Text(
            "Type any word and Novelune looks through every chapter of every book, plus titles and the Story Bible. Tap a chapter hit to jump straight to the line.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip("characters", onClick = null)
            PillChip("places", onClick = null)
            PillChip("plot beats", onClick = null)
        }
    }
}

@Composable
private fun SearchResultRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    snippet: AnnotatedString?,
    onClick: () -> Unit
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        background = NoveluneColors.Surface,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(NoveluneColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, maxLines = 1)
                Text(subtitle, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim, maxLines = 1)
                if (snippet != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(snippet, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary, maxLines = 3)
                }
            }
        }
    }
}

/** Case-insensitive occurrence count (capped, we only need "how many"). */
private fun countOccurrences(text: String, needle: String, cap: Int = 999): Int {
    if (needle.isEmpty()) return 0
    var index = 0
    var count = 0
    while (count < cap) {
        val found = text.indexOf(needle, index, ignoreCase = true)
        if (found < 0) break
        count++
        index = found + needle.length
    }
    return count
}

/** A ~150-character window around the first match with the match highlighted. */
private fun snippetFor(text: String, needle: String): AnnotatedString? {
    if (needle.isEmpty() || text.isBlank()) return null
    val found = text.indexOf(needle, ignoreCase = true)
    if (found < 0) return null
    val start = (found - 50).coerceAtLeast(0)
    val end = (found + needle.length + 110).coerceAtMost(text.length)
    val raw = text.substring(start, end).replace(Regex("\\s+"), " ").trim()
    val lead = if (start > 0) "… " else ""
    val tail = if (end < text.length) " …" else ""
    val body = lead + raw + tail
    val localStart = body.indexOf(needle, ignoreCase = true)
    return buildAnnotatedString {
        if (localStart < 0 || needle.isEmpty()) {
            append(body)
            return@buildAnnotatedString
        }
        append(body.substring(0, localStart))
        pushStyle(SpanStyle(color = NoveluneColors.Primary, fontWeight = FontWeight.SemiBold))
        append(body.substring(localStart, localStart + needle.length))
        pop()
        append(body.substring(localStart + needle.length))
    }
}
