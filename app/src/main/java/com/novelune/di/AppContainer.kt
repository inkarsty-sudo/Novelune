package com.novelune.di

import android.content.Context
import com.novelune.data.local.AppDatabase
import com.novelune.data.local.dao.BibleDao
import com.novelune.data.local.dao.BookDao
import com.novelune.data.local.dao.ChapterDao
import com.novelune.data.local.dao.DailySessionDao
import com.novelune.data.prefs.DataStorePrefs
import com.novelune.data.repository.NoveluneRepository

/**
 * Manual dependency container. We avoid Hilt/Dagger to keep the build small
 * and dependency-free: everything is a singleton built once from the
 * Application singleton.
 */
class AppContainer(val context: Context) {

    private val database: AppDatabase = AppDatabase.get(context)

    val prefs: DataStorePrefs = DataStorePrefs(context)

    private val bookDao: BookDao = database.bookDao()
    private val chapterDao: ChapterDao = database.chapterDao()
    private val bibleDao: BibleDao = database.bibleDao()
    private val dailySessionDao: DailySessionDao = database.dailySessionDao()

    val repository: NoveluneRepository = NoveluneRepository(
        bookDao = bookDao,
        chapterDao = chapterDao,
        bibleDao = bibleDao,
        dailyDao = dailySessionDao,
        prefs = prefs
    )

    /** Test-friendly accessors (used by SeedData and background workers). */
    val bookDaoForSeed: BookDao = bookDao
    val chapterDaoForSeed: ChapterDao = chapterDao
    val bibleDaoForSeed: BibleDao = bibleDao
    val dailyDaoForSeed: DailySessionDao = dailySessionDao
}
