package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.dateKey
import com.novelune.domain.helpers.daysAgoKey
import com.novelune.domain.helpers.dayStreak
import com.novelune.domain.model.countWords
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import java.util.Date

/** Per-book totals, used by the stats screen. */
data class BookTotal(
    val id: Long,
    val title: String,
    val words: Int,
    val chapters: Int,
    val book: com.novelune.domain.model.Book? = null
)

/** Stats screen state. */
class StatsViewModel(private val repository: NoveluneRepository) : ViewModel() {

    val todayWords: StateFlow<Int> = repository.todayWords().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
    )

    /** Exactly 30 consecutive calendar days (oldest → today), padded with zeros. */
    val sessions30: StateFlow<List<Pair<String, Int>>> = combine(
        repository.sessionRange(daysAgoKey(29), dateKey(Date())),
        todayWords
    ) { rows, _ -> padDays(rows, 30) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), padDays(emptyList(), 30))

    /** Exactly 84 consecutive calendar days (oldest → today), padded with zeros. */
    val sessions84: StateFlow<List<Pair<String, Int>>> = combine(
        repository.sessionRange(daysAgoKey(83), dateKey(Date())),
        todayWords
    ) { rows, _ -> padDays(rows, 84) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), padDays(emptyList(), 84))

    /** All-time words credited to daily sessions (imports excluded). */
    val allTimeWords: StateFlow<Int> = combine(
        repository.sessionRange("1970-01-01", dateKey(Date())),
        todayWords
    ) { list, _ -> list.sumOf { it.wordsWritten } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val allChapters: StateFlow<List<com.novelune.domain.model.Chapter>> = repository.allChapters().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val perBook: StateFlow<List<BookTotal>> = combine(repository.books(), allChapters) { books, chapters ->
        books.map { book ->
            val count = chapters.filter { it.bookId == book.id }
            BookTotal(
                id = book.id,
                title = book.title,
                words = count.sumOf { countWords(it.content) },
                chapters = count.size,
                book = book
            )
        }.sortedByDescending { it.words }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Consecutive-day streak, recomputed reactively from session dates (grace for today). */
    val streak: StateFlow<Int> = combine(
        repository.sessionRange(daysAgoKey(399), dateKey(Date())),
        todayWords
    ) { rows, _ ->
        dayStreak(rows.filter { it.wordsWritten > 0 }.map { it.date }.toSet())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    suspend fun totalWords(): Int = repository.totalWordsWritten(90)

    private fun padDays(rows: List<com.novelune.domain.model.DailySession>, days: Int): List<Pair<String, Int>> {
        val byDate = rows.associate { it.date to it.wordsWritten }
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        val out = ArrayList<Pair<String, Int>>(days)
        repeat(days) {
            val key = dateKey(cal.time)
            out.add(key to (byDate[key] ?: 0))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return out
    }
}
