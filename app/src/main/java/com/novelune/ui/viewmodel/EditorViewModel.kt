package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Book
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.countWords
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Editor screen state. */
class EditorViewModel(
    private val repository: NoveluneRepository,
    val bookId: Long
) : ViewModel() {

    val book: StateFlow<Book?> = repository.book(bookId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), null
    )

    val chapters: StateFlow<List<Chapter>> = repository.chapters(bookId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    /** Story Bible entries for the sidebar panel (full editing lives in BibleScreen). */
    val bibleEntries: StateFlow<List<com.novelune.domain.model.BibleEntry>> =
        repository.bibleEntries(bookId).stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
        )

    /** The user-selected chapter, persisted across navigation. */
    val activeChapterId: MutableStateFlow<Long?> = MutableStateFlow(null)

    init {
        viewModelScope.launch {
            repository.prefs.setLastOpenedBook(bookId)
        }
    }

    /**
     * Text typed but not saved yet, together with the chapter it was typed in. The
     * chapter id is part of the edit so a save can never land in another chapter;
     * null means there is nothing to save.
     */
    private data class PendingEdit(val chapterId: Long, val text: String)
    private var pendingEdit: PendingEdit? = null

    /** Debounced autosave flag; true briefly after a successful save. */
    private val savedFlashState = MutableStateFlow(false)
    val savedFlash: StateFlow<Boolean> = savedFlashState

    private var saveJob: Job? = null
    private var flashJob: Job? = null

    // ---------- chapters ----------

    /** The chapter currently being edited (selected + bound to activeChapterId). */
    val activeChapter: StateFlow<Chapter?> = combine(chapters, activeChapterId) { list, id ->
        if (id == null) list.firstOrNull() ?: return@combine null
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectChapter(id: Long) {
        viewModelScope.launch {
            flush()
            activeChapterId.value = id
        }
    }

    private var initialChapterApplied = false

    /** Opens [id] the first time the editor is shown; later calls keep the user's place. */
    fun openInitialChapter(id: Long) {
        if (initialChapterApplied) return
        initialChapterApplied = true
        selectChapter(id)
    }

    fun addChapter(title: String = "Chapter") {
        viewModelScope.launch {
            flush()
            val id = repository.addChapter(bookId, title)
            activeChapterId.value = id
        }
    }

    fun updateChapterMeta(id: Long, title: String, status: ChapterStatus) {
        viewModelScope.launch { repository.updateChapterMeta(id, title, status) }
    }

    fun setChapterStatus(id: Long, status: ChapterStatus) {
        viewModelScope.launch { repository.setChapterStatus(id, status) }
    }

    fun deleteChapter(id: Long) {
        viewModelScope.launch {
            if (pendingEdit?.chapterId == id) {
                saveJob?.cancel()
                pendingEdit = null
            }
            val wasActive = activeChapterId.value == id
            repository.deleteChapter(id)
            if (wasActive) {
                activeChapterId.value = null
            }
        }
    }

    fun reorderChapters(orderedIds: List<Long>) {
        viewModelScope.launch { repository.reorderChapters(bookId, orderedIds) }
    }

    // ---------- content ----------

    /** Called on every editor change; debounces + saves. */
    fun onContentChanged(text: String) {
        val chapterId = activeChapter.value?.id ?: return
        pendingEdit = PendingEdit(chapterId, text)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            kotlinx.coroutines.delay(900)
            persist()
        }
    }

    /** Immediately persist pending content (used on chapter switch/exit). */
    suspend fun flush() {
        saveJob?.cancel()
        persist()
    }

    private suspend fun persist() {
        val edit = pendingEdit ?: return
        repository.updateChapterContent(edit.chapterId, edit.text)
        if (pendingEdit === edit) pendingEdit = null
        flashSaved()
    }

    /** Leaving the editor inside the debounce window must not drop the last words typed. */
    override fun onCleared() {
        val edit = pendingEdit ?: return
        // viewModelScope is already cancelled here, so the save needs its own scope.
        CoroutineScope(Dispatchers.IO).launch {
            repository.updateChapterContent(edit.chapterId, edit.text)
        }
    }

    private fun flashSaved() {
        flashJob?.cancel()
        savedFlashState.value = true
        flashJob = viewModelScope.launch {
            kotlinx.coroutines.delay(1300)
            savedFlashState.value = false
        }
    }

    // ---------- book ----------

    fun updateBookTitle(title: String) {
        val b = book.value ?: return
        viewModelScope.launch {
            repository.updateBook(b.copy(title = title))
        }
    }

    fun updateGenreKey(key: String) {
        val b = book.value ?: return
        viewModelScope.launch {
            // Move the picked genre to primary while keeping the rest of the selection.
            repository.updateBook(b, genres = listOf(key) + b.genres.filter { it != key })
        }
    }
}
