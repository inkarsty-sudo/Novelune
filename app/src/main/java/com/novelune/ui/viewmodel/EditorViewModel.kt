package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Book
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.countWords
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

    /** Current text being edited (screen mirrors this on change). */
    private val pendingContent = MutableStateFlow("")

    /**
     * True only after a real edit. Guards against persisting the empty initial
     * buffer over a chapter that already has text (e.g. when a chapter is picked
     * from the drawer before the writer types anything).
     */
    private val hasPendingEdits = MutableStateFlow(false)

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
        // flush any pending save before switching chapters
        saveJob?.cancel()
        viewModelScope.launch {
            if (hasPendingEdits.value) {
                val prev = pendingContent.value
                val prevChapter = activeChapter.value
                if (prevChapter != null && prevChapter.content != prev) {
                    repository.updateChapterContent(prevChapter.id, prev)
                }
                hasPendingEdits.value = false
            }
            activeChapterId.value = id
        }
    }

    fun addChapter(title: String = "Chapter") {
        viewModelScope.launch {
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
        pendingContent.value = text
        hasPendingEdits.value = true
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
        if (!hasPendingEdits.value) return
        val text = pendingContent.value
        val ch = activeChapter.value ?: return
        hasPendingEdits.value = false
        if (ch.content == text) return
        repository.updateChapterContent(ch.id, text)
        flashSaved()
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
