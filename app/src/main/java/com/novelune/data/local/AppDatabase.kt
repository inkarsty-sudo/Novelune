package com.novelune.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.novelune.data.local.dao.BibleDao
import com.novelune.data.local.dao.BookDao
import com.novelune.data.local.dao.ChapterDao
import com.novelune.data.local.dao.DailySessionDao
import com.novelune.data.local.dao.StoryDao
import com.novelune.data.local.entity.BibleEntryEntity
import com.novelune.data.local.entity.BookEntity
import com.novelune.data.local.entity.ChapterEntity
import com.novelune.data.local.entity.DailySessionEntity
import com.novelune.data.local.entity.EntryChapterEntity
import com.novelune.data.local.entity.EntryRelationEntity
import com.novelune.data.local.entity.EventEntryEntity
import com.novelune.data.local.entity.TimelineEventEntity

@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        BibleEntryEntity::class,
        DailySessionEntity::class,
        EntryRelationEntity::class,
        EntryChapterEntity::class,
        TimelineEventEntity::class,
        EventEntryEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun chapterDao(): ChapterDao
    abstract fun bibleDao(): BibleDao
    abstract fun dailySessionDao(): DailySessionDao
    abstract fun storyDao(): StoryDao

    companion object {
        const val NAME = "novelune.db"
        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NAME
                )
                    .addMigrations(MIGRATION_2_3)
                    // Only the pre-release v1 schema may be wiped. Never widen this: the
                    // database holds the writer's books, so every bump needs a migration.
                    .fallbackToDestructiveMigrationFrom(1)
                    .build()
                INSTANCE = instance
                instance
            }
    }
}
