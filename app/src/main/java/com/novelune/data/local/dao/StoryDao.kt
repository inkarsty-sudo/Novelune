package com.novelune.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.novelune.data.local.entity.EntryChapterEntity
import com.novelune.data.local.entity.EntryRelationEntity
import com.novelune.data.local.entity.EventEntryEntity
import com.novelune.data.local.entity.TimelineEventEntity
import kotlinx.coroutines.flow.Flow

/** Everything that connects Story Bible entries: relations, chapter links and the timeline. */
@Dao
interface StoryDao {

    // ---------- relations ----------
    @Query("SELECT * FROM entry_relations WHERE bookId = :bookId ORDER BY id ASC")
    fun relations(bookId: Long): Flow<List<EntryRelationEntity>>

    @Query("SELECT * FROM entry_relations")
    suspend fun allRelations(): List<EntryRelationEntity>

    @Insert
    suspend fun insertRelation(relation: EntryRelationEntity): Long

    @Query("DELETE FROM entry_relations WHERE id = :id")
    suspend fun deleteRelation(id: Long)

    // ---------- chapter links ----------
    @Query(
        "SELECT ec.* FROM entry_chapters ec INNER JOIN bible_entries b ON b.id = ec.entryId " +
            "WHERE b.bookId = :bookId"
    )
    fun chapterLinks(bookId: Long): Flow<List<EntryChapterEntity>>

    @Query("SELECT * FROM entry_chapters")
    suspend fun allChapterLinks(): List<EntryChapterEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChapterLink(link: EntryChapterEntity)

    @Query("DELETE FROM entry_chapters WHERE entryId = :entryId AND chapterId = :chapterId")
    suspend fun deleteChapterLink(entryId: Long, chapterId: Long)

    // ---------- timeline ----------
    @Query("SELECT * FROM timeline_events WHERE bookId = :bookId ORDER BY sortOrder ASC, id ASC")
    fun events(bookId: Long): Flow<List<TimelineEventEntity>>

    @Query(
        "SELECT ee.* FROM event_entries ee INNER JOIN timeline_events t ON t.id = ee.eventId " +
            "WHERE t.bookId = :bookId"
    )
    fun eventEntries(bookId: Long): Flow<List<EventEntryEntity>>

    @Query("SELECT * FROM timeline_events")
    suspend fun allEvents(): List<TimelineEventEntity>

    @Query("SELECT * FROM event_entries")
    suspend fun allEventEntries(): List<EventEntryEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM timeline_events WHERE bookId = :bookId")
    suspend fun nextEventOrder(bookId: Long): Int

    @Insert
    suspend fun insertEvent(event: TimelineEventEntity): Long

    @Update
    suspend fun updateEvent(event: TimelineEventEntity)

    @Query("UPDATE timeline_events SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateEventOrder(id: Long, sortOrder: Int)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEventEntries(entries: List<EventEntryEntity>)

    @Query("DELETE FROM event_entries WHERE eventId = :eventId")
    suspend fun clearEventEntries(eventId: Long)

    @Query("DELETE FROM timeline_events WHERE id = :id")
    suspend fun deleteEventRow(id: Long)

    /** Inserts (id 0) or updates an event together with the entries taking part in it. */
    @Transaction
    suspend fun saveEvent(event: TimelineEventEntity, entryIds: List<Long>): Long {
        val id = if (event.id == 0L) insertEvent(event) else event.id.also { updateEvent(event) }
        clearEventEntries(id)
        insertEventEntries(entryIds.distinct().map { EventEntryEntity(eventId = id, entryId = it) })
        return id
    }

    @Transaction
    suspend fun reorderEvents(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> updateEventOrder(id, index) }
    }

    @Transaction
    suspend fun deleteEvent(id: Long) {
        clearEventEntries(id)
        deleteEventRow(id)
    }

    // ---------- clean-up (the schema has no foreign keys, so nothing cascades) ----------
    @Query("DELETE FROM entry_relations WHERE fromId = :entryId OR toId = :entryId")
    suspend fun deleteRelationsOfEntry(entryId: Long)

    @Query("DELETE FROM entry_chapters WHERE entryId = :entryId")
    suspend fun deleteChapterLinksOfEntry(entryId: Long)

    @Query("DELETE FROM event_entries WHERE entryId = :entryId")
    suspend fun deleteEventLinksOfEntry(entryId: Long)

    @Query("DELETE FROM bible_entries WHERE id = :entryId")
    suspend fun deleteEntryRow(entryId: Long)

    @Transaction
    suspend fun deleteEntry(entryId: Long) {
        deleteRelationsOfEntry(entryId)
        deleteChapterLinksOfEntry(entryId)
        deleteEventLinksOfEntry(entryId)
        deleteEntryRow(entryId)
    }

    @Query("DELETE FROM entry_chapters WHERE chapterId = :chapterId")
    suspend fun deleteEntryLinksOfChapter(chapterId: Long)

    @Query("UPDATE timeline_events SET chapterId = NULL WHERE chapterId = :chapterId")
    suspend fun detachEventsFromChapter(chapterId: Long)

    /** Call when a chapter is deleted: its events stay on the timeline, without a chapter. */
    @Transaction
    suspend fun detachChapter(chapterId: Long) {
        deleteEntryLinksOfChapter(chapterId)
        detachEventsFromChapter(chapterId)
    }

    @Query("DELETE FROM entry_relations WHERE bookId = :bookId")
    suspend fun deleteRelationsOfBook(bookId: Long)

    @Query("DELETE FROM entry_chapters WHERE entryId IN (SELECT id FROM bible_entries WHERE bookId = :bookId)")
    suspend fun deleteChapterLinksOfBook(bookId: Long)

    @Query("DELETE FROM event_entries WHERE eventId IN (SELECT id FROM timeline_events WHERE bookId = :bookId)")
    suspend fun deleteEventLinksOfBook(bookId: Long)

    @Query("DELETE FROM timeline_events WHERE bookId = :bookId")
    suspend fun deleteEventsOfBook(bookId: Long)

    /** Must run before the book's entries are deleted: the links are found through them. */
    @Transaction
    suspend fun deleteStoryLinksOfBook(bookId: Long) {
        deleteRelationsOfBook(bookId)
        deleteChapterLinksOfBook(bookId)
        deleteEventLinksOfBook(bookId)
        deleteEventsOfBook(bookId)
    }
}
