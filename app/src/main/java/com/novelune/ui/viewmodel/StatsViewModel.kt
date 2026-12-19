package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.daysAgoKey
import com.novelune.domain.helpers.dateKey
import com.novelune.domain.model.ChapterWithBook
import com.novelune.domain.model.countWords
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date

/** Per-book totals, used by the stats screen. */
data class BookTotal(
    val id: Long,
    val title: String,
    val words: Int,
    val chapters: Int
)

/** Stats screen state. */
class StatsViewModel(private val repository: NoveluneRepository) : ViewModel() {

    val todayWords: StateFlow<Int> = repository.todayWords().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
    )

    /** 30-day window (oldest first), each day with its word count. */
    val sessions30: StateFlow<List<Pair<String, Int>>> = repository.sessionRange(daysAgoKey(29), dateKey(Date()))
        .map { list -> list.map { it.date to it.wordsWritten } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 12-week window (oldest first) for the activity heatmap. */
    val sessions84: StateFlow<List<Pair<String, Int>>> = repository.sessionRange(daysAgoKey(83), dateKey(Date()))
        .map { list -> list.map { it.date to it.wordsWritten } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** All-time words credited to daily sessions (imports excluded). */
    val allTimeWords: StateFlow<Int> = repository.sessionRange("1970-01-01", dateKey(Date()))
        .map { list -> list.sumOf { it.wordsWritten } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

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
                chapters = count.size
            )
        }.sortedByDescending { it.words }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Streak: consecutive days (including today) with words > 0. */
    val streak = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            streak.value = computeStreak()
        }
    }

    private suspend fun computeStreak(): Int {
        val active = repository.activeDates(90)
        var streak = 0
        val cal = java.util.Calendar.getInstance()
        while (true) {
            if (dateKey(cal.time) in active) {
                streak++
                cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    suspend fun totalWords(): Int = repository.totalWordsWritten(90)
}
