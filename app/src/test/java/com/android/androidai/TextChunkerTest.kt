package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextChunkerTest {

    @Test
    fun testShortTextReturnsSingleChunk() {
        val shortText = "Dentist appointment at 5 PM on Friday for routine checkup."
        val chunks = chunkText(shortText)
        assertEquals(1, chunks.size)
        assertEquals(shortText, chunks[0])
    }

    @Test
    fun testEmptyOrBlankTextReturnsEmptyList() {
        assertTrue(chunkText("").isEmpty())
        assertTrue(chunkText("   ").isEmpty())
    }

    @Test
    fun testLongTextSplitsWithOverlap() {
        val paragraph1 = "First paragraph with details about dentist visit on Friday."
        val paragraph2 = "Second paragraph regarding electric bill payment due on 18th."
        val paragraph3 = "Third paragraph with grocery list containing milk and eggs."
        val longText = "$paragraph1\n\n$paragraph2\n\n$paragraph3"

        val chunks = chunkText(longText, maxChars = 80, overlap = 20)
        assertTrue(chunks.size > 1)
        // Ensure each chunk is within bounds or properly non-empty
        chunks.forEach { chunk ->
            assertTrue(chunk.isNotBlank())
        }
    }
}
