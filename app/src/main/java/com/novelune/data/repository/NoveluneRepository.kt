package com.novelune.data.repository

import com.novelune.data.local.dao.BibleDao
import com.novelune.data.local.dao.BookDao
import com.novelune.data.local.dao.ChapterDao
import com.novelune.data.local.dao.DailySessionDao
import com.novelune.data.local.entity.BibleEntryEntity
import com.novelune.data.local.entity.BookEntity
import com.novelune.data.local.entity.ChapterEntity
import com.novelune.data.local.entity.DailySessionEntity
import com.novelune.data.prefs.DataStorePrefs
import com.novelune.domain.helpers.dateKey
import com.novelune.domain.helpers.parseMarkdownBook
import com.novelune.domain.model.decodeGenreKeys
import com.novelune.domain.model.encodeGenreKeys
import com.novelune.domain.model.genreDisplayName
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.BibleType
import com.novelune.domain.model.Book
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import com.novelune.domain.model.DailySession
import com.novelune.domain.model.Genre
import com.novelune.domain.model.ChapterWithBook
import com.novelune.domain.model.countWords
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.Date

/** Result of importing a Markdown document as a new book. */
data class ImportedBook(
    val bookId: Long,
    val title: String,
    val chapterCount: Int
)

/** Cover specification for a newly created book. */
data class CoverSpec(
    val kind: CoverKind = CoverKind.COLOR,
    val imagePath: String? = null,
    val color: String? = null,
    val effect: CoverEffect = CoverEffect.NONE,
    val text: String? = null,
    val textColor: String? = null
)

/**
 * Facade over the Room DAOs + DataStore. Converts entities -> domain models and
 * applies business rules (word-delta tracking, exports).
 */
class NoveluneRepository(
    private val bookDao: BookDao,
    private val chapterDao: ChapterDao,
    private val bibleDao: BibleDao,
    private val dailyDao: DailySessionDao,
    val prefs: DataStorePrefs
) {

    // ---------- mapping helpers ----------
    private fun BookEntity.toModel() = Book(
        id = id,
        title = title,
        penName = penName,
        genres = decodeGenreKeys(genre),
        coverKind = CoverKind.fromKey(coverKind),
        coverImagePath = coverImagePath,
        coverColor = coverColor,
        coverEffect = CoverEffect.fromKey(coverEffect),
        coverText = coverText,
        coverTextColor = coverTextColor,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ChapterEntity.toModel() = Chapter(
        id = id,
        bookId = bookId,
        title = title,
        content = content,
        sortOrder = sortOrder,
        status = ChapterStatus.fromKey(status),
        updatedAt = updatedAt
    )

    private fun BibleEntryEntity.toModel() = BibleEntry(
        id = id,
        bookId = bookId,
        type = BibleType.fromKey(type),
        title = title,
        summary = summary,
        notes = notes,
        sortOrder = sortOrder
    )

    private fun DailySessionEntity.toModel() = DailySession(date = date, wordsWritten = wordsWritten)

    // ---------- Books ----------
    fun books(): Flow<List<Book>> = bookDao.getAll().map { list -> list.map { it.toModel() } }

    fun book(id: Long): Flow<Book?> = bookDao.getById(id).map { it?.toModel() }

    suspend fun addBook(title: String, genres: List<String>, penName: String, cover: CoverSpec = CoverSpec()): Long {
        val now = System.currentTimeMillis()
        return bookDao.insert(
            BookEntity(
                title = title.ifBlank { "Untitled story" },
                penName = penName,
                genre = encodeGenreKeys(genres),
                coverKind = cover.kind.name,
                coverImagePath = cover.imagePath,
                coverColor = cover.color,
                coverEffect = cover.effect.name,
                coverText = cover.text,
                coverTextColor = cover.textColor,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    /**
     * Imports a Markdown document as a new book: the first `# ` heading (or the file
     * name) becomes the title and `## ` headings become chapters. Unlike writing,
     * an import does not credit today's word count. Returns null when the document
     * holds no importable text.
     */
    suspend fun importBookMarkdown(fileName: String, markdown: String): ImportedBook? {
        val fallback = fileName.substringBeforeLast('.').ifBlank { "Imported story" }
        val parsed = parseMarkdownBook(markdown, fallback)
        if (parsed.chapters.isEmpty()) return null

        val title = parsed.title.ifBlank { fallback }
        val now = System.currentTimeMillis()
        val bookId = addBook(
            title = title,
            genres = listOf(Genre.Fantasy.name),
            penName = prefs.getPenName().ifBlank { "Writer" }
        )
        parsed.chapters.forEachIndexed { index, chapter ->
            chapterDao.insert(
                ChapterEntity(
                    bookId = bookId,
                    title = chapter.title.ifBlank { "Untitled chapter" },
                    content = chapter.content,
                    sortOrder = index,
                    status = ChapterStatus.Draft.name,
                    updatedAt = now
                )
            )
        }
        return ImportedBook(bookId = bookId, title = title, chapterCount = parsed.chapters.size)
    }

    suspend fun updateBook(book: Book, genres: List<String>? = null, title: String? = null) {
        bookDao.update(
            id = book.id,
            title = title ?: book.title,
            penName = book.penName,
            genre = encodeGenreKeys(genres ?: book.genres),
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun updateBookCover(
        bookId: Long,
        kind: CoverKind,
        imagePath: String?,
        color: String?,
        effect: CoverEffect,
        text: String?,
        textColor: String?
    ) {
        bookDao.updateCover(
            id = bookId,
            coverKind = kind.name,
            coverImagePath = imagePath,
            coverColor = color,
            coverEffect = effect.name,
            coverText = text,
            coverTextColor = textColor,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteBook(id: Long) {
        chapterDao.deleteByBook(id)
        bibleDao.deleteByBook(id)
        bookDao.deleteById(id)
    }

    // ---------- Chapters ----------
    fun chapters(bookId: Long): Flow<List<Chapter>> =
        chapterDao.getByBook(bookId).map { list -> list.map { it.toModel() } }

    fun chapter(id: Long): Flow<Chapter?> = chapterDao.getById(id).map { it?.toModel() }

    fun recentChapters(limit: Int): Flow<List<ChapterWithBook>> =
        combine(
            chapterDao.getRecent(limit),
            bookDao.getAll()
        ) { chapters, books ->
            val booksById = books.associateBy { it.id }
            chapters.mapNotNull { ch ->
                val book = booksById[ch.bookId]
                if (book == null) null
                else ChapterWithBook(ch.toModel(), book.toModel())
            }.take(limit)
        }

    suspend fun addChapter(bookId: Long, title: String): Long {
        val existing = chapterDao.getByBookSuspend(bookId)
        val maxOrder = if (existing.isEmpty()) 0 else existing.maxOf { it.sortOrder } + 1
        return chapterDao.insert(
            ChapterEntity(
                bookId = bookId,
                title = title.ifBlank { "Untitled chapter" },
                content = "",
                sortOrder = maxOrder,
                status = ChapterStatus.Draft.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateChapterMeta(id: Long, title: String, status: ChapterStatus) {
        val ch = chapterDao.getByIdOnce(id) ?: return
        chapterDao.update(id, title, ch.content, ch.sortOrder, status.name, System.currentTimeMillis())
    }

    /**
     * Persist a chapter's content and credit the daily session with the delta of
     * words added today. Re-saves of the same content are no-ops.
     */
    suspend fun updateChapterContent(id: Long, content: String) {
        val prev = chapterDao.getByIdOnce(id) ?: return
        if (prev.content == content) return
        chapterDao.update(
            id = id,
            title = prev.title,
            content = content,
            sortOrder = prev.sortOrder,
            status = prev.status,
            updatedAt = System.currentTimeMillis()
        )
        val delta = countWords(content) - countWords(prev.content)
        if (delta != 0) addWordsToday(delta)
    }

    suspend fun setChapterStatus(id: Long, status: ChapterStatus) {
        val ch = chapterDao.getByIdOnce(id) ?: return
        chapterDao.update(id, ch.title, ch.content, ch.sortOrder, status.name, System.currentTimeMillis())
    }

    suspend fun deleteChapter(id: Long) {
        val ch = chapterDao.getByIdOnce(id) ?: return
        chapterDao.delete(ch)
    }

    /** Reorders chapters given an ordered list of chapter ids; persists new sortOrder values. */
    suspend fun reorderChapters(bookId: Long, orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> chapterDao.updateSortOrder(id, index) }
        val book = bookDao.getByIdOnce(bookId)
        if (book != null) {
            bookDao.update(book.id, book.title, book.penName, book.genre, System.currentTimeMillis())
        }
    }

    // ---------- Story Bible ----------
    fun allChapters(): Flow<List<Chapter>> = chapterDao.all().map { list -> list.map { it.toModel() } }

    fun bibleEntries(bookId: Long): Flow<List<BibleEntry>> =
        bibleDao.getByBook(bookId).map { list -> list.map { it.toModel() } }

    suspend fun upsertBibleEntry(
        id: Long = 0,
        bookId: Long,
        type: BibleType,
        title: String,
        summary: String,
        notes: String,
        sortOrder: Int = 0
    ): Long {
        return bibleDao.insert(
            BibleEntryEntity(
                id = id,
                bookId = bookId,
                type = type.name,
                title = title.ifBlank { "Untitled entry" },
                summary = summary,
                notes = notes,
                sortOrder = sortOrder
            )
        )
    }

    suspend fun deleteBibleEntry(id: Long) {
        val entry = bibleDao.getByIdOnce(id) ?: return
        bibleDao.delete(entry)
    }

    // ---------- Daily sessions ----------
    fun todayWords(): Flow<Int> =
        dailyDao.getByDate(dateKey(Date())).map { it?.wordsWritten ?: 0 }

    /** A flow for a date window, used by the stats screen. */
    fun sessionRange(start: String, end: String): Flow<List<DailySession>> =
        dailyDao.getRange(start, end).map { list -> list.map { it.toModel() } }

    suspend fun addWordsToday(delta: Int) {
        if (delta == 0) return
        val date = dateKey(Date())
        val current = dailyDao.wordsForDate(date) ?: 0
        val next = (current + delta).coerceAtLeast(0)
        if (next == current) return
        dailyDao.upsert(DailySessionEntity(date = date, wordsWritten = next))
    }

    /** Total words written within the last `days` days. */
    suspend fun totalWordsWritten(days: Int = 90): Int {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        val start = dateKey(cal.time)
        val end = dateKey(Date())
        val list = dailyDao.getRange(start, end).first()
        return list.sumOf { it.wordsWritten }
    }

    /** Dates with > 0 words within the last `days` days (for streak computation). */
    suspend fun activeDates(days: Int = 90): Set<String> {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        val start = dateKey(cal.time)
        val end = dateKey(Date())
        return dailyDao.getRange(start, end).first().filter { it.wordsWritten > 0 }.map { it.date }.toSet()
    }

    // ---------- Export ----------
    suspend fun exportBookMarkdown(bookId: Long): String {
        val book = bookDao.getByIdOnce(bookId) ?: return "# No book found\n"
        val chapters = chapterDao.getByBookSuspend(bookId)
        val sb = StringBuilder()
        sb.append("# ").append(book.title).append("\n\n")
        sb.append("*Pen name:* ").append(book.penName).append("  \n")
        sb.append("*Genre:* ")
            .append(decodeGenreKeys(book.genre).joinToString(" · ") { genreDisplayName(it) })
            .append("  \n")
        sb.append("*Cover:* ").append(CoverKind.fromKey(book.coverKind).displayName).append("\n\n")
        sb.append("---\n\n")
        chapters.sortedBy { it.sortOrder }.forEachIndexed { i, ch ->
            sb.append("## Chapter ").append(i + 1).append(" — ").append(ch.title).append("\n\n")
            sb.append(ch.content).append("\n\n---\n\n")
        }
        return sb.toString()
    }
}
