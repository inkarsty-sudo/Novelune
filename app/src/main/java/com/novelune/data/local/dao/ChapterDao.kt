package com.novelune.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.novelune.data.local.entity.ChapterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY sortOrder ASC")
    fun getByBook(bookId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY sortOrder ASC")
    suspend fun getByBookSuspend(bookId: Long): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE id = :id")
    fun getById(id: Long): Flow<ChapterEntity?>

    @Query("SELECT * FROM chapters WHERE id = :id LIMIT 1")
    suspend fun getByIdOnce(id: Long): ChapterEntity?

    @Query("SELECT * FROM chapters ORDER BY updatedAt DESC LIMIT :limit")
    fun getRecent(limit: Int): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters")
    fun all(): Flow<List<ChapterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(chapter: ChapterEntity): Long

    @Query("UPDATE chapters SET title = :title, content = :content, sortOrder = :sortOrder, status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun update(id: Long, title: String, content: String, sortOrder: Int, status: String, updatedAt: Long)

    @Query("UPDATE chapters SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)

    @Delete
    suspend fun delete(chapter: ChapterEntity)

    @Query("DELETE FROM chapters WHERE bookId = :bookId")
    suspend fun deleteByBook(bookId: Long)
}
