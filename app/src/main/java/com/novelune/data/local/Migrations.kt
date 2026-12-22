package com.novelune.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v3 adds the story database: profile columns on Story Bible entries, plus relations,
 * chapter links and the timeline. Purely additive — existing rows are untouched.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE bible_entries ADD COLUMN aliases TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE bible_entries ADD COLUMN status TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE bible_entries ADD COLUMN fields TEXT NOT NULL DEFAULT ''")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS entry_relations (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, bookId INTEGER NOT NULL, " +
                "fromId INTEGER NOT NULL, toId INTEGER NOT NULL, label TEXT NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_entry_relations_bookId ON entry_relations (bookId)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS entry_chapters (" +
                "entryId INTEGER NOT NULL, chapterId INTEGER NOT NULL, PRIMARY KEY(entryId, chapterId))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_entry_chapters_chapterId ON entry_chapters (chapterId)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS timeline_events (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, bookId INTEGER NOT NULL, " +
                "title TEXT NOT NULL, whenLabel TEXT NOT NULL, details TEXT NOT NULL, " +
                "chapterId INTEGER, sortOrder INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_timeline_events_bookId ON timeline_events (bookId)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS event_entries (" +
                "eventId INTEGER NOT NULL, entryId INTEGER NOT NULL, PRIMARY KEY(eventId, entryId))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_event_entries_entryId ON event_entries (entryId)")
    }
}
