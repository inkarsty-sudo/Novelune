package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Book
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    /** The user-selected chapter, persisted for the lifetime of this screen. */
    val activeChapterId: MutableStateFlow<Long?> = MutableStateFlow(lastChapterByBookFlow.value[bookId])

    /** Words written into a chapter before Room has emitted it yet (id -> text). */
    private val pendingByChapter = mutableMapOf<Long, String>()
    private var initialTextForNewChapter: String? = null
    private var creatingInitialChapter = false

    init {
        viewModelScope.launch {
            repository.prefs.setLastOpenedBook(bookId)
        }
    }

    /** Debounced autosave flag; true briefly after a successful save. */
    private val savedFlashState = MutableStateFlow(false)
    val savedFlash: StateFlow<Boolean> = savedFlashState

    private var saveJob: Job? = null
    private var flashJob: Job? = null

    // ---------- chapters ----------

    /** The chapter currently being edited (selected + bound to activeChapterId). */
    val activeChapter: StateFlow<Chapter?> = combine(chapters, activeChapterId, lastChapterByBookFlow) { list, id, shared ->
        val wanted = shared[bookId] ?: id
        if (wanted == null) list.firstOrNull() ?: return@combine null
        list.firstOrNull { it.id == wanted } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectChapter(id: Long) {
        lastChapterByBookFlow.value = lastChapterByBookFlow.value + (bookId to id)
        activeChapterId.value = id
        saveJob?.cancel()
        viewModelScope.launch {
            flushPendingLocked()
        }
    }

    fun addChapter(title: String? = null) {
        saveJob?.cancel()
        viewModelScope.launch {
            flushPendingLocked()
            val finalTitle = if (title.isNullOrBlank()) nextChapterTitle() else title.trim()
            val id = repository.addChapter(bookId, finalTitle)
            lastChapterByBookFlow.value = lastChapterByBookFlow.value + (bookId to id)
            activeChapterId.value = id
        }
    }

    /** Builds a non-duplicating chapter title like "Chapter 4". */
    private fun nextChapterTitle(): String {
        val existing = chapters.value
        val maxNum = existing.mapNotNull { ch ->
            ch.title.trim().removePrefix("Chapter").trim().toIntOrNull()
        }.maxOrNull() ?: existing.size
        var candidate = maxNum + 1
        val titles = existing.map { it.title.trim() }
        while ("Chapter $candidate" in titles) candidate++
        return "Chapter $candidate"
    }

    fun updateChapterMeta(id: Long, title: String, status: ChapterStatus) {
        viewModelScope.launch { repository.updateChapterMeta(id, title, status) }
    }

    fun setChapterStatus(id: Long, status: ChapterStatus) {
        viewModelScope.launch { repository.setChapterStatus(id, status) }
    }

    fun deleteChapter(id: Long) {
        viewModelScope.launch {
            pendingByChapter.remove(id)
            val wasActive = activeChapter.value?.id == id || activeChapterId.value == id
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

    /** Unflushed local edits for [chapterId] that should win over slightly-stale Room rows. */
    fun pendingTextFor(chapterId: Long): String? = pendingByChapter[chapterId]

    /** Called on every editor change; tracks text per chapter and debounces saving. */
    fun onContentChanged(text: String) {
        val targetId = activeChapter.value?.id
        if (targetId != null) {
            pendingByChapter[targetId] = text
            scheduleSave()
        } else {
            // Freshly created book with zero chapters: never drop what the writer types.
            initialTextForNewChapter = text
            if (!creatingInitialChapter) {
                creatingInitialChapter = true
                saveJob?.cancel()
                viewModelScope.launch {
                    try {
                        val content = initialTextForNewChapter ?: text
                        initialTextForNewChapter = null
                        val id = repository.addChapter(bookId, nextChapterTitle())
                        pendingByChapter[id] = content
                        activeChapterId.value = id
                        flushPendingLocked()
                    } finally {
                        creatingInitialChapter = false
                    }
                }
            }
        }
    }

    /** Immediately persists edits for a specific chapter (used before switching). */
    fun saveNow(chapterId: Long, text: String) {
        viewModelScope.launch(NonCancellable) {
            repository.updateChapterContent(chapterId, text)
            if (pendingByChapter[chapterId] == text) pendingByChapter.remove(chapterId)
        }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            kotlinx.coroutines.delay(900)
            flushPendingLocked()
        }
    }

    /** Immediately persist all pending content (chapter switch or exit). */
    suspend fun flush() {
        saveJob?.cancel()
        flushPendingLocked()
    }

    /** Fire-and-forget flush that completes even if the ViewModel is cleared. */
    fun flushOnExit() {
        viewModelScope.launch(NonCancellable) {
            saveJob?.cancel()
            flushPendingLocked()
        }
    }

    private suspend fun flushPendingLocked() = withContext(NonCancellable) {
        val snapshot = pendingByChapter.entries.map { it.key to it.value }
        var wroteAny = false
        for ((cid, txt) in snapshot) {
            repository.updateChapterContent(cid, txt)
            if (pendingByChapter[cid] == txt) {
                pendingByChapter.remove(cid)
                wroteAny = true
            }
        }
        if (wroteAny) flashSaved()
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
            // Promote the chosen genre to primary while preserving all other genres.
            repository.updateBook(b, genres = listOf(key) + b.genres.filter { it != key })
        }
    }

    /** Sets the full selected genre list (must be non-empty; first key is primary). */
    fun updateGenres(keys: List<String>) {
        val clean = keys.distinct().filter { it.isNotBlank() }
        if (clean.isEmpty()) return
        val b = book.value ?: return
        viewModelScope.launch {
            repository.updateBook(b, genres = clean)
        }
    }

    companion object {
        private val lastChapterByBookFlow = MutableStateFlow<Map<Long, Long>>(emptyMap())
    }
}
