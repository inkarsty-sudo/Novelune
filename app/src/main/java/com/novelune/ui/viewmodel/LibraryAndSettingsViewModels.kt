package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Book
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Library screen state: search, sort, multi-select. */
class LibraryViewModel(private val repository: NoveluneRepository) : ViewModel() {

    enum class Sort(val displayName: String) {
        RecentlyEdited("Recently edited"),
        TitleAZ("Title (A-Z)"),
        Newest("Newest"),
        Oldest("Oldest")
    }

    val searchQuery = MutableStateFlow("")
    val sort = MutableStateFlow(Sort.RecentlyEdited)

    val books: StateFlow<List<Book>> = combine(repository.books(), searchQuery, sort) { books, query, sortValue ->
        val filtered = books.filter { it.title.contains(query.trim(), ignoreCase = true) }
        when (sortValue) {
            Sort.RecentlyEdited -> filtered.sortedByDescending { it.updatedAt }
            Sort.TitleAZ -> filtered.sortedBy { it.title.lowercase() }
            Sort.Newest -> filtered.sortedByDescending { it.createdAt }
            Sort.Oldest -> filtered.sortedBy { it.createdAt }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selection: MutableStateFlow<Set<Long>> = MutableStateFlow(emptySet())

    val allBooks: StateFlow<List<Book>> = repository.books().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    fun toggleSelection(id: Long) {
        val current = selection.value.toMutableSet()
        if (current.contains(id)) current.remove(id) else current.add(id)
        selection.value = current
    }

    fun clearSelection() { selection.value = emptySet() }

    fun deleteSelected() {
        val ids = selection.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { repository.deleteBook(it) }
            clearSelection()
        }
    }

    fun undo() { clearSelection() }
}

/** Settings screen state: pen name, daily goal, language, export. */
class SettingsViewModel(private val repository: NoveluneRepository) : ViewModel() {

    val penName: StateFlow<String> = repository.prefs.penName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ""
    )

    val dailyGoal: StateFlow<Int> = repository.prefs.dailyGoal.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 500
    )

    val language: StateFlow<String> = repository.prefs.language.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), "en"
    )

    fun setPenName(name: String) {
        viewModelScope.launch { repository.prefs.setPenName(name) }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch { repository.prefs.setDailyGoal(goal) }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch { repository.prefs.setLanguage(lang) }
    }

    suspend fun exportMarkdown(bookId: Long): String = repository.exportBookMarkdown(bookId)
}

/** Onboarding screen state: pen name + language chips. */
class OnboardingViewModel(private val repository: NoveluneRepository) : ViewModel() {

    val penName: StateFlow<String> = repository.prefs.penName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ""
    )

    val onboardingDone: StateFlow<Boolean> = repository.prefs.onboardingDone.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), false
    )

    val language: StateFlow<String> = repository.prefs.language.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), "en"
    )

    fun savePenName(name: String) {
        viewModelScope.launch { repository.prefs.setPenName(name) }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch { repository.prefs.setLanguage(language) }
    }

    fun finish(done: Boolean) {
        viewModelScope.launch { repository.prefs.setOnboardingDone(done) }
    }
}
