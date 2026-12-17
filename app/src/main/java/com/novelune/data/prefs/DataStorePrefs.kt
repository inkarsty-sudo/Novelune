package com.novelune.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.novelune.domain.helpers.todayKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.novelunePrefs by preferencesDataStore(name = "novelune_prefs")

/** Typed preference store backed by DataStore. */
class DataStorePrefs(private val context: Context) {

    companion object {
        private val PEN_NAME = stringPreferencesKey("pen_name")
        private val DAILY_GOAL = intPreferencesKey("daily_goal")
        private val LAST_OPENED_BOOK = longPreferencesKey("last_opened_book")
        private val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        const val DEFAULT_DAILY_GOAL = 500
    }

    private val prefs = context.novelunePrefs

    val penName: Flow<String> = prefs.data.map { it[PEN_NAME] ?: "" }
    val dailyGoal: Flow<Int> = prefs.data.map { it[DAILY_GOAL] ?: DEFAULT_DAILY_GOAL }
    val lastOpenedBookId: Flow<Long?> = prefs.data.map { it[LAST_OPENED_BOOK] }
    val onboardingDone: Flow<Boolean> = prefs.data.map { it[ONBOARDING_DONE] ?: false }
    // ---------- per-book Bible notes (plain-text, one key per book) ----------
    private fun notesKey(bookId: Long) = stringPreferencesKey("bible_notes_$bookId")

    fun bibleNotes(bookId: Long): Flow<String> = prefs.data.map { it[notesKey(bookId)] ?: "" }

    suspend fun setBibleNotes(bookId: Long, notes: String) {
        prefs.edit { it[notesKey(bookId)] = notes }
    }

    suspend fun setPenName(name: String) {
        prefs.edit { it[PEN_NAME] = name.trim() }
    }

    suspend fun setDailyGoal(goal: Int) {
        prefs.edit { it[DAILY_GOAL] = goal.coerceIn(100, 20000) }
    }

    suspend fun setLastOpenedBook(id: Long) {
        prefs.edit { it[LAST_OPENED_BOOK] = id }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        prefs.edit { it[ONBOARDING_DONE] = done }
    }

    suspend fun getPenName(): String = penName.first()
    suspend fun getDailyGoal(): Int = dailyGoal.first()
    suspend fun isOnboardingDone(): Boolean = onboardingDone.first()

    fun today(): String = todayKey()
}
