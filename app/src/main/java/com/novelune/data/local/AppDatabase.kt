package com.novelune.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.novelune.data.local.dao.BibleDao
import com.novelune.data.local.dao.BookDao
import com.novelune.data.local.dao.ChapterDao
import com.novelune.data.local.dao.ChapterVersionDao
import com.novelune.data.local.dao.DailySessionDao
import com.novelune.data.local.entity.BibleEntryEntity
import com.novelune.data.local.entity.BookEntity
import com.novelune.data.local.entity.ChapterEntity
import com.novelune.data.local.entity.ChapterVersionEntity
import com.novelune.data.local.entity.DailySessionEntity

@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        BibleEntryEntity::class,
        DailySessionEntity::class,
        ChapterVersionEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun chapterDao(): ChapterDao
    abstract fun bibleDao(): BibleDao
    abstract fun dailySessionDao(): DailySessionDao
    abstract fun chapterVersionDao(): ChapterVersionDao

    companion object {
        const val NAME = "novelune.db"
        @Volatile private var INSTANCE: AppDatabase? = null

        /** Adds the chapter snapshot table used by the Versions panel. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `chapter_versions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `chapterId` INTEGER NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `words` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL
                    )"""
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chapter_versions_chapterId` " +
                        "ON `chapter_versions` (`chapterId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_chapter_versions_bookId` " +
                        "ON `chapter_versions` (`bookId`)"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NAME
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
    }
}
