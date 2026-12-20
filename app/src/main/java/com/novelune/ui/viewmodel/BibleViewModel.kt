package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.BibleType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Story Bible screen state. */
class BibleViewModel(
    private val repository: NoveluneRepository,
    val bookId: Long
) : ViewModel() {

    val entries: StateFlow<List<BibleEntry>> = repository.bibleEntries(bookId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    fun upsert(entry: BibleEntry) {
        viewModelScope.launch {
            repository.upsertBibleEntry(
                id = entry.id,
                bookId = entry.bookId,
                type = entry.type,
                title = entry.title,
                summary = entry.summary,
                notes = entry.notes,
                sortOrder = entry.sortOrder
            )
        }
    }

    fun addEntry(
        type: BibleType,
        title: String,
        summary: String = "",
        notes: String = ""
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val nextOrder = (entries.value.filter { it.type == type }.maxOfOrNull { it.sortOrder } ?: -1) + 1
        viewModelScope.launch {
            repository.upsertBibleEntry(
                bookId = bookId,
                type = type,
                title = cleanTitle,
                summary = summary.trim(),
                notes = notes.trim(),
                sortOrder = nextOrder
            )
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch { repository.deleteBibleEntry(id) }
    }
}
