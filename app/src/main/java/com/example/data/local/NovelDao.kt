package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NovelDao {
    @Query("SELECT * FROM novels ORDER BY lastOpenedAt DESC, id ASC")
    fun observeAllNovels(): Flow<List<NovelEntity>>

    @Query("SELECT * FROM chapters ORDER BY novelId ASC, chapterNumber ASC")
    fun observeAllChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM novels WHERE id = :novelId LIMIT 1")
    fun observeNovel(novelId: Long): Flow<NovelEntity?>

    @Query("SELECT * FROM chapters WHERE novelId = :novelId ORDER BY chapterNumber ASC")
    fun observeChapters(novelId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM bookmarks WHERE novelId = :novelId ORDER BY chapterIndex ASC, wordIndex ASC, sentenceIndex ASC")
    fun observeBookmarks(novelId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT COUNT(*) FROM novels")
    suspend fun countNovels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNovel(novel: NovelEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE novelId = :novelId AND chapterIndex = :chapterIndex AND sentenceIndex = :sentenceIndex")
    suspend fun deleteBookmark(novelId: Long, chapterIndex: Int, sentenceIndex: Int)

    @Query("DELETE FROM bookmarks WHERE novelId = :novelId AND chapterIndex = :chapterIndex AND wordIndex = :wordIndex")
    suspend fun deleteWordBookmark(novelId: Long, chapterIndex: Int, wordIndex: Int)

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmarkById(bookmarkId: Long)

    @Query(
        """
        UPDATE novels
        SET currentChapterIndex = :chapterIndex,
            currentSentenceIndex = :sentenceIndex,
            currentWordIndex = :wordIndex,
            anchorWordText = :anchorWordText,
            lastOpenedAt = :timestamp
        WHERE id = :novelId
        """
    )
    suspend fun updateProgress(
        novelId: Long,
        chapterIndex: Int,
        sentenceIndex: Int,
        wordIndex: Int,
        anchorWordText: String,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE novels SET isFavorite = :isFavorite WHERE id = :novelId")
    suspend fun updateFavorite(novelId: Long, isFavorite: Boolean)

    @Query("UPDATE novels SET lastOpenedAt = :timestamp WHERE id = :novelId")
    suspend fun markOpened(novelId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM novels WHERE id = :novelId")
    suspend fun deleteNovel(novelId: Long)

    @Transaction
    suspend fun insertNovelWithChapters(novel: NovelEntity, chapters: List<ChapterEntity>): Long {
        val id = insertNovel(novel)
        insertChapters(chapters.map { it.copy(novelId = id) })
        return id
    }
}
