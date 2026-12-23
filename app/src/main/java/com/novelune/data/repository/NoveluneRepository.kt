package com.novelune.data.repository

import androidx.room.withTransaction
import com.novelune.data.local.AppDatabase
import com.novelune.data.local.dao.BibleDao
import com.novelune.data.local.dao.BookDao
import com.novelune.data.local.dao.ChapterDao
import com.novelune.data.local.dao.DailySessionDao
import com.novelune.data.local.dao.StoryDao
import com.novelune.data.local.entity.BibleEntryEntity
import com.novelune.data.local.entity.BookEntity
import com.novelune.data.local.entity.ChapterEntity
import com.novelune.data.local.entity.DailySessionEntity
import com.novelune.data.local.entity.EntryChapterEntity
import com.novelune.data.local.entity.EntryRelationEntity
import com.novelune.data.local.entity.TimelineEventEntity
import com.novelune.data.prefs.DataStorePrefs
import com.novelune.domain.helpers.HtmlChapter
import com.novelune.domain.helpers.exportBookHtml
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
import com.novelune.domain.model.EntryChapterLink
import com.novelune.domain.model.EntryField
import com.novelune.domain.model.EntryRelation
import com.novelune.domain.model.TimelineEvent
import com.novelune.domain.model.UNTITLED_ENTRY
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
    private val database: AppDatabase,
    private val bookDao: BookDao,
    private val chapterDao: ChapterDao,
    private val bibleDao: BibleDao,
    private val dailyDao: DailySessionDao,
    private val storyDao: StoryDao,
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
        sortOrder = sortOrder,
        aliases = aliases,
        status = status,
        fields = decodeFields(fields)
    )

    private fun encodeFields(fields: List<EntryField>): String =
        if (fields.isEmpty()) "" else JSONArray().also { arr ->
            fields.forEach { arr.put(JSONObject().put("label", it.label).put("value", it.value)) }
        }.toString()

    private fun decodeFields(raw: String): List<EntryField> {
        if (raw.isBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val label = o.optString("label", "")
            if (label.isBlank()) null else EntryField(label, o.optString("value", ""))
        }
    }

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
        storyDao.deleteStoryLinksOfBook(id)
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
        storyDao.detachChapter(id)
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

    suspend fun addBibleEntry(
        bookId: Long,
        type: BibleType,
        title: String,
        summary: String,
        notes: String,
        sortOrder: Int = 0
    ): Long {
        return bibleDao.insert(
            BibleEntryEntity(
                bookId = bookId,
                type = type.name,
                title = title.ifBlank { UNTITLED_ENTRY },
                summary = summary,
                notes = notes,
                sortOrder = sortOrder
            )
        )
    }

    fun bibleEntry(id: Long): Flow<BibleEntry?> = bibleDao.getById(id).map { it?.toModel() }

    /** Saves every part of an existing entry; a no-op if it was deleted meanwhile. */
    suspend fun updateBibleEntry(entry: BibleEntry) {
        bibleDao.update(
            BibleEntryEntity(
                id = entry.id,
                bookId = entry.bookId,
                type = entry.type.name,
                title = entry.title.ifBlank { UNTITLED_ENTRY },
                summary = entry.summary,
                notes = entry.notes,
                sortOrder = entry.sortOrder,
                aliases = entry.aliases,
                status = entry.status,
                fields = encodeFields(entry.fields)
            )
        )
    }

    /** Deletes an entry along with its relations, chapter links and timeline mentions. */
    suspend fun deleteBibleEntry(id: Long) = storyDao.deleteEntry(id)

    // ---------- Story database: relations, chapter links, timeline ----------
    fun entryRelations(bookId: Long): Flow<List<EntryRelation>> =
        storyDao.relations(bookId).map { list ->
            list.map { EntryRelation(it.id, it.bookId, it.fromId, it.toId, it.label) }
        }

    suspend fun addEntryRelation(bookId: Long, fromId: Long, toId: Long, label: String): Long =
        storyDao.insertRelation(EntryRelationEntity(bookId = bookId, fromId = fromId, toId = toId, label = label))

    suspend fun deleteEntryRelation(id: Long) = storyDao.deleteRelation(id)

    fun entryChapterLinks(bookId: Long): Flow<List<EntryChapterLink>> =
        storyDao.chapterLinks(bookId).map { list -> list.map { EntryChapterLink(it.entryId, it.chapterId) } }

    suspend fun setEntryChapterLink(entryId: Long, chapterId: Long, linked: Boolean) {
        if (linked) storyDao.insertChapterLink(EntryChapterEntity(entryId, chapterId))
        else storyDao.deleteChapterLink(entryId, chapterId)
    }

    fun timelineEvents(bookId: Long): Flow<List<TimelineEvent>> =
        combine(storyDao.events(bookId), storyDao.eventEntries(bookId)) { events, links ->
            val entryIds = links.groupBy({ it.eventId }, { it.entryId })
            events.map {
                TimelineEvent(
                    id = it.id,
                    bookId = it.bookId,
                    title = it.title,
                    whenLabel = it.whenLabel,
                    details = it.details,
                    chapterId = it.chapterId,
                    sortOrder = it.sortOrder,
                    entryIds = entryIds[it.id].orEmpty()
                )
            }
        }

    /** Creates the event at the end of the timeline when its id is 0, otherwise updates it. */
    suspend fun saveTimelineEvent(event: TimelineEvent): Long = storyDao.saveEvent(
        TimelineEventEntity(
            id = event.id,
            bookId = event.bookId,
            title = event.title.ifBlank { "Untitled event" },
            whenLabel = event.whenLabel,
            details = event.details,
            chapterId = event.chapterId,
            sortOrder = if (event.id == 0L) storyDao.nextEventOrder(event.bookId) else event.sortOrder
        ),
        event.entryIds
    )

    suspend fun reorderTimelineEvents(orderedIds: List<Long>) = storyDao.reorderEvents(orderedIds)

    suspend fun deleteTimelineEvent(id: Long) = storyDao.deleteEvent(id)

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
    suspend fun exportBookHtml(bookId: Long): String {
        val book = bookDao.getByIdOnce(bookId) ?: throw IllegalArgumentException("Book not found")
        val chapters = chapterDao.getByBookSuspend(bookId).sortedBy { it.sortOrder }
        return exportBookHtml(book.title, book.penName, chapters.map { HtmlChapter(it.title, it.content) })
    }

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

    suspend fun exportBackup(): BackupExport = database.withTransaction {
        val books = bookDao.getAll().first()
        val chapters = chapterDao.all().first()
        val bible = bibleDao.all().first()
        val daily = dailyDao.getRange("1970-01-01", dateKey(Date())).first()

        val root = JSONObject()
        root.put("app", "novelune")
        // Still 1: the story database only adds optional keys, which older builds ignore.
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
                    put("id", ch.id)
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
                    put("id", e.id)
                    put("bookId", e.bookId)
                    put("type", e.type)
                    put("title", e.title)
                    put("summary", e.summary)
                    put("notes", e.notes)
                    put("sortOrder", e.sortOrder)
                    put("aliases", e.aliases)
                    put("status", e.status)
                    put("fields", e.fields)
                })
            }
        })
        root.put("relations", JSONArray().also { arr ->
            storyDao.allRelations().forEach { r ->
                arr.put(JSONObject().apply {
                    put("bookId", r.bookId)
                    put("fromId", r.fromId)
                    put("toId", r.toId)
                    put("label", r.label)
                })
            }
        })
        root.put("entryChapters", JSONArray().also { arr ->
            storyDao.allChapterLinks().forEach { l ->
                arr.put(JSONObject().put("entryId", l.entryId).put("chapterId", l.chapterId))
            }
        })
        val eventEntryIds = storyDao.allEventEntries().groupBy({ it.eventId }, { it.entryId })
        root.put("events", JSONArray().also { arr ->
            storyDao.allEvents().forEach { ev ->
                arr.put(JSONObject().apply {
                    put("bookId", ev.bookId)
                    put("title", ev.title)
                    put("whenLabel", ev.whenLabel)
                    put("details", ev.details)
                    if (ev.chapterId != null) put("chapterId", ev.chapterId)
                    put("sortOrder", ev.sortOrder)
                    put("entryIds", JSONArray(eventEntryIds[ev.id].orEmpty()))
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
        BackupExport(root.toString(), books.size, chapters.size, bible.size)
    }

    /**
     * Adds everything in the backup as NEW rows (ids are remapped), so a restore
     * never collides with or overwrites existing data. Daily sessions merge by max.
     */
    suspend fun restoreBackup(json: String): RestoreResult = database.withTransaction {
        val root = JSONObject(json)
        require(root.optString("app") == "novelune" && root.optInt("version") == 1 && root.optJSONArray("books") != null && root.optJSONArray("chapters") != null && root.optJSONArray("bible") != null) { "Invalid backup" }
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

        val chapterIdMap = HashMap<Long, Long>()
        var chapterCount = 0
        root.optJSONArray("chapters")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val newBookId = idMap[o.optLong("bookId", -1L)] ?: continue
                val newChapterId = chapterDao.insert(
                    ChapterEntity(
                        bookId = newBookId,
                        title = o.optString("title", "Untitled chapter"),
                        content = o.optString("content", ""),
                        sortOrder = o.optInt("sortOrder", 0),
                        status = o.optString("status", ChapterStatus.Draft.name),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                if (o.has("id")) chapterIdMap[o.getLong("id")] = newChapterId
                chapterCount++
            }
        }

        val entryIdMap = HashMap<Long, Long>()
        var bibleCount = 0
        root.optJSONArray("bible")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val newBookId = idMap[o.optLong("bookId", -1L)] ?: continue
                val newEntryId = bibleDao.insert(
                    BibleEntryEntity(
                        bookId = newBookId,
                        type = o.optString("type", BibleType.Plot.name),
                        title = o.optString("title", "Untitled entry"),
                        summary = o.optString("summary", ""),
                        notes = o.optString("notes", ""),
                        sortOrder = o.optInt("sortOrder", 0),
                        aliases = o.optString("aliases", ""),
                        status = o.optString("status", ""),
                        fields = o.optString("fields", "")
                    )
                )
                if (o.has("id")) entryIdMap[o.getLong("id")] = newEntryId
                bibleCount++
            }
        }

        // Story database. Missing in older backups; a link whose ends are gone is skipped.
        root.optJSONArray("relations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                storyDao.insertRelation(
                    EntryRelationEntity(
                        bookId = idMap[o.optLong("bookId", -1L)] ?: continue,
                        fromId = entryIdMap[o.optLong("fromId", -1L)] ?: continue,
                        toId = entryIdMap[o.optLong("toId", -1L)] ?: continue,
                        label = o.optString("label", "")
                    )
                )
            }
        }
        root.optJSONArray("entryChapters")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                storyDao.insertChapterLink(
                    EntryChapterEntity(
                        entryId = entryIdMap[o.optLong("entryId", -1L)] ?: continue,
                        chapterId = chapterIdMap[o.optLong("chapterId", -1L)] ?: continue
                    )
                )
            }
        }
        root.optJSONArray("events")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ids = o.optJSONArray("entryIds") ?: JSONArray()
                storyDao.saveEvent(
                    TimelineEventEntity(
                        bookId = idMap[o.optLong("bookId", -1L)] ?: continue,
                        title = o.optString("title", ""),
                        whenLabel = o.optString("whenLabel", ""),
                        details = o.optString("details", ""),
                        chapterId = chapterIdMap[o.optLong("chapterId", -1L)],
                        sortOrder = o.optInt("sortOrder", 0)
                    ),
                    (0 until ids.length()).mapNotNull { entryIdMap[ids.getLong(it)] }
                )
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

        RestoreResult(bookCount, chapterCount, bibleCount)
    }
}
