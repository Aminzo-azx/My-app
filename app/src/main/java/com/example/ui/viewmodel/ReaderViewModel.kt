package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.NarratorState
import com.example.audio.OfflineNarratorEngine
import com.example.data.NovelRepository
import com.example.data.local.AmbientMode
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.HighlightTheme
import com.example.data.local.IndexedParagraph
import com.example.data.local.MyNovelsDatabase
import com.example.data.local.NovelEntity
import com.example.data.local.ReaderPreferences
import com.example.data.local.ReaderPreferencesStore
import com.example.data.local.buildWordExcerpt
import com.example.data.local.countTotalWords
import com.example.data.local.firstWordIndexForSentence
import com.example.data.local.parseChapterParagraphs
import com.example.data.local.sentenceIndexForWord
import com.example.data.local.splitSentences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Ready(
        val novel: NovelEntity,
        val chapters: List<ChapterEntity>,
        val currentChapterIndex: Int,
        val currentChapter: ChapterEntity,
        val sentences: List<String>,
        val paragraphs: List<IndexedParagraph>,
        val totalWords: Int,
        val activeSentenceIndex: Int,
        val savedWordIndex: Int,
        val savedAnchorWord: String,
        val bookmarks: List<BookmarkEntity>,
        val preferences: ReaderPreferences,
        val narrator: NarratorState
    ) : ReaderUiState {
        val progressFraction: Float
            get() = if (sentences.size <= 1) {
                1f
            } else {
                (activeSentenceIndex.toFloat() / (sentences.size - 1).toFloat()).coerceIn(0f, 1f)
            }

        val wordProgressFraction: Float
            get() = if (totalWords <= 1) {
                0f
            } else {
                (savedWordIndex.toFloat() / (totalWords - 1).toFloat()).coerceIn(0f, 1f)
            }

        val isCurrentSentenceBookmarked: Boolean
            get() = bookmarks.any {
                it.chapterIndex == currentChapterIndex && it.sentenceIndex == activeSentenceIndex
            }

        val chapterBookmarkedWordIndices: Set<Int>
            get() = bookmarks
                .asSequence()
                .filter { it.chapterIndex == currentChapterIndex && it.anchorWord.isNotBlank() }
                .map { it.wordIndex }
                .toSet()

        fun paragraphIndexForWord(wordIndex: Int): Int {
            if (paragraphs.isEmpty()) return 0
            val idx = paragraphs.indexOfFirst { wordIndex in it.firstWordIndex..it.lastWordIndex }
            return if (idx >= 0) idx else paragraphs.lastIndex.coerceAtLeast(0)
        }
    }
}

sealed interface ReaderEvent {
    data class WordBookmarkSaved(val word: String) : ReaderEvent
    data class BookmarkToggled(val added: Boolean) : ReaderEvent
    data class FavoriteToggled(val isFavorite: Boolean) : ReaderEvent
    data class JumpToParagraph(val paragraphIndex: Int, val wordIndex: Int) : ReaderEvent
    data object NovelDeleted : ReaderEvent
}

private data class ChapterLoadSignature(
    val novelId: Long,
    val chapterIndex: Int,
    val contentHash: Int
)

private data class ChapterLoadRequest(
    val signature: ChapterLoadSignature,
    val sentences: List<String>,
    val startSentence: Int,
    val languageCode: String
)

private val SPEED_STEPS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val TRIM_PUNCTUATION = charArrayOf(
    '"', '\'', '“', '”', '‘', '’', '«', '»', '.', ',', '،', '؛', ':', ';', '!', '?', '؟', '(', ')', '[', ']'
)

/**
 * Shared offline reading and audiobook controller persisting seamlessly across Library, Listen,
 * and Read tabs. Keeps Flow transformations pure (zero side effects inside combine) and delivers
 * one-shot UI notifications over a buffered Channel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: NovelRepository
    private val narrator: OfflineNarratorEngine

    private val activeNovelId = MutableStateFlow<Long?>(null)
    private var pendingAutoPlay = false
    private var lastLoadedSignature: ChapterLoadSignature? = null

    private val _events = Channel<ReaderEvent>(Channel.BUFFERED)
    val events: Flow<ReaderEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<ReaderUiState>

    init {
        val db = MyNovelsDatabase.getInstance(application)
        val prefs = ReaderPreferencesStore(application)
        repository = NovelRepository(db.novelDao(), prefs)

        narrator = OfflineNarratorEngine(
            context = application,
            parentScope = viewModelScope,
            onSentenceChanged = { sentenceIdx ->
                handleNarratorSentenceChanged(sentenceIdx)
            },
            onChapterFinished = {
                handleNarratorChapterFinished()
            }
        )

        uiState = activeNovelId.flatMapLatest { novelId ->
            if (novelId == null) {
                flowOf(ReaderUiState.Loading)
            } else {
                combine(
                    repository.observeNovel(novelId),
                    repository.observeChapters(novelId),
                    repository.observeBookmarks(novelId),
                    repository.readerPreferences,
                    narrator.state
                ) { novel, chapters, bookmarks, preferences, narratorState ->
                    if (novel == null || chapters.isEmpty()) {
                        ReaderUiState.Loading
                    } else {
                        val safeChapterIdx = novel.currentChapterIndex.coerceIn(0, chapters.lastIndex)
                        val chapter = chapters[safeChapterIdx]
                        val sentences = splitSentences(chapter.content)
                        val paragraphs = parseChapterParagraphs(chapter.content)
                        val totalWords = countTotalWords(paragraphs)
                        val maxSentence = (sentences.size - 1).coerceAtLeast(0)
                        val safeSentenceIdx = if (narratorState.isPlaying) {
                            narratorState.currentSentenceIndex.coerceIn(0, maxSentence)
                        } else {
                            novel.currentSentenceIndex.coerceIn(0, maxSentence)
                        }
                        val safeWordIdx = novel.currentWordIndex.coerceIn(0, (totalWords - 1).coerceAtLeast(0))

                        ReaderUiState.Ready(
                            novel = novel,
                            chapters = chapters,
                            currentChapterIndex = safeChapterIdx,
                            currentChapter = chapter,
                            sentences = sentences,
                            paragraphs = paragraphs,
                            totalWords = totalWords,
                            activeSentenceIndex = safeSentenceIdx,
                            savedWordIndex = safeWordIdx,
                            savedAnchorWord = novel.anchorWordText,
                            bookmarks = bookmarks,
                            preferences = preferences,
                            narrator = narratorState
                        )
                    }
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReaderUiState.Loading
        )

        // Purely reactive side-effect collectors separated from combine
        viewModelScope.launch {
            repository.readerPreferences
                .map { it.playbackSpeed }
                .distinctUntilChanged()
                .collect { speed ->
                    narrator.setSpeed(speed)
                }
        }

        viewModelScope.launch {
            activeNovelId
                .filterNotNull()
                .flatMapLatest { novelId ->
                    combine(
                        repository.observeNovel(novelId),
                        repository.observeChapters(novelId)
                    ) { novel, chapters ->
                        if (novel == null || chapters.isEmpty()) {
                            null
                        } else {
                            val idx = novel.currentChapterIndex.coerceIn(0, chapters.lastIndex)
                            val chapter = chapters[idx]
                            ChapterLoadRequest(
                                signature = ChapterLoadSignature(
                                    novelId = novel.id,
                                    chapterIndex = idx,
                                    contentHash = chapter.content.hashCode()
                                ),
                                sentences = splitSentences(chapter.content),
                                startSentence = novel.currentSentenceIndex,
                                languageCode = novel.languageCode
                            )
                        }
                    }
                }
                .filterNotNull()
                .distinctUntilChangedBySignature()
                .collect { request ->
                    if (lastLoadedSignature != request.signature) {
                        lastLoadedSignature = request.signature
                        val autoPlay = pendingAutoPlay
                        pendingAutoPlay = false
                        narrator.loadChapter(
                            newSentences = request.sentences,
                            startIndex = request.startSentence,
                            languageCode = request.languageCode,
                            autoPlay = autoPlay
                        )
                    }
                }
        }
    }

    private fun Flow<ChapterLoadRequest>.distinctUntilChangedBySignature(): Flow<ChapterLoadRequest> =
        distinctUntilChanged { old, new -> old.signature == new.signature }

    fun ensureDefaultNovel(novelId: Long) {
        if (activeNovelId.value == null) {
            setActiveNovel(novelId = novelId, markOpened = false, autoPlay = false)
        }
    }

    fun setActiveNovel(novelId: Long, markOpened: Boolean = true, autoPlay: Boolean = false) {
        val switching = activeNovelId.value != novelId
        if (switching) {
            if (!autoPlay) narrator.pause()
            pendingAutoPlay = autoPlay
            lastLoadedSignature = null
            activeNovelId.value = novelId
        } else if (autoPlay && !narrator.state.value.isPlaying) {
            narrator.togglePlayPause()
        }
        if (markOpened) {
            viewModelScope.launch { repository.markOpened(novelId) }
        }
    }

    fun selectChapter(chapterIndex: Int, autoPlay: Boolean = narrator.state.value.isPlaying) {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        val safeIdx = chapterIndex.coerceIn(0, current.chapters.lastIndex)
        if (safeIdx == current.currentChapterIndex) return
        pendingAutoPlay = autoPlay
        viewModelScope.launch {
            repository.updateProgress(
                novelId = current.novel.id,
                chapterIndex = safeIdx,
                sentenceIndex = 0,
                wordIndex = 0,
                anchorWordText = ""
            )
            _events.send(ReaderEvent.JumpToParagraph(paragraphIndex = 0, wordIndex = 0))
        }
    }

    fun saveWordBookmark(wordIndex: Int, rawWordText: String) {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        val maxWord = (current.totalWords - 1).coerceAtLeast(0)
        val safeWordIdx = wordIndex.coerceIn(0, maxWord)
        val cleanedWord = rawWordText.trim().trim(*TRIM_PUNCTUATION).ifBlank { rawWordText.trim() }
        val sentenceIdx = sentenceIndexForWord(current.currentChapter.content, safeWordIdx)
        val excerpt = buildWordExcerpt(current.paragraphs, safeWordIdx)

        viewModelScope.launch {
            repository.saveWordAnchoredBookmark(
                novelId = current.novel.id,
                chapterIndex = current.currentChapterIndex,
                sentenceIndex = sentenceIdx,
                wordIndex = safeWordIdx,
                anchorWord = cleanedWord,
                excerpt = excerpt
            )
            _events.send(ReaderEvent.WordBookmarkSaved(cleanedWord))
        }
    }

    fun requestResumeAnchor() {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        if (current.savedAnchorWord.isBlank()) return
        val paragraphIndex = current.paragraphIndexForWord(current.savedWordIndex)
        viewModelScope.launch {
            _events.send(ReaderEvent.JumpToParagraph(paragraphIndex, current.savedWordIndex))
        }
    }

    fun jumpToBookmark(bookmark: BookmarkEntity) {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        val safeChapter = bookmark.chapterIndex.coerceIn(0, current.chapters.lastIndex)
        val chapterContent = current.chapters[safeChapter].content
        val paragraphs = parseChapterParagraphs(chapterContent)
        val targetSentence = bookmark.sentenceIndex.coerceIn(
            0,
            (splitSentences(chapterContent).size - 1).coerceAtLeast(0)
        )
        val totalWords = countTotalWords(paragraphs)
        val targetWord = if (bookmark.anchorWord.isNotBlank()) {
            bookmark.wordIndex.coerceIn(0, (totalWords - 1).coerceAtLeast(0))
        } else {
            firstWordIndexForSentence(chapterContent, targetSentence)
        }
        val targetParagraph = paragraphs.indexOfFirst { targetWord in it.firstWordIndex..it.lastWordIndex }
            .coerceAtLeast(0)

        viewModelScope.launch {
            repository.updateProgress(
                novelId = current.novel.id,
                chapterIndex = safeChapter,
                sentenceIndex = targetSentence,
                wordIndex = targetWord,
                anchorWordText = bookmark.anchorWord
            )
            if (safeChapter == current.currentChapterIndex) {
                if (current.narrator.isPlaying) {
                    narrator.playFrom(targetSentence)
                } else {
                    narrator.loadChapter(
                        newSentences = current.sentences,
                        startIndex = targetSentence,
                        languageCode = current.novel.languageCode,
                        autoPlay = false
                    )
                }
            }
            _events.send(ReaderEvent.JumpToParagraph(targetParagraph, targetWord))
        }
    }

    fun toggleCurrentBookmark() {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        val sentenceText = current.sentences.getOrNull(current.activeSentenceIndex).orEmpty()
        val currentlyBookmarked = current.isCurrentSentenceBookmarked
        val fallbackWordIdx = firstWordIndexForSentence(
            current.currentChapter.content,
            current.activeSentenceIndex
        )
        val useSavedWord = current.savedAnchorWord.isNotBlank() &&
            sentenceIndexForWord(current.currentChapter.content, current.savedWordIndex) == current.activeSentenceIndex
        val wordIdx = if (useSavedWord) current.savedWordIndex else fallbackWordIdx
        val anchorWord = if (useSavedWord) current.savedAnchorWord else ""

        viewModelScope.launch {
            repository.toggleBookmark(
                novelId = current.novel.id,
                chapterIndex = current.currentChapterIndex,
                sentenceIndex = current.activeSentenceIndex,
                wordIndex = wordIdx,
                anchorWord = anchorWord,
                excerpt = sentenceText.take(110),
                currentlyBookmarked = currentlyBookmarked
            )
            _events.send(ReaderEvent.BookmarkToggled(added = !currentlyBookmarked))
        }
    }

    fun removeBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            repository.deleteBookmarkById(bookmarkId)
            _events.send(ReaderEvent.BookmarkToggled(added = false))
        }
    }

    fun toggleFavorite() {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        val next = !current.novel.isFavorite
        viewModelScope.launch {
            repository.toggleFavorite(current.novel.id, next)
            _events.send(ReaderEvent.FavoriteToggled(isFavorite = next))
        }
    }

    fun seekToFraction(fraction: Float) {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        if (current.sentences.isEmpty()) return
        val target = (fraction.coerceIn(0f, 1f) * (current.sentences.size - 1)).roundToInt()
        if (current.narrator.isPlaying) {
            narrator.playFrom(target)
        } else {
            narrator.loadChapter(
                newSentences = current.sentences,
                startIndex = target,
                languageCode = current.novel.languageCode,
                autoPlay = false
            )
            persistSentenceProgress(current, target)
        }
    }

    fun togglePlayPause() {
        narrator.togglePlayPause()
    }

    fun skipBackward15() {
        narrator.skipSentences(-2)
    }

    fun skipForward15() {
        narrator.skipSentences(2)
    }

    fun cycleSpeed() {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        val currentIdx = SPEED_STEPS.indexOfFirst {
            kotlin.math.abs(it - current.preferences.playbackSpeed) < 0.05f
        }
        val nextSpeed = SPEED_STEPS[(currentIdx + 1) % SPEED_STEPS.size]
        viewModelScope.launch {
            repository.setPlaybackSpeed(nextSpeed)
        }
    }

    fun cycleSleepTimer() {
        narrator.cycleSleepTimer()
    }

    fun setFontSize(sizeSp: Float) {
        viewModelScope.launch { repository.setFontSize(sizeSp) }
    }

    fun setLineSpacing(multiplier: Float) {
        viewModelScope.launch { repository.setLineSpacing(multiplier) }
    }

    fun setHighlightTheme(theme: HighlightTheme) {
        viewModelScope.launch { repository.setHighlightTheme(theme) }
    }

    fun setAmbientMode(mode: AmbientMode) {
        viewModelScope.launch { repository.setAmbientMode(mode) }
    }

    fun toggleAmbientSound() {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        viewModelScope.launch {
            repository.setAmbientSoundEnabled(!current.preferences.ambientSoundEnabled)
        }
    }

    fun addChapter(title: String, content: String) {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        val nextNum = current.chapters.size + 1
        viewModelScope.launch {
            repository.addChapter(current.novel.id, nextNum, title, content)
        }
    }

    fun deleteCurrentNovel() {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        narrator.pause()
        lastLoadedSignature = null
        activeNovelId.value = null
        viewModelScope.launch {
            repository.deleteNovel(current.novel.id)
            _events.send(ReaderEvent.NovelDeleted)
        }
    }

    private fun handleNarratorSentenceChanged(sentenceIdx: Int) {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        if (sentenceIdx == current.novel.currentSentenceIndex) return
        persistSentenceProgress(current, sentenceIdx)
    }

    private fun persistSentenceProgress(current: ReaderUiState.Ready, sentenceIdx: Int) {
        val safeSentence = sentenceIdx.coerceIn(0, (current.sentences.size - 1).coerceAtLeast(0))
        // Preserve the user's explicit word-level bookmark inside the same chapter
        val wordIdx = if (current.savedAnchorWord.isNotBlank()) {
            current.savedWordIndex
        } else {
            firstWordIndexForSentence(current.currentChapter.content, safeSentence)
        }
        viewModelScope.launch {
            repository.updateProgress(
                novelId = current.novel.id,
                chapterIndex = current.currentChapterIndex,
                sentenceIndex = safeSentence,
                wordIndex = wordIdx,
                anchorWordText = current.savedAnchorWord
            )
        }
    }

    private fun handleNarratorChapterFinished() {
        val current = uiState.value as? ReaderUiState.Ready ?: return
        val nextChapter = current.currentChapterIndex + 1
        if (nextChapter < current.chapters.size) {
            selectChapter(nextChapter, autoPlay = true)
        }
    }

    override fun onCleared() {
        narrator.release()
        super.onCleared()
    }
}
