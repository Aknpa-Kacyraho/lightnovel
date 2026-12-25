package com.kacyraho.lightnovel.feature.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderTtsChunkTest {
    @Test
    fun shortTextStaysSingleChunk() {
        val chunks = speechChunks("「おはよう」。今日はいい天気です。")
        assertEquals(1, chunks.size)
        assertEquals("「おはよう」。今日はいい天気です。", chunks.single())
    }

    @Test
    fun longChapterIsSplitWithinLimit() {
        val text = (1..5_000).joinToString("") { "あ" }
        val chunks = speechChunks(text, maxChars = 3_000)
        assertEquals(2, chunks.size)
        assertTrue(chunks.all { it.length <= 3_000 })
        assertEquals(text, chunks.joinToString(""))
    }

    @Test
    fun longSentenceIsHardSplitWithoutLosingText() {
        val text = "文".repeat(7_500) + "。"
        val chunks = speechChunks(text, maxChars = 3_000)
        assertEquals(3, chunks.size)
        assertTrue(chunks.all { it.length <= 3_000 })
        assertEquals(text, chunks.joinToString(""))
    }

    @Test
    fun blankTextProducesNoChunk() {
        assertTrue(speechChunks("  \n\t ").isEmpty())
    }
}
