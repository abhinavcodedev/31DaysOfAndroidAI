package com.android.androidai

import com.android.androidai.ui.summarizer.SummarizerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SummarizerViewModelTest {

    @Test
    fun testDefaultUiState() {
        val state = SummarizerUiState()
        assertTrue(state.cloudAllowed)
        assertFalse(state.isSummarizing)
        assertEquals("", state.inputText)
        assertEquals(0, estimateTokens(state.inputText))
    }

    @Test
    fun testTokenEstimation() {
        val text = "a".repeat(400)
        assertEquals(100, estimateTokens(text))
    }
}
