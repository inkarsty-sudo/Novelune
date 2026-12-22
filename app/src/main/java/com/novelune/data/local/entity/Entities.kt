package com.novelune.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val penName: String,
    val genre: String,
    val coverKind: String = "COLOR",
    val coverImagePath: String? = null,
    val coverColor: String? = null,
    val coverEffect: String? = null,
    val coverText: String? = null,
    val coverTextColor: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "chapters", indices = [Index("bookId")])
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val title: String,
    val content: String,
    val sortOrder: Int,
    val status: String,
    val updatedAt: Long
)

@Entity(tableName = "bible_entries", indices = [Index("bookId")])
data class BibleEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val type: String,
    val title: String,
    val summary: String,
    val notes: String,
    val sortOrder: Int,
    /** Other names used in the manuscript, comma-separated. */
    @ColumnInfo(defaultValue = "") val aliases: String = "",
    @ColumnInfo(defaultValue = "") val status: String = "",
    /** Profile lines as a JSON array of {label, value}; empty when there are none. */
    @ColumnInfo(defaultValue = "") val fields: String = ""
)

/** Directed relation between two Story Bible entries: "from · label · to". */
@Entity(tableName = "entry_relations", indices = [Index("bookId")])
data class EntryRelationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val fromId: Long,
    val toId: Long,
    val label: String
)

/** A Story Bible entry linked to a chapter by hand. */
@Entity(tableName = "entry_chapters", primaryKeys = ["entryId", "chapterId"], indices = [Index("chapterId")])
data class EntryChapterEntity(
    val entryId: Long,
    val chapterId: Long
)

@Entity(tableName = "timeline_events", indices = [Index("bookId")])
data class TimelineEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val title: String,
    val whenLabel: String,
    val details: String,
    val chapterId: Long?,
    val sortOrder: Int
)

/** A Story Bible entry taking part in a timeline event. */
@Entity(tableName = "event_entries", primaryKeys = ["eventId", "entryId"], indices = [Index("entryId")])
data class EventEntryEntity(
    val eventId: Long,
    val entryId: Long
)

@Entity(tableName = "daily_sessions")
data class DailySessionEntity(
    @PrimaryKey val date: String,
    val wordsWritten: Int
)
