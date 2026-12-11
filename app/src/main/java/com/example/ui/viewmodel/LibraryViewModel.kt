package com.example.ui.viewmodel

import android.app.Application
import android.provider.Settings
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

internal const val INITIAL_SKELETON_HOLD_MS = 7_000L
internal const val SLOT_REVEAL_INTERVAL_MS = 3_000L
internal const val MAX_LIBRARY_SLOTS = 8

sealed interface LibraryUiState {
    val revealedSlotCount: Int
    val isInitialSkeletonHold: Boolean
        get() = revealedSlotCount == 0

    data object Loading : LibraryUiState {
        override val revealedSlotCount: Int = 0
    }

    data class Ready(
        val allNovels: List<NovelWithChapters>,
        val filteredNovels: List<NovelWithChapters>,
        val genres: List<String>,
        val selectedGenre: String?,
        val searchQuery: String,
        val continueReading: NovelWithChapters?,
        val featuredRow: List<NovelWithChapters>,
        val lateNightAudioRow: List<NovelWithChapters>,
        val favoritesRow: List<NovelWithChapters>,
        override val revealedSlotCount: Int
    ) : LibraryUiState
}

/**
 * Pure helper determining whether a sequential discovery slot has unlocked for reveal.
 */
internal fun isProgressiveSlotRevealed(isDataReady: Boolean, revealedSlotCount: Int, slotIndex: Int): Boolean =
    isDataReady && revealedSlotCount > slotIndex

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: NovelRepository
    private val searchQuery = MutableStateFlow("")
    private val selectedGenre = MutableStateFlow<String?>(null)
    private val revealedSlotCount = MutableStateFlow(0)

    init {
        val db = MyNovelsDatabase.getInstance(application)
        val prefs = ReaderPreferencesStore(application)
        repository = NovelRepository(db.novelDao(), prefs)

        // Survives tab switches & configuration changes so progressive reveal plays once per launch
        viewModelScope.launch {
            val seedJob = launch { repository.ensureSeeded() }
            if (isSystemReducedMotion(application)) {
                seedJob.join()
                delay(280L)
                revealedSlotCount.value = MAX_LIBRARY_SLOTS
                return@launch
            }

            delay(INITIAL_SKELETON_HOLD_MS)
            seedJob.join()
            for (slot in 1..MAX_LIBRARY_SLOTS) {
                revealedSlotCount.value = slot
                if (slot < MAX_LIBRARY_SLOTS) {
                    delay(SLOT_REVEAL_INTERVAL_MS)
                }
            }
        }
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        revealedSlotCount,
        repository.novelsWithChapters,
        searchQuery,
        selectedGenre
    ) { revealed, novels, query, genre ->
        if (novels.isEmpty()) {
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
                lateNightAudioRow = filtered.reversed().ifEmpty { novels.reversed() },
                favoritesRow = filtered.filter { it.novel.isFavorite },
                revealedSlotCount = revealed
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

private fun isSystemReducedMotion(application: Application): Boolean = runCatching {
    Settings.Global.getFloat(
        application.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) == 0f
}.getOrDefault(false)
