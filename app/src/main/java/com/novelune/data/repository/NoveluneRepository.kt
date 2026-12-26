package com.novelune.data.repository

import com.novelune.data.local.dao.BibleDao
import com.novelune.data.local.dao.BookDao
import com.novelune.data.local.dao.ChapterDao
import com.novelune.data.local.dao.ChapterVersionDao
import com.novelune.data.local.dao.DailySessionDao
import com.novelune.data.local.entity.BibleEntryEntity
import com.novelune.data.local.entity.BookEntity
import com.novelune.data.local.entity.ChapterEntity
import com.novelune.data.local.entity.ChapterVersionEntity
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
import com.novelune.domain.model.ChapterVersion
import com.novelune.domain.model.VersionLimits
import com.novelune.domain.model.VersionReason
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
import org.json.JSONArray
import org.json.JSONObject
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
    private val versionDao: ChapterVersionDao,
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

    private fun ChapterVersionEntity.toModel() = ChapterVersion(
        id = id,
        chapterId = chapterId,
        bookId = bookId,
        title = title,
        content = content,
        words = words,
        createdAt = createdAt,
        reason = reason
    )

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
        versionDao.deleteForBook(id)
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
        // keep a rolling safety copy of what the chapter looked like before this save
        snapshotIfDue(prev)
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
        versionDao.deleteForChapter(id)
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

    // ---------- Chapter versions (snapshots) ----------

    /** Newest snapshots for a chapter, latest first. */
    fun chapterVersions(chapterId: Long): Flow<List<ChapterVersion>> =
        versionDao.getByChapter(chapterId, VersionLimits.MAX_PER_CHAPTER)
            .map { list -> list.map { it.toModel() } }

    /**
     * Writes a snapshot of [content] (defaults to the chapter's stored text).
     * Returns false when there is nothing worth saving or the newest snapshot
     * already holds the same text.
     */
    suspend fun saveChapterVersion(
        chapterId: Long,
        reason: String = VersionReason.MANUAL,
        content: String? = null
    ): Boolean {
        val ch = chapterDao.getByIdOnce(chapterId) ?: return false
        val text = content ?: ch.content
        if (text.isBlank()) return false
        if (versionDao.latestContent(chapterId) == text) return false
        versionDao.insert(
            ChapterVersionEntity(
                chapterId = ch.id,
                bookId = ch.bookId,
                title = ch.title,
                content = text,
                words = countWords(text),
                createdAt = System.currentTimeMillis(),
                reason = reason
            )
        )
        versionDao.trim(ch.id, VersionLimits.MAX_PER_CHAPTER)
        return true
    }

    /** Auto-snapshot at most once per [VersionLimits.AUTO_INTERVAL_MS] per chapter. */
    private suspend fun snapshotIfDue(prev: ChapterEntity) {
        if (prev.content.isBlank()) return
        val now = System.currentTimeMillis()
        val latest = versionDao.latestCreatedAt(prev.id)
        if (latest != null && now - latest < VersionLimits.AUTO_INTERVAL_MS) return
        saveChapterVersion(prev.id, VersionReason.AUTO, prev.content)
    }

    /**
     * Restores a snapshot into its chapter. The text being replaced is snapshotted
     * first, so restoring is never destructive. Restored words are not credited to
     * today's writing goal.
     */
    suspend fun restoreChapterVersion(versionId: Long): Chapter? {
        val version = versionDao.getByIdOnce(versionId) ?: return null
        val ch = chapterDao.getByIdOnce(version.chapterId) ?: return null
        if (ch.content == version.content) return ch.toModel()
        if (ch.content.isNotBlank()) {
            saveChapterVersion(ch.id, VersionReason.RESTORE, ch.content)
        }
        chapterDao.update(
            id = ch.id,
            title = ch.title,
            content = version.content,
            sortOrder = ch.sortOrder,
            status = ch.status,
            updatedAt = System.currentTimeMillis()
        )
        versionDao.trim(ch.id, VersionLimits.MAX_PER_CHAPTER)
        return chapterDao.getByIdOnce(ch.id)?.toModel()
    }

    suspend fun deleteChapterVersion(versionId: Long) {
        versionDao.deleteById(versionId)
    }

    // ---------- Story Bible ----------
    fun allChapters(): Flow<List<Chapter>> = chapterDao.all().map { list -> list.map { it.toModel() } }

    fun allBibleEntries(): Flow<List<BibleEntry>> =
        bibleDao.all().map { list -> list.map { it.toModel() } }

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

    // ---------- Full backup / restore (JSON, one file for the whole library) ----------

    /** Everything needed to rebuild a library: serialized JSON plus item counts. */
    data class BackupExport(val json: String, val books: Int, val chapters: Int, val bible: Int)

    /** What a restore brought in. */
    data class RestoreResult(val books: Int, val chapters: Int, val bible: Int)

    suspend fun exportBackup(): BackupExport {
        val books = bookDao.getAll().first()
        val chapters = chapterDao.all().first()
        val bible = bibleDao.all().first()
        val daily = dailyDao.getRange("1970-01-01", dateKey(Date())).first()

        val root = JSONObject()
        root.put("app", "novelune")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("books", JSONArray().also { arr ->
            books.forEach { b ->
                arr.put(JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("penName", b.penName)
                    put("genre", b.genre)
                    put("coverKind", b.coverKind)
                    if (b.coverImagePath != null) put("coverImagePath", b.coverImagePath)
                    if (b.coverColor != null) put("coverColor", b.coverColor)
                    if (b.coverEffect != null) put("coverEffect", b.coverEffect)
                    if (b.coverText != null) put("coverText", b.coverText)
                    if (b.coverTextColor != null) put("coverTextColor", b.coverTextColor)
                    put("createdAt", b.createdAt)
                    put("updatedAt", b.updatedAt)
                })
            }
        })
        root.put("chapters", JSONArray().also { arr ->
            chapters.forEach { ch ->
                arr.put(JSONObject().apply {
                    put("bookId", ch.bookId)
                    put("title", ch.title)
                    put("content", ch.content)
                    put("sortOrder", ch.sortOrder)
                    put("status", ch.status)
                    put("updatedAt", ch.updatedAt)
                })
            }
        })
        root.put("bible", JSONArray().also { arr ->
            bible.forEach { e ->
                arr.put(JSONObject().apply {
                    put("bookId", e.bookId)
                    put("type", e.type)
                    put("title", e.title)
                    put("summary", e.summary)
                    put("notes", e.notes)
                    put("sortOrder", e.sortOrder)
                })
            }
        })
        root.put("daily", JSONArray().also { arr ->
            daily.forEach { s ->
                arr.put(JSONObject().apply {
                    put("date", s.date)
                    put("words", s.wordsWritten)
                })
            }
        })
        return BackupExport(root.toString(), books.size, chapters.size, bible.size)
    }

    /**
     * Adds everything in the backup as NEW rows (ids are remapped), so a restore
     * never collides with or overwrites existing data. Daily sessions merge by max.
     */
    suspend fun restoreBackup(json: String): RestoreResult {
        val root = JSONObject(json)
        val idMap = HashMap<Long, Long>()
        var bookCount = 0

        root.optJSONArray("books")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                fun str(k: String): String? = if (o.isNull(k)) null else o.optString(k, null)
                val newId = bookDao.insert(
                    BookEntity(
                        title = o.optString("title", "Untitled story"),
                        penName = o.optString("penName", "Writer"),
                        genre = o.optString("genre", ""),
                        coverKind = o.optString("coverKind", "COLOR"),
                        coverImagePath = str("coverImagePath"),
                        coverColor = str("coverColor"),
                        coverEffect = str("coverEffect"),
                        coverText = str("coverText"),
                        coverTextColor = str("coverTextColor"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                idMap[o.optLong("id", -1L)] = newId
                bookCount++
            }
        }

        var chapterCount = 0
        root.optJSONArray("chapters")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val newBookId = idMap[o.optLong("bookId", -1L)] ?: continue
                chapterDao.insert(
                    ChapterEntity(
                        bookId = newBookId,
                        title = o.optString("title", "Untitled chapter"),
                        content = o.optString("content", ""),
                        sortOrder = o.optInt("sortOrder", 0),
                        status = o.optString("status", ChapterStatus.Draft.name),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                chapterCount++
            }
        }

        var bibleCount = 0
        root.optJSONArray("bible")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val newBookId = idMap[o.optLong("bookId", -1L)] ?: continue
                bibleDao.insert(
                    BibleEntryEntity(
                        bookId = newBookId,
                        type = o.optString("type", BibleType.Plot.name),
                        title = o.optString("title", "Untitled entry"),
                        summary = o.optString("summary", ""),
                        notes = o.optString("notes", ""),
                        sortOrder = o.optInt("sortOrder", 0)
                    )
                )
                bibleCount++
            }
        }

        root.optJSONArray("daily")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val date = o.optString("date", "")
                if (date.isBlank()) continue
                val words = o.optInt("words", 0)
                val current = dailyDao.wordsForDate(date) ?: 0
                if (words > current) dailyDao.upsert(DailySessionEntity(date = date, wordsWritten = words))
            }
        }

        return RestoreResult(bookCount, chapterCount, bibleCount)
    }
}
