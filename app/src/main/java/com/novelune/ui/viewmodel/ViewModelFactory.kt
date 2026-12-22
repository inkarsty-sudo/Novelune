package com.novelune.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.novelune.data.repository.NoveluneRepository
import java.lang.IllegalArgumentException
import java.lang.IllegalStateException

/**
 * A tiny manual ViewModel factory. Given the app is small and offline we avoid
 * Hilt/Dagger: each screen asks for its own ViewModel via this helper.
 */
class AppViewModelFactory(
    private val repository: NoveluneRepository,
    private val bookId: Long? = null,
    private val entryId: Long? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            return HomeViewModel(repository) as T
        }
        if (modelClass.isAssignableFrom(EditorViewModel::class.java)) {
            val id = bookId ?: throw IllegalArgumentException("bookId required for EditorViewModel")
            return EditorViewModel(repository, id) as T
        }
        if (modelClass.isAssignableFrom(BibleViewModel::class.java)) {
            val id = bookId ?: throw IllegalArgumentException("bookId required for BibleViewModel")
            return BibleViewModel(repository, id) as T
        }
        if (modelClass.isAssignableFrom(StoryEntryViewModel::class.java)) {
            val book = bookId ?: throw IllegalArgumentException("bookId required for StoryEntryViewModel")
            val entry = entryId ?: throw IllegalArgumentException("entryId required for StoryEntryViewModel")
            return StoryEntryViewModel(repository, book, entry) as T
        }
        if (modelClass.isAssignableFrom(TimelineViewModel::class.java)) {
            val id = bookId ?: throw IllegalArgumentException("bookId required for TimelineViewModel")
            return TimelineViewModel(repository, id) as T
        }
        if (modelClass.isAssignableFrom(StatsViewModel::class.java)) {
            return StatsViewModel(repository) as T
        }
        if (modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
            return LibraryViewModel(repository) as T
        }
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(repository) as T
        }
        if (modelClass.isAssignableFrom(OnboardingViewModel::class.java)) {
            return OnboardingViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

