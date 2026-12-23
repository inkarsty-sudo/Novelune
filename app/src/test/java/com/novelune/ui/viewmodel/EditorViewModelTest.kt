package com.novelune.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.novelune.data.local.AppDatabase
import com.novelune.data.prefs.DataStorePrefs
import com.novelune.data.repository.NoveluneRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Switching chapters must never lose text or move it into another chapter. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class EditorViewModelTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val repo = NoveluneRepository(
        db, db.bookDao(), db.chapterDao(), db.bibleDao(), db.dailySessionDao(), db.storyDao(), DataStorePrefs(context)
    )
    private val screen = CoroutineScope(Dispatchers.Default)
    private val store = ViewModelStore()

    @Before fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After fun tearDown() {
        store.clear()
        screen.cancel()
        Dispatchers.resetMain()
        db.close()
    }

    private suspend fun open(): Pair<EditorViewModel, List<Long>> {
        val book = repo.addBook("Tides", listOf("Fantasy"), "Ana")
        val ids = listOf("a", "b", "c").map { name ->
            repo.addChapter(book, name).also { repo.updateChapterContent(it, "text $name") }
        }
        val viewModel = EditorViewModel(repo, book)
        store.put("editor", viewModel)
        screen.launch { viewModel.activeChapter.collect { } }
        viewModel.awaitActive(ids[0])
        return viewModel to ids
    }

    private suspend fun EditorViewModel.awaitActive(id: Long) =
        withTimeout(5_000) { activeChapter.first { it?.id == id } }

    private suspend fun contents(ids: List<Long>) = ids.map { repo.chapter(it).first()!!.content }

    private suspend fun awaitContents(ids: List<Long>, expected: List<String>) = withTimeout(5_000) {
        while (contents(ids) != expected) kotlinx.coroutines.delay(20)
    }

    @Test fun switchingWithoutTypingChangesNothing() = runBlocking {
        val (viewModel, ids) = open()
        viewModel.selectChapter(ids[1])
        viewModel.awaitActive(ids[1])
        viewModel.selectChapter(ids[2])
        viewModel.awaitActive(ids[2])
        assertEquals(listOf("text a", "text b", "text c"), contents(ids))
    }

    @Test fun typedTextStaysInItsOwnChapter() = runBlocking {
        val (viewModel, ids) = open()
        viewModel.onContentChanged("edited a")
        viewModel.selectChapter(ids[1])
        viewModel.awaitActive(ids[1])
        viewModel.selectChapter(ids[2])
        viewModel.awaitActive(ids[2])
        assertEquals(listOf("edited a", "text b", "text c"), contents(ids))
    }

    @Test fun deletingAChapterDropsItsUnsavedText() = runBlocking {
        val (viewModel, ids) = open()
        viewModel.onContentChanged("edited a")
        viewModel.deleteChapter(ids[0])
        viewModel.awaitActive(ids[1])
        kotlinx.coroutines.delay(1_100) // past the autosave debounce
        assertEquals(listOf("text b", "text c"), contents(ids.drop(1)))
    }

    @Test fun closingTheEditorSavesTheLastWords() = runBlocking {
        val (viewModel, ids) = open()
        viewModel.onContentChanged("edited a")
        store.clear()
        awaitContents(ids, listOf("edited a", "text b", "text c"))
    }
}
