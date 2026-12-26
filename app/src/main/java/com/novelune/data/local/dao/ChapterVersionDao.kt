package com.novelune.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.novelune.data.local.entity.ChapterVersionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChapterVersionDao {
    @Query("SELECT * FROM chapter_versions WHERE chapterId = :chapterId ORDER BY createdAt DESC LIMIT :limit")
    fun getByChapter(chapterId: Long, limit: Int): Flow<List<ChapterVersionEntity>>

    @Query("SELECT * FROM chapter_versions WHERE id = :id LIMIT 1")
    suspend fun getByIdOnce(id: Long): ChapterVersionEntity?

    @Query("SELECT COUNT(*) FROM chapter_versions WHERE chapterId = :chapterId")
    suspend fun countForChapter(chapterId: Long): Int

    @Query("SELECT content FROM chapter_versions WHERE chapterId = :chapterId ORDER BY createdAt DESC LIMIT 1")
    suspend fun latestContent(chapterId: Long): String?

    @Query("SELECT MAX(createdAt) FROM chapter_versions WHERE chapterId = :chapterId")
    suspend fun latestCreatedAt(chapterId: Long): Long?

    @Insert
    suspend fun insert(version: ChapterVersionEntity): Long

    @Query("DELETE FROM chapter_versions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM chapter_versions WHERE chapterId = :chapterId")
    suspend fun deleteForChapter(chapterId: Long)

    @Query("DELETE FROM chapter_versions WHERE bookId = :bookId")
    suspend fun deleteForBook(bookId: Long)

    /** Keeps only the newest [keep] snapshots for a chapter. */
    @Query(
        "DELETE FROM chapter_versions WHERE chapterId = :chapterId AND id NOT IN " +
            "(SELECT id FROM chapter_versions WHERE chapterId = :chapterId ORDER BY createdAt DESC LIMIT :keep)"
    )
    suspend fun trim(chapterId: Long, keep: Int)
}
