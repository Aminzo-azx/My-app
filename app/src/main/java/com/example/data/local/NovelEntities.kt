package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "novels")
data class NovelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val genre: String,
    val synopsis: String,
    val coverKey: String,
    val accentHex: Long,
    val languageCode: String,
    val currentChapterIndex: Int = 0,
    val currentSentenceIndex: Int = 0,
    val currentWordIndex: Int = 0,
    val anchorWordText: String = "",
    val isFavorite: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId")]
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val novelId: Long,
    val chapterNumber: Int,
    val title: String,
    val content: String
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("novelId")]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val novelId: Long,
    val chapterIndex: Int,
    val sentenceIndex: Int,
    val wordIndex: Int = 0,
    val anchorWord: String = "",
    val excerpt: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class IndexedWord(
    val globalIndex: Int,
    val paragraphIndex: Int,
    val text: String,
    val startInParagraph: Int,
    val endInParagraph: Int
)

data class IndexedParagraph(
    val index: Int,
    val text: String,
    val words: List<IndexedWord>,
    val firstWordIndex: Int,
    val lastWordIndex: Int
)

data class NovelWithChapters(
    val novel: NovelEntity,
    val chapters: List<ChapterEntity>,
    val totalSentences: Int = chapters.sumOf { splitSentences(it.content).size }.coerceAtLeast(1),
    val completedSentences: Int = computeCompletedSentences(novel, chapters),
    val progressFraction: Float = (completedSentences.toFloat() / totalSentences.toFloat()).coerceIn(0f, 1f)
)

private fun computeCompletedSentences(
    novel: NovelEntity,
    chapters: List<ChapterEntity>
): Int {
    var count = 0
    chapters.forEachIndexed { idx, chapter ->
        val size = splitSentences(chapter.content).size
        when {
            idx < novel.currentChapterIndex -> count += size
            idx == novel.currentChapterIndex -> count += novel.currentSentenceIndex.coerceIn(0, size)
        }
    }
    return count
}

private val PARAGRAPH_SPLIT_REGEX = Regex("\\n+")
private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?؟۔])\\s+")
private val WORD_TOKEN_REGEX = Regex("\\S+")

fun splitSentences(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    val result = mutableListOf<String>()
    for (paragraph in text.split(PARAGRAPH_SPLIT_REGEX)) {
        val trimmed = paragraph.trim()
        if (trimmed.isEmpty()) continue
        for (part in trimmed.split(SENTENCE_SPLIT_REGEX)) {
            val clean = part.trim()
            if (clean.isNotEmpty()) {
                result.add(clean)
            }
        }
    }
    return result.ifEmpty { listOf(text.trim()) }
}

fun parseChapterParagraphs(content: String): List<IndexedParagraph> {
    if (content.isBlank()) return emptyList()
    val sentences = splitSentences(content)
    // Group sentences into comfortable reading paragraphs of 2-3 sentences
    val grouped = sentences.chunked(2).map { it.joinToString(" ") }
    var globalWordCounter = 0
    return grouped.mapIndexed { pIdx, paragraphText ->
        val words = mutableListOf<IndexedWord>()
        val firstIdx = globalWordCounter
        for (match in WORD_TOKEN_REGEX.findAll(paragraphText)) {
            words.add(
                IndexedWord(
                    globalIndex = globalWordCounter,
                    paragraphIndex = pIdx,
                    text = match.value,
                    startInParagraph = match.range.first,
                    endInParagraph = match.range.last + 1
                )
            )
            globalWordCounter++
        }
        val lastIdx = (globalWordCounter - 1).coerceAtLeast(firstIdx)
        IndexedParagraph(
            index = pIdx,
            text = paragraphText,
            words = words,
            firstWordIndex = firstIdx,
            lastWordIndex = lastIdx
        )
    }
}

fun countTotalWords(paragraphs: List<IndexedParagraph>): Int =
    paragraphs.sumOf { it.words.size }

fun sentenceIndexForWord(content: String, targetWordIndex: Int): Int {
    val sentences = splitSentences(content)
    if (sentences.isEmpty()) return 0
    var cursor = 0
    sentences.forEachIndexed { sIdx, sentence ->
        val count = WORD_TOKEN_REGEX.findAll(sentence).count().coerceAtLeast(1)
        if (targetWordIndex < cursor + count) return sIdx
        cursor += count
    }
    return sentences.lastIndex
}

fun firstWordIndexForSentence(content: String, targetSentenceIndex: Int): Int {
    val sentences = splitSentences(content)
    if (sentences.isEmpty()) return 0
    val clamped = targetSentenceIndex.coerceIn(0, sentences.lastIndex)
    var cursor = 0
    for (i in 0 until clamped) {
        cursor += WORD_TOKEN_REGEX.findAll(sentences[i]).count().coerceAtLeast(1)
    }
    return cursor
}

fun buildWordExcerpt(paragraphs: List<IndexedParagraph>, targetWordIndex: Int, radius: Int = 4): String {
    val allWords = paragraphs.flatMap { it.words }
    if (allWords.isEmpty()) return ""
    val clamped = targetWordIndex.coerceIn(0, allWords.lastIndex)
    val start = (clamped - radius).coerceAtLeast(0)
    val end = (clamped + radius).coerceAtMost(allWords.lastIndex)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < allWords.lastIndex) "…" else ""
    return prefix + allWords.subList(start, end + 1).joinToString(" ") { it.text } + suffix
}
