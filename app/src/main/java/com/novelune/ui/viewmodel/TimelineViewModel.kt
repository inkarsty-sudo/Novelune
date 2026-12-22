package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.TimelineEvent
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The book's story timeline. */
class TimelineViewModel(
    private val repository: NoveluneRepository,
    val bookId: Long
) : ViewModel() {

    /** Null until loaded, so the empty state doesn't flash. */
    val events: StateFlow<List<TimelineEvent>?> = repository.timelineEvents(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val entries: StateFlow<List<BibleEntry>> = repository.bibleEntries(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chapters: StateFlow<List<Chapter>> = repository.chapters(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(event: TimelineEvent) {
        viewModelScope.launch { repository.saveTimelineEvent(event) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteTimelineEvent(id) }
    }

    /** Moves an event one place earlier (-1) or later (+1). */
    fun move(id: Long, by: Int) {
        val ids = events.value.orEmpty().map { it.id }.toMutableList()
        val from = ids.indexOf(id)
        val to = from + by
        if (from < 0 || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        viewModelScope.launch { repository.reorderTimelineEvents(ids) }
    }
}
