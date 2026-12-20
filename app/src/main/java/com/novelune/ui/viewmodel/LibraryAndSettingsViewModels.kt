package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Book
import com.novelune.domain.model.genreDisplayName
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Library screen state: search, sort, multi-select, and real delete undo. */
class LibraryViewModel(private val repository: NoveluneRepository) : ViewModel() {

    enum class Sort(val displayName: String) {
        RecentlyEdited("Recently edited"),
        TitleAZ("Title (A–Z)"),
        Newest("Newest"),
        Oldest("Oldest")
    }

    val searchQuery = MutableStateFlow("")
    val sort = MutableStateFlow(Sort.RecentlyEdited)

    val books: StateFlow<List<Book>> = combine(repository.books(), searchQuery, sort) { books, query, sortValue ->
        val q = query.trim()
        val filtered = if (q.isEmpty()) books else books.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.penName.contains(q, ignoreCase = true) ||
                it.genreName.contains(q, ignoreCase = true) ||
                it.genres.any { k -> genreDisplayName(k).contains(q, ignoreCase = true) }
        }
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

    private val _hasUndo = MutableStateFlow(false)
    val hasUndo: StateFlow<Boolean> = _hasUndo
    val lastDeletedCount = MutableStateFlow(0)

    private var lastDeleted: List<com.novelune.data.repository.DeletedBookSnapshot> = emptyList()
    private var undoJob: kotlinx.coroutines.Job? = null

    fun toggleSelection(id: Long) {
        val current = selection.value.toMutableSet()
        if (current.contains(id)) current.remove(id) else current.add(id)
        selection.value = current
    }

    fun clearSelection() { selection.value = emptySet() }

    fun deleteSelected() {
        val ids = selection.value.toSet()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val snapshots = repository.snapshotBooks(ids)
            ids.forEach { repository.deleteBook(it) }
            clearSelection()
            lastDeleted = snapshots
            lastDeletedCount.value = ids.size
            _hasUndo.value = snapshots.isNotEmpty()
            undoJob?.cancel()
            undoJob = viewModelScope.launch {
                kotlinx.coroutines.delay(9_000)
                _hasUndo.value = false
                lastDeleted = emptyList()
            }
        }
    }

    fun undo() {
        val snapshots = lastDeleted
        if (snapshots.isEmpty()) {
            _hasUndo.value = false
            return
        }
        undoJob?.cancel()
        viewModelScope.launch {
            repository.restoreBooks(snapshots)
            lastDeleted = emptyList()
            _hasUndo.value = false
        }
    }

    fun dismissUndo() {
        undoJob?.cancel()
        _hasUndo.value = false
        lastDeleted = emptyList()
    }
}

/** Settings screen state: pen name, daily goal, export. */
class SettingsViewModel(private val repository: NoveluneRepository) : ViewModel() {

    val penName: StateFlow<String> = repository.prefs.penName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ""
    )

    val dailyGoal: StateFlow<Int> = repository.prefs.dailyGoal.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 500
    )

    fun setPenName(name: String) {
        viewModelScope.launch { repository.prefs.setPenName(name) }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch { repository.prefs.setDailyGoal(goal) }
    }

    suspend fun exportMarkdown(bookId: Long): String = repository.exportBookMarkdown(bookId)
}

/** Onboarding screen state: pen name. */
class OnboardingViewModel(private val repository: NoveluneRepository) : ViewModel() {

    val penName: StateFlow<String> = repository.prefs.penName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ""
    )

    val onboardingDone: StateFlow<Boolean> = repository.prefs.onboardingDone.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), false
    )

    fun savePenName(name: String) {
        viewModelScope.launch { repository.prefs.setPenName(name) }
    }

    fun finish(done: Boolean) {
        viewModelScope.launch { repository.prefs.setOnboardingDone(done) }
    }
}
