package com.novelune.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
/** One finished focus sprint: when it ended and how long it ran (minutes). */
data class Sprint(val endedAt: Long, val minutes: Int)

class DataStorePrefs(private val context: Context) {

    companion object {
        private val PEN_NAME = stringPreferencesKey("pen_name")
        private val DAILY_GOAL = intPreferencesKey("daily_goal")
        private val LAST_OPENED_BOOK = longPreferencesKey("last_opened_book")
        private val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val CUSTOM_GENRES = stringPreferencesKey("custom_genres")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val AMOLED = booleanPreferencesKey("amoled_black")
        private val EDITOR_TEXT_SIZE = floatPreferencesKey("editor_text_size")
        private val EDITOR_LINE_SPACING = floatPreferencesKey("editor_line_spacing")
        private val EDITOR_MARGIN = floatPreferencesKey("editor_margin")
        private val CHAPTER_TAGS = stringPreferencesKey("chapter_tags")
        private val BOOK_TARGETS = stringPreferencesKey("book_targets")
        private val ACHIEVEMENTS = stringPreferencesKey("achievements")
        private val SPRINT_TOTAL = intPreferencesKey("sprint_total")
        private val SPRINT_HISTORY = stringPreferencesKey("sprint_history")
        private val HAS_BACKUP = booleanPreferencesKey("has_backup")
        private val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        private val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        private val POMODORO_DATE = stringPreferencesKey("pomodoro_date")
        private val POMODORO_COUNT = intPreferencesKey("pomodoro_count")
        const val DEFAULT_DAILY_GOAL = 500
        const val MAX_CUSTOM_GENRES = 40
        const val MAX_GENRE_NAME_LENGTH = 28
        const val MAX_TAGS_PER_CHAPTER = 8
        const val MAX_TAG_LENGTH = 24
        const val MAX_BACKLOG_ITEMS = 200
        const val MAX_SPRINT_HISTORY = 50
    }

    private val prefs = context.novelunePrefs

    val penName: Flow<String> = prefs.data.map { it[PEN_NAME] ?: "" }
    val dailyGoal: Flow<Int> = prefs.data.map { it[DAILY_GOAL] ?: DEFAULT_DAILY_GOAL }
    val lastOpenedBookId: Flow<Long?> = prefs.data.map { it[LAST_OPENED_BOOK] }
    val onboardingDone: Flow<Boolean> = prefs.data.map { it[ONBOARDING_DONE] ?: false }

    // ---------- appearance ----------
    /** "system", "dark" or "light". */
    val themeMode: Flow<String> = prefs.data.map { it[THEME_MODE] ?: "system" }

    suspend fun setThemeMode(mode: String) {
        prefs.edit { it[THEME_MODE] = if (mode in setOf("system", "dark", "light")) mode else "system" }
    }

    /** True-black background while dark mode is active. */
    val amoled: Flow<Boolean> = prefs.data.map { it[AMOLED] ?: false }

    suspend fun setAmoled(enabled: Boolean) {
        prefs.edit { it[AMOLED] = enabled }
    }

    // ---------- editor comfort (text size in sp, line-spacing multiplier, margin in dp) ----------
    val editorTextSize: Flow<Float> = prefs.data.map { it[EDITOR_TEXT_SIZE] ?: 17f }
    val editorLineSpacing: Flow<Float> = prefs.data.map { it[EDITOR_LINE_SPACING] ?: 1.85f }
    val editorMargin: Flow<Float> = prefs.data.map { it[EDITOR_MARGIN] ?: 22f }

    suspend fun setEditorTextSize(value: Float) {
        prefs.edit { it[EDITOR_TEXT_SIZE] = value.coerceIn(12f, 28f) }
    }

    suspend fun setEditorLineSpacing(value: Float) {
        prefs.edit { it[EDITOR_LINE_SPACING] = value.coerceIn(1.2f, 2.8f) }
    }

    suspend fun setEditorMargin(value: Float) {
        prefs.edit { it[EDITOR_MARGIN] = value.coerceIn(8f, 48f) }
    }

    // ---------- chapter tags (chapterId -> labels, encoded "id:tag|tag" per line) ----------
    val chapterTags: Flow<Map<Long, List<String>>> = prefs.data.map { raw ->
        raw[CHAPTER_TAGS]?.split('\n')?.mapNotNull { line ->
            val idx = line.indexOf(':')
            val id = line.substring(0, idx.coerceAtLeast(0)).toLongOrNull()
            if (idx <= 0 || id == null) null
            else id to line.substring(idx + 1).split('|').filter { it.isNotBlank() }
        }?.toMap() ?: emptyMap()
    }

    /** Replaces the tag list for one chapter (cleaned, deduped, max [MAX_TAGS_PER_CHAPTER]). */
    suspend fun setChapterTags(chapterId: Long, tags: List<String>) {
        val cleaned = tags
            .map { it.trim().replace(":", "").replace("|", "").replace("\n", "").take(MAX_TAG_LENGTH) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_TAGS_PER_CHAPTER)
        val current = chapterTags.first().toMutableMap()
        if (cleaned.isEmpty()) current.remove(chapterId) else current[chapterId] = cleaned
        prefs.edit {
            it[CHAPTER_TAGS] = current.entries.joinToString("\n") { e -> "${e.key}:${e.value.joinToString("|")}" }
        }
    }

    // ---------- pomodoro (completed focus sprints, keyed to today) ----------
    val pomodorosToday: Flow<Int> = prefs.data.map {
        if (it[POMODORO_DATE] == todayKey()) it[POMODORO_COUNT] ?: 0 else 0
    }

    suspend fun recordPomodoro(minutes: Int = 25) {
        prefs.edit {
            val today = todayKey()
            if (it[POMODORO_DATE] != today) {
                it[POMODORO_DATE] = today
                it[POMODORO_COUNT] = 1
            } else {
                it[POMODORO_COUNT] = (it[POMODORO_COUNT] ?: 0) + 1
            }
            it[SPRINT_TOTAL] = (it[SPRINT_TOTAL] ?: 0) + 1
            val entry = "${System.currentTimeMillis()},${minutes.coerceIn(1, 180)}"
            val history = it[SPRINT_HISTORY]?.split(';')?.filter { e -> e.isNotBlank() } ?: emptyList()
            it[SPRINT_HISTORY] = (listOf(entry) + history).take(MAX_SPRINT_HISTORY).joinToString(";")
        }
    }

    // ---------- per-book backlog (ideas for future scenes/chapters) ----------
    fun bookBacklog(bookId: Long): Flow<List<String>> =
        prefs.data.map { it[stringPreferencesKey("book_backlog_$bookId")]?.split('\n')?.filter { s -> s.isNotBlank() } ?: emptyList() }

    suspend fun setBookBacklog(bookId: Long, items: List<String>) {
        prefs.edit {
            it[stringPreferencesKey("book_backlog_$bookId")] = items.take(MAX_BACKLOG_ITEMS).joinToString("\n").take(20_000)
        }
    }
    // ---------- custom genres (user-defined display names, comma-separated) ----------
    val customGenres: Flow<List<String>> = prefs.data.map { raw ->
        raw[CUSTOM_GENRES]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    /**
     * Adds a custom genre (commas stripped, capped at [MAX_GENRE_NAME_LENGTH] chars).
     * Returns the cleaned name, or null when blank, too long, a duplicate, or the
     * list is full.
     */
    suspend fun addCustomGenre(name: String): String? {
        val clean = name.trim().replace(",", "").take(MAX_GENRE_NAME_LENGTH)
        if (clean.isEmpty()) return null
        val current = customGenres.first()
        if (current.size >= MAX_CUSTOM_GENRES) return null
        if (current.any { it.equals(clean, ignoreCase = true) }) return null
        prefs.edit { it[CUSTOM_GENRES] = (current + clean).joinToString(",") }
        return clean
    }

    /** Removes a custom genre by name. Books that already use it keep working. */
    suspend fun removeCustomGenre(name: String) {
        val current = customGenres.first()
        prefs.edit {
            it[CUSTOM_GENRES] = current.filterNot { it.equals(name, ignoreCase = true) }.joinToString(",")
        }
    }

    // ---------- per-book writing plan (plain-text, one key per book) ----------
    fun bookPlan(bookId: Long): Flow<String> =
        prefs.data.map { it[stringPreferencesKey("book_plan_$bookId")] ?: "" }

    suspend fun setBookPlan(bookId: Long, plan: String) {
        prefs.edit { it[stringPreferencesKey("book_plan_$bookId")] = plan.take(20_000) }
    }

    // ---------- per-book Bible notes (plain-text, one key per book) ----------
    private fun notesKey(bookId: Long) = stringPreferencesKey("bible_notes_$bookId")

    fun bibleNotes(bookId: Long): Flow<String> = prefs.data.map { it[notesKey(bookId)] ?: "" }

    suspend fun setBibleNotes(bookId: Long, notes: String) {
        prefs.edit { it[notesKey(bookId)] = notes }
    }

    suspend fun setPenName(name: String) {
        // Do not trim while typing — trailing spaces in "Mary Jane" must survive.
        prefs.edit { it[PEN_NAME] = name.take(60) }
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

    // ---------- book word targets (NaNoWriMo-style goals) ----------
    val bookTargets: Flow<Map<Long, Int>> = prefs.data.map { p ->
        p[BOOK_TARGETS]?.split('|')?.mapNotNull { pair ->
            val parts = pair.split(":")
            val id = parts.getOrNull(0)?.toLongOrNull()
            val words = parts.getOrNull(1)?.toIntOrNull()
            if (id != null && words != null && words > 0) id to words else null
        }?.toMap() ?: emptyMap()
    }

    suspend fun setBookTarget(bookId: Long, words: Int) {
        prefs.edit { p ->
            val current = p[BOOK_TARGETS]?.split('|')?.filter { it.isNotBlank() }?.toMutableList()
                ?: mutableListOf()
            current.removeAll { it.startsWith("$bookId:") }
            if (words > 0) current.add("$bookId:${words.coerceIn(1000, 1_000_000)}")
            if (current.isEmpty()) p.remove(BOOK_TARGETS) else p[BOOK_TARGETS] = current.joinToString("|")
        }
    }

    // ---------- achievements ----------
    val unlockedAchievements: Flow<Set<String>> = prefs.data.map { p ->
        p[ACHIEVEMENTS]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    suspend fun unlockAchievements(ids: Collection<String>) {
        if (ids.isEmpty()) return
        prefs.edit { p ->
            val cur = p[ACHIEVEMENTS]?.split(',')?.filter { it.isNotBlank() }?.toMutableSet()
                ?: mutableSetOf()
            cur.addAll(ids)
            p[ACHIEVEMENTS] = cur.joinToString(",")
        }
    }

    val hasBackup: Flow<Boolean> = prefs.data.map { it[HAS_BACKUP] ?: false }

    suspend fun markBackupExported() {
        prefs.edit { it[HAS_BACKUP] = true }
    }

    // ---------- focus sprints ----------
    val sprintsTotal: Flow<Int> = prefs.data.map { it[SPRINT_TOTAL] ?: 0 }

    val sprintHistory: Flow<List<Sprint>> = prefs.data.map { p ->
        p[SPRINT_HISTORY]?.split(';')?.mapNotNull { e ->
            val t = e.split(',').getOrNull(0)?.toLongOrNull()
            val m = e.split(',').getOrNull(1)?.toIntOrNull()
            if (t != null && m != null) Sprint(t, m) else null
        } ?: emptyList()
    }

    // ---------- display preferences ----------
    val keepScreenOn: Flow<Boolean> = prefs.data.map { it[KEEP_SCREEN_ON] ?: false }

    suspend fun setKeepScreenOn(on: Boolean) {
        prefs.edit { it[KEEP_SCREEN_ON] = on }
    }

    val privacyMode: Flow<Boolean> = prefs.data.map { it[PRIVACY_MODE] ?: false }

    suspend fun setPrivacyMode(on: Boolean) {
        prefs.edit { it[PRIVACY_MODE] = on }
    }

    fun today(): String = todayKey()
}
