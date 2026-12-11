package com.example.data

import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.local.AmbientMode
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.CoverKeys
import com.example.data.local.HighlightTheme
import com.example.data.local.MyNovelsDatabase
import com.example.data.local.NovelDao
import com.example.data.local.NovelEntity
import com.example.data.local.NovelWithChapters
import com.example.data.local.ReaderPreferences
import com.example.data.local.ReaderPreferencesStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class NovelRepository(
    private val dao: NovelDao,
    private val preferencesStore: ReaderPreferencesStore
) {
    val readerPreferences: Flow<ReaderPreferences> = preferencesStore.preferences

    val novelsWithChapters: Flow<List<NovelWithChapters>> = combine(
        dao.observeAllNovels(),
        dao.observeAllChapters()
    ) { novels, chapters ->
        val byNovel = chapters.groupBy { it.novelId }
        novels.map { novel ->
            NovelWithChapters(
                novel = novel,
                chapters = byNovel[novel.id].orEmpty()
            )
        }
    }

    suspend fun ensureSeeded() {
        MyNovelsDatabase.seedIfEmpty(dao)
    }

    fun observeNovel(novelId: Long): Flow<NovelEntity?> = dao.observeNovel(novelId)

    fun observeChapters(novelId: Long): Flow<List<ChapterEntity>> = dao.observeChapters(novelId)

    fun observeBookmarks(novelId: Long): Flow<List<BookmarkEntity>> = dao.observeBookmarks(novelId)

    suspend fun updateProgress(
        novelId: Long,
        chapterIndex: Int,
        sentenceIndex: Int,
        wordIndex: Int,
        anchorWordText: String
    ) {
        dao.updateProgress(
            novelId = novelId,
            chapterIndex = chapterIndex,
            sentenceIndex = sentenceIndex,
            wordIndex = wordIndex,
            anchorWordText = anchorWordText
        )
    }

    suspend fun saveWordAnchoredBookmark(
        novelId: Long,
        chapterIndex: Int,
        sentenceIndex: Int,
        wordIndex: Int,
        anchorWord: String,
        excerpt: String
    ) {
        dao.updateProgress(
            novelId = novelId,
            chapterIndex = chapterIndex,
            sentenceIndex = sentenceIndex,
            wordIndex = wordIndex,
            anchorWordText = anchorWord
        )
        dao.deleteWordBookmark(novelId, chapterIndex, wordIndex)
        dao.insertBookmark(
            BookmarkEntity(
                novelId = novelId,
                chapterIndex = chapterIndex,
                sentenceIndex = sentenceIndex,
                wordIndex = wordIndex,
                anchorWord = anchorWord,
                excerpt = excerpt
            )
        )
    }

    suspend fun toggleBookmark(
        novelId: Long,
        chapterIndex: Int,
        sentenceIndex: Int,
        wordIndex: Int,
        anchorWord: String,
        excerpt: String,
        currentlyBookmarked: Boolean
    ) {
        if (currentlyBookmarked) {
            dao.deleteBookmark(novelId, chapterIndex, sentenceIndex)
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    novelId = novelId,
                    chapterIndex = chapterIndex,
                    sentenceIndex = sentenceIndex,
                    wordIndex = wordIndex,
                    anchorWord = anchorWord,
                    excerpt = excerpt
                )
            )
        }
    }

    suspend fun toggleFavorite(novelId: Long, isFavorite: Boolean) {
        dao.updateFavorite(novelId, isFavorite)
    }

    suspend fun markOpened(novelId: Long) {
        dao.markOpened(novelId)
    }

    suspend fun deleteBookmarkById(bookmarkId: Long) {
        dao.deleteBookmarkById(bookmarkId)
    }

    suspend fun addOfflineNovel(
        title: String,
        author: String,
        genre: String,
        synopsis: String,
        chapterTitle: String,
        content: String,
        coverKey: String,
        accentHex: Long,
        languageCode: String
    ): Long {
        val novel = NovelEntity(
            title = title.trim(),
            author = author.trim().ifBlank { "My novels" },
            genre = genre.trim().ifBlank { if (languageCode.startsWith("ar")) "قصة" else "Story" },
            synopsis = synopsis.trim().ifBlank { content.trim().take(120) },
            coverKey = coverKey,
            accentHex = accentHex,
            languageCode = languageCode
        )
        val chapter = ChapterEntity(
            novelId = 0,
            chapterNumber = 1,
            title = chapterTitle.trim().ifBlank {
                if (languageCode.startsWith("ar")) "الفصل الأول" else "Chapter 1"
            },
            content = content.trim()
        )
        return dao.insertNovelWithChapters(novel, listOf(chapter))
    }

    suspend fun addChapter(novelId: Long, chapterNumber: Int, title: String, content: String) {
        dao.insertChapters(
            listOf(
                ChapterEntity(
                    novelId = novelId,
                    chapterNumber = chapterNumber,
                    title = title.trim(),
                    content = content.trim()
                )
            )
        )
    }

    suspend fun deleteNovel(novelId: Long) {
        dao.deleteNovel(novelId)
    }

    suspend fun setFontSize(sizeSp: Float) = preferencesStore.setFontSize(sizeSp)
    suspend fun setLineSpacing(multiplier: Float) = preferencesStore.setLineSpacing(multiplier)
    suspend fun setPlaybackSpeed(speed: Float) = preferencesStore.setPlaybackSpeed(speed)
    suspend fun setHighlightTheme(theme: HighlightTheme) = preferencesStore.setHighlightTheme(theme)
    suspend fun setAmbientMode(mode: AmbientMode) = preferencesStore.setAmbientMode(mode)
    suspend fun setAmbientSoundEnabled(enabled: Boolean) = preferencesStore.setAmbientSoundEnabled(enabled)

    companion object {
        @DrawableRes
        fun coverDrawableRes(coverKey: String): Int = when (coverKey) {
            CoverKeys.AMBER_OBSERVATORY -> R.drawable.img_cover_amber_observatory_1796928312406
            CoverKeys.EMERALD_OCEAN -> R.drawable.img_cover_emerald_ocean_1796928312533
            CoverKeys.CRIMSON_ECLIPSE -> R.drawable.img_cover_crimson_eclipse_1796928312739
            else -> R.drawable.img_cover_void_chronicle_1796928322292
        }
    }
}
