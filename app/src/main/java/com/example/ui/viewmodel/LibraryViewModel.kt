package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NovelRepository
import com.example.data.local.MyNovelsDatabase
import com.example.data.local.NovelWithChapters
import com.example.data.local.ReaderPreferencesStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Ready(
        val allNovels: List<NovelWithChapters>,
        val filteredNovels: List<NovelWithChapters>,
        val genres: List<String>,
        val selectedGenre: String?,
        val searchQuery: String,
        val continueReading: NovelWithChapters?,
        val featuredRow: List<NovelWithChapters>,
        val lateNightAudioRow: List<NovelWithChapters>,
        val favoritesRow: List<NovelWithChapters>
    ) : LibraryUiState
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: NovelRepository
    private val searchQuery = MutableStateFlow("")
    private val selectedGenre = MutableStateFlow<String?>(null)
    private val skeletonReady = MutableStateFlow(false)

    init {
        val db = MyNovelsDatabase.getInstance(application)
        val prefs = ReaderPreferencesStore(application)
        repository = NovelRepository(db.novelDao(), prefs)

        viewModelScope.launch {
            repository.ensureSeeded()
            // Brief deliberate beat so the staggered shimmer skeleton reveals smoothly once
            delay(560L)
            skeletonReady.value = true
        }
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        skeletonReady,
        repository.novelsWithChapters,
        searchQuery,
        selectedGenre
    ) { ready, novels, query, genre ->
        if (!ready || novels.isEmpty()) {
            LibraryUiState.Loading
        } else {
            val trimmed = query.trim()
            val genres = novels.map { it.novel.genre }.distinct()
            val activeGenre = genre?.takeIf { it in genres }

            val filtered = novels.filter { item ->
                val matchesGenre = activeGenre == null || item.novel.genre == activeGenre
                val matchesQuery = trimmed.isEmpty() ||
                    item.novel.title.contains(trimmed, ignoreCase = true) ||
                    item.novel.author.contains(trimmed, ignoreCase = true) ||
                    item.novel.genre.contains(trimmed, ignoreCase = true)
                matchesGenre && matchesQuery
            }

            LibraryUiState.Ready(
                allNovels = novels,
                filteredNovels = filtered,
                genres = genres,
                selectedGenre = activeGenre,
                searchQuery = query,
                continueReading = novels.firstOrNull(),
                featuredRow = filtered.ifEmpty { novels },
                lateNightAudioRow = (filtered.reversed()).ifEmpty { novels.reversed() },
                favoritesRow = filtered.filter { it.novel.isFavorite }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState.Loading
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onGenreSelected(genre: String?) {
        selectedGenre.value = if (selectedGenre.value == genre) null else genre
    }

    fun addOfflineNovel(
        title: String,
        author: String,
        genre: String,
        synopsis: String,
        chapterTitle: String,
        content: String,
        coverKey: String,
        accentHex: Long,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val lang = Locale.getDefault().language
            val id = repository.addOfflineNovel(
                title = title,
                author = author,
                genre = genre,
                synopsis = synopsis,
                chapterTitle = chapterTitle,
                content = content,
                coverKey = coverKey,
                accentHex = accentHex,
                languageCode = lang
            )
            onCreated(id)
        }
    }
}
