package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.BibleType
import kotlinx.coroutines.flow.SharingStarted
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

    /** Creates an unnamed entry at the end of its section and reports its id. */
    fun addEntry(type: BibleType, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.addBibleEntry(
                bookId = bookId,
                type = type,
                title = "",
                summary = "",
                notes = "",
                sortOrder = (entries.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
            )
            onCreated(id)
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch { repository.deleteBibleEntry(id) }
    }
}
