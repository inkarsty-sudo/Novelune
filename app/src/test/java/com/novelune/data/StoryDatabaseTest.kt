package com.novelune.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.novelune.data.local.AppDatabase
import com.novelune.data.prefs.DataStorePrefs
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleType
import com.novelune.domain.model.EntryField
import com.novelune.domain.model.TimelineEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class StoryDatabaseTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val opened = mutableListOf<AppDatabase>()

    @After fun close() = opened.forEach { it.close() }

    private fun memoryDb() = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build().also { opened += it }

    private fun repository(db: AppDatabase) = NoveluneRepository(
        database = db,
        bookDao = db.bookDao(),
        chapterDao = db.chapterDao(),
        bibleDao = db.bibleDao(),
        dailyDao = db.dailySessionDao(),
        storyDao = db.storyDao(),
        prefs = DataStorePrefs(context)
    )

    /** The promise that matters most: updating the app keeps the writer's books. */
    @Test fun upgradingFromVersion2KeepsEverything() = runBlocking {
        val file = context.getDatabasePath(AppDatabase.NAME)
        file.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            // Exactly what Room 2.6 created for schema v2.
            old.execSQL("CREATE TABLE `books` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `penName` TEXT NOT NULL, `genre` TEXT NOT NULL, `coverKind` TEXT NOT NULL, `coverImagePath` TEXT, `coverColor` TEXT, `coverEffect` TEXT, `coverText` TEXT, `coverTextColor` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
            old.execSQL("CREATE TABLE `chapters` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `status` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)")
            old.execSQL("CREATE INDEX `index_chapters_bookId` ON `chapters` (`bookId`)")
            old.execSQL("CREATE TABLE `bible_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `summary` TEXT NOT NULL, `notes` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL)")
            old.execSQL("CREATE INDEX `index_bible_entries_bookId` ON `bible_entries` (`bookId`)")
            old.execSQL("CREATE TABLE `daily_sessions` (`date` TEXT NOT NULL, `wordsWritten` INTEGER NOT NULL, PRIMARY KEY(`date`))")
            old.execSQL("INSERT INTO books VALUES (7, 'Tides', 'Ana', 'Fantasy', 'COLOR', NULL, NULL, 'NONE', NULL, NULL, 1, 2)")
            old.execSQL("INSERT INTO chapters VALUES (70, 7, 'One', 'Mira ran.', 0, 'Draft', 2)")
            old.execSQL("INSERT INTO bible_entries VALUES (700, 7, 'Characters', 'Mira', 'A thief', 'Left-handed', 0)")
            old.execSQL("INSERT INTO daily_sessions VALUES ('2026-12-01', 420)")
            old.version = 2
        }

        val repo = repository(AppDatabase.get(context).also { opened += it })

        assertEquals("Tides", repo.books().first().single().title)
        assertEquals("Mira ran.", repo.chapters(7).first().single().content)
        val mira = repo.bibleEntries(7).first().single()
        assertEquals(listOf("Mira", "A thief", "Left-handed"), listOf(mira.title, mira.summary, mira.notes))
        assertEquals(420, repo.sessionRange("2026-12-01", "2026-12-01").first().single().wordsWritten)

        // and the new parts work on the upgraded file
        repo.updateBibleEntry(mira.copy(status = "Alive", fields = listOf(EntryField("Goal", "Escape"))))
        assertEquals("Escape", repo.bibleEntry(700).first()!!.fields.single().value)
    }

    private class Story(val book: Long, val chapter: Long, val mira: Long, val port: Long, val event: Long)

    private suspend fun NoveluneRepository.seed(): Story {
        val book = addBook("Tides", listOf("Fantasy"), "Ana")
        // ids of each kind start at different numbers, so mixed-up ids can't pass by luck
        addChapter(book, "Zero")
        val chapter = addChapter(book, "One")
        val mira = addBibleEntry(book, BibleType.Characters, "Mira", "", "")
        addBibleEntry(book, BibleType.Items, "Key", "", "")
        val port = addBibleEntry(book, BibleType.Locations, "Port Vale", "", "")
        updateBibleEntry(
            bibleEntry(mira).first()!!.copy(
                aliases = "the thief", status = "Missing",
                fields = listOf(EntryField("Goal", "Say \"no\"\n, twice"), EntryField("Star sign", ""))
            )
        )
        addEntryRelation(book, mira, port, "lives in")
        setEntryChapterLink(mira, chapter, true)
        setEntryChapterLink(mira, chapter, true) // linking twice is harmless
        val event = saveTimelineEvent(
            TimelineEvent(0, book, "Fire", "Year 1", "It burns", chapter, 0, listOf(mira, port))
        )
        saveTimelineEvent(TimelineEvent(0, book, "Flood", "", "", null, 0, emptyList()))
        return Story(book, chapter, mira, port, event)
    }

    @Test fun backupAndRestoreCarryTheWholeStoryDatabase() = runBlocking {
        val source = repository(memoryDb())
        source.seed()
        val json = source.exportBackup().json

        val target = repository(memoryDb())
        target.addBook("Already here", listOf("Drama"), "Ana").let { target.addChapter(it, "x") }
        target.restoreBackup(json)

        val book = target.books().first().single { it.title == "Tides" }.id
        val entries = target.bibleEntries(book).first().associateBy { it.title }
        val mira = entries.getValue("Mira")
        val port = entries.getValue("Port Vale")
        assertEquals("the thief", mira.aliases)
        assertEquals("Missing", mira.status)
        assertEquals(listOf(EntryField("Goal", "Say \"no\"\n, twice"), EntryField("Star sign", "")), mira.fields)

        val relation = target.entryRelations(book).first().single()
        assertEquals(listOf(mira.id, port.id), listOf(relation.fromId, relation.toId))
        val chapter = target.chapters(book).first().single { it.title == "One" }.id
        assertEquals(chapter, target.entryChapterLinks(book).first().single().chapterId)
        val events = target.timelineEvents(book).first()
        assertEquals(listOf("Fire", "Flood"), events.map { it.title })
        assertEquals(chapter, events[0].chapterId)
        assertEquals(setOf(mira.id, port.id), events[0].entryIds.toSet())
    }

    @Test fun backupsFromBeforeTheStoryDatabaseStillRestore() = runBlocking {
        val repo = repository(memoryDb())
        val result = repo.restoreBackup(
            """{"app":"novelune","version":1,"books":[{"id":3,"title":"Old"}],
               "chapters":[{"bookId":3,"title":"One","content":"Hi"}],
               "bible":[{"bookId":3,"type":"Characters","title":"Mira"}]}"""
        )
        assertEquals(listOf(1, 1, 1), listOf(result.books, result.chapters, result.bible))
        assertEquals("Mira", repo.bibleEntries(repo.books().first().single().id).first().single().title)
        assertEquals(1, JSONObject(repo.exportBackup().json).getInt("version"))
    }

    @Test fun deletingAnEntryRemovesItsLinksButKeepsEverythingElse() = runBlocking {
        val repo = repository(memoryDb())
        val s = repo.seed()
        val stale = repo.bibleEntry(s.mira).first()!!
        repo.deleteBibleEntry(s.mira)

        assertTrue(repo.entryRelations(s.book).first().isEmpty())
        assertTrue(repo.entryChapterLinks(s.book).first().isEmpty())
        assertEquals(listOf(s.port), repo.timelineEvents(s.book).first().first { it.id == s.event }.entryIds)
        assertEquals(2, repo.chapters(s.book).first().size)

        repo.updateBibleEntry(stale) // a late autosave must not bring it back
        assertNull(repo.bibleEntry(s.mira).first())
    }

    @Test fun deletingAChapterOrBookLeavesNoDanglingLinks() = runBlocking {
        val db = memoryDb()
        val repo = repository(db)
        val s = repo.seed()
        repo.deleteChapter(s.chapter)
        assertTrue(repo.entryChapterLinks(s.book).first().isEmpty())
        assertNull(repo.timelineEvents(s.book).first().first { it.id == s.event }.chapterId)

        repo.deleteBook(s.book)
        assertTrue(db.storyDao().allRelations().isEmpty())
        assertTrue(db.storyDao().allEvents().isEmpty())
        assertTrue(db.storyDao().allEventEntries().isEmpty())
    }

    @Test fun eventsCanBeEditedAndReordered() = runBlocking {
        val repo = repository(memoryDb())
        val s = repo.seed()
        val (fire, flood) = repo.timelineEvents(s.book).first()
        repo.reorderTimelineEvents(listOf(flood.id, fire.id))
        val moved = repo.timelineEvents(s.book).first()
        assertEquals(listOf("Flood", "Fire"), moved.map { it.title })

        repo.saveTimelineEvent(moved[1].copy(title = "Blaze", entryIds = listOf(s.port)))
        val edited = repo.timelineEvents(s.book).first()
        assertEquals(listOf("Flood", "Blaze"), edited.map { it.title })
        assertEquals(listOf(s.port), edited[1].entryIds)
    }
}
