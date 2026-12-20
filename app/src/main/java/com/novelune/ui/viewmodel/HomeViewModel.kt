package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Book
import com.novelune.domain.model.ChapterWithBook
import com.novelune.domain.model.countWords
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Home screen state: books, greeting, daily goal, recent chapters. */
class HomeViewModel(private val repository: NoveluneRepository) : ViewModel() {

    val books: StateFlow<List<Book>> = repository.books().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val recentChapters: StateFlow<List<ChapterWithBook>> = repository.recentChapters(6).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    val penName: StateFlow<String> = repository.prefs.penName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ""
    )

    val todayWords: StateFlow<Int> = repository.todayWords().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
    )

    val dailyGoal: StateFlow<Int> = repository.prefs.dailyGoal.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 500
    )

    /** Words per book (all chapters), for target progress on the home cards. */
    val perBookWords: StateFlow<Map<Long, Int>> =
        combine(repository.books(), repository.allChapters()) { books, chapters ->
            val grouped = chapters.groupBy { it.bookId }
            books.associate { b ->
                b.id to (grouped[b.id]?.sumOf { ch -> countWords(ch.content) } ?: 0)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val lastOpenedBookId: StateFlow<Long?> = repository.prefs.lastOpenedBookId.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), null
    )

    val goalProgress: StateFlow<Float> = combine(todayWords, dailyGoal) { words, goal ->
        if (goal <= 0) 0f else (words.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0f)

    fun setLastOpenedBook(id: Long) {
        viewModelScope.launch { repository.prefs.setLastOpenedBook(id) }
    }

    fun addBook(title: String, genres: List<String>, penName: String) {
        viewModelScope.launch {
            repository.addBook(title, genres, penName)
        }
    }
}
