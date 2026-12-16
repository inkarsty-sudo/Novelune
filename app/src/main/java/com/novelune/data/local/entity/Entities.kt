package com.novelune.data.local.entity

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
    val sortOrder: Int
)

@Entity(tableName = "daily_sessions")
data class DailySessionEntity(
    @PrimaryKey val date: String,
    val wordsWritten: Int
)
