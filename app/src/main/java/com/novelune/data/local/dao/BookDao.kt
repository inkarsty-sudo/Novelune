package com.novelune.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.novelune.data.local.entity.BookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY updatedAt DESC")
    fun getAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id")
    fun getById(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    suspend fun getByIdOnce(id: Long): BookEntity?

    @Query("SELECT COUNT(*) FROM books")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(book: BookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(books: List<BookEntity>): List<Long>

    @Query("UPDATE books SET title = :title, penName = :penName, genre = :genre, updatedAt = :updatedAt WHERE id = :id")
    suspend fun update(id: Long, title: String, penName: String, genre: String, updatedAt: Long)

    @Query("UPDATE books SET coverKind = :coverKind, coverImagePath = :coverImagePath, coverColor = :coverColor, coverEffect = :coverEffect, coverText = :coverText, coverTextColor = :coverTextColor, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCover(
        id: Long,
        coverKind: String,
        coverImagePath: String?,
        coverColor: String?,
        coverEffect: String?,
        coverText: String?,
        coverTextColor: String?,
        updatedAt: Long
    )

    @Delete
    suspend fun delete(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteById(id: Long)
}
