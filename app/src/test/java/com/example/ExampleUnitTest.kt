package com.example

import com.example.data.local.ChapterEntity
import com.example.data.local.NovelEntity
import com.example.data.local.NovelWithChapters
import com.example.data.local.buildWordExcerpt
import com.example.data.local.countTotalWords
import com.example.data.local.firstWordIndexForSentence
import com.example.data.local.parseChapterParagraphs
import com.example.data.local.sentenceIndexForWord
import com.example.data.local.splitSentences
import com.example.ui.viewmodel.INITIAL_SKELETON_HOLD_MS
import com.example.ui.viewmodel.SLOT_REVEAL_INTERVAL_MS
import com.example.ui.viewmodel.isProgressiveSlotRevealed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun splitSentences_handlesEnglishAndArabicPunctuation() {
        val arabic = "انفتح الباب الأزرق. هل سمعت الهمس؟ صمتت الساعة أخيراً!"
        val sentences = splitSentences(arabic)
        assertEquals(3, sentences.size)
        assertEquals("هل سمعت الهمس؟", sentences[1])
    }

    @Test
    fun parseChapterParagraphs_indexesWordsContiguously() {
        val text = "Blue mist drifted slowly. Stars flickered above the tower. Silence returned."
        val paragraphs = parseChapterParagraphs(text)
        val total = countTotalWords(paragraphs)
        assertEquals(11, total)

        val indices = paragraphs.flatMap { it.words }.map { it.globalIndex }
        assertEquals((0 until total).toList(), indices)
        assertEquals(1, sentenceIndexForWord(text, 5))
        assertEquals(4, firstWordIndexForSentence(text, 1))

        val excerpt = buildWordExcerpt(paragraphs, targetWordIndex = 5, radius = 2)
        assertTrue(excerpt.contains("flickered"))
    }

    @Test
    fun novelWithChapters_computesProgressFraction() {
        val novel = NovelEntity(
            id = 1L,
            title = "Void Chronicle",
            author = "A. Author",
            genre = "Sci-Fi",
            synopsis = "Synopsis",
            coverKey = "void",
            accentHex = 0xFF1E5AE0,
            languageCode = "en",
            currentChapterIndex = 1,
            currentSentenceIndex = 1
        )
        val chapters = listOf(
            ChapterEntity(id = 1L, novelId = 1L, chapterNumber = 1, title = "One", content = "First. Second."),
            ChapterEntity(id = 2L, novelId = 1L, chapterNumber = 2, title = "Two", content = "Third. Fourth.")
        )
        val aggregate = NovelWithChapters(novel = novel, chapters = chapters)
        assertEquals(4, aggregate.totalSentences)
        assertEquals(3, aggregate.completedSentences)
        assertEquals(0.75f, aggregate.progressFraction, 0.001f)
    }

    @Test
    fun progressiveSkeletonReveal_unlocksSlotsSequentially() {
        assertEquals(7_000L, INITIAL_SKELETON_HOLD_MS)
        assertEquals(3_000L, SLOT_REVEAL_INTERVAL_MS)
        assertFalse(isProgressiveSlotRevealed(isDataReady = false, revealedSlotCount = 3, slotIndex = 0))
        assertFalse(isProgressiveSlotRevealed(isDataReady = true, revealedSlotCount = 0, slotIndex = 0))
        assertTrue(isProgressiveSlotRevealed(isDataReady = true, revealedSlotCount = 1, slotIndex = 0))
        assertFalse(isProgressiveSlotRevealed(isDataReady = true, revealedSlotCount = 1, slotIndex = 1))
        assertTrue(isProgressiveSlotRevealed(isDataReady = true, revealedSlotCount = 4, slotIndex = 3))
    }
}
