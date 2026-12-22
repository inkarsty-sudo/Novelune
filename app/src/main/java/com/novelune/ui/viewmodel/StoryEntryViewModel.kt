package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterAppearance
import com.novelune.domain.model.EntryRelation
import com.novelune.domain.model.TimelineEvent
import com.novelune.domain.model.chapterAppearances
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One Story Bible entry: its profile (autosaved), relations, chapters and events. */
class StoryEntryViewModel(
    private val repository: NoveluneRepository,
    val bookId: Long,
    private val entryId: Long
) : ViewModel() {

    private val draftState = MutableStateFlow<BibleEntry?>(null)

    /** The entry as shown on screen, including edits that are not saved yet. */
    val entry: StateFlow<BibleEntry?> = draftState

    private val goneState = MutableStateFlow(false)

    /** True once the entry turns out not to exist (deleted here or on another screen). */
    val gone: StateFlow<Boolean> = goneState

    /** True while the draft is ahead of the database; stored values are ignored meanwhile. */
    private var dirty = false
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            repository.bibleEntry(entryId).collect { stored ->
                if (stored == null) {
                    dirty = false
                    saveJob?.cancel()
                    goneState.value = true
                } else if (!dirty) {
                    draftState.value = stored
                }
            }
        }
    }

    /** All entries of the book, for resolving and picking related ones. */
    val entries: StateFlow<List<BibleEntry>> = repository.bibleEntries(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chapters: StateFlow<List<Chapter>> = repository.chapters(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val relations: StateFlow<List<EntryRelation>> = repository.entryRelations(bookId)
        .map { list -> list.filter { it.fromId == entryId || it.toId == entryId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val events: StateFlow<List<TimelineEvent>> = repository.timelineEvents(bookId)
        .map { list -> list.filter { entryId in it.entryIds } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Scans the whole manuscript, so it only reruns when the entry's names change. */
    val appearances: StateFlow<List<ChapterAppearance>> = combine(
        draftState.filterNotNull().distinctUntilChangedBy { it.title to it.aliases },
        repository.chapters(bookId),
        repository.entryChapterLinks(bookId)
    ) { entry, chapters, links -> chapterAppearances(entry, chapters, links) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---------- profile ----------
    fun edit(change: (BibleEntry) -> BibleEntry) {
        val current = draftState.value ?: return
        if (goneState.value) return
        draftState.value = change(current)
        dirty = true
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(500)
            val draft = draftState.value ?: return@launch
            repository.updateBibleEntry(draft)
            if (draftState.value === draft) dirty = false
        }
    }

    fun delete() {
        saveJob?.cancel()
        dirty = false
        viewModelScope.launch { repository.deleteBibleEntry(entryId) }
    }

    // ---------- links ----------
    fun addRelation(toId: Long, label: String) {
        val clean = label.trim().ifEmpty { "connected to" }
        val exists = relations.value.any {
            it.fromId == entryId && it.toId == toId && it.label.equals(clean, ignoreCase = true)
        }
        if (exists) return
        viewModelScope.launch { repository.addEntryRelation(bookId, entryId, toId, clean) }
    }

    fun deleteRelation(id: Long) {
        viewModelScope.launch { repository.deleteEntryRelation(id) }
    }

    fun setChapterLinked(chapterId: Long, linked: Boolean) {
        viewModelScope.launch { repository.setEntryChapterLink(entryId, chapterId, linked) }
    }

    /** Leaving inside the debounce window must not drop the last edit. */
    override fun onCleared() {
        val draft = draftState.value ?: return
        if (!dirty) return
        // viewModelScope is already cancelled here, so the save needs its own scope.
        CoroutineScope(Dispatchers.IO).launch { repository.updateBibleEntry(draft) }
    }
}
