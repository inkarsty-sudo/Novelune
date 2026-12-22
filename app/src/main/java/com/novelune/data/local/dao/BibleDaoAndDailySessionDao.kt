package com.novelune.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BibleEntryEntity): Long

    /** Does nothing when the entry no longer exists, so a late save can't bring it back. */
    @Update
    suspend fun update(entry: BibleEntryEntity)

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
