package com.novelune.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.novelune.data.local.entity.BibleEntryEntity
import com.novelune.data.local.entity.DailySessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BibleDao {
    @Query("SELECT * FROM bible_entries WHERE bookId = :bookId ORDER BY type ASC, sortOrder ASC")
    fun getByBook(bookId: Long): Flow<List<BibleEntryEntity>>

    @Query("SELECT * FROM bible_entries")
    fun all(): Flow<List<BibleEntryEntity>>

    @Query("SELECT * FROM bible_entries WHERE id = :id")
    fun getById(id: Long): Flow<BibleEntryEntity?>

    @Query("SELECT * FROM bible_entries WHERE id = :id LIMIT 1")
    suspend fun getByIdOnce(id: Long): BibleEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BibleEntryEntity): Long

    @Query("UPDATE bible_entries SET type = :type, title = :title, summary = :summary, notes = :notes, sortOrder = :sortOrder WHERE id = :id")
    suspend fun update(id: Long, type: String, title: String, summary: String, notes: String, sortOrder: Int)

    @Delete
    suspend fun delete(entry: BibleEntryEntity)

    @Query("DELETE FROM bible_entries WHERE bookId = :bookId")
    suspend fun deleteByBook(bookId: Long)
}

@Dao
interface DailySessionDao {
    @Query("SELECT * FROM daily_sessions WHERE date = :date")
    fun getByDate(date: String): Flow<DailySessionEntity?>

    @Query("SELECT wordsWritten FROM daily_sessions WHERE date = :date LIMIT 1")
    suspend fun wordsForDate(date: String): Int?

    @Query("SELECT * FROM daily_sessions WHERE date BETWEEN :start AND :end ORDER BY date ASC")
    fun getRange(start: String, end: String): Flow<List<DailySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: DailySessionEntity)

    @Query("DELETE FROM daily_sessions WHERE date = :date")
    suspend fun deleteByDate(date: String)
}
