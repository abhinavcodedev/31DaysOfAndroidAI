package com.android.androidai

import com.android.androidai.domain.usecase.ParseRoastUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParseRoastUseCaseTest {

    private val parseRoastUseCase = ParseRoastUseCase()

    @Test
    fun parseStandardRoastResponse() {
        val rawText = """
            Roast: Three !! in one line. That's not null safety, that's a trust issue.
            Fix: val name = user?.profile?.name ?: "Guest"
            Score: 2/10
        """.trimIndent()

        val parsed = parseRoastUseCase(rawText)

        assertTrue(parsed.isParsed)
        assertEquals("Three !! in one line. That's not null safety, that's a trust issue.", parsed.roast)
        assertEquals("val name = user?.profile?.name ?: \"Guest\"", parsed.fix)
        assertEquals(2, parsed.score)
    }

    @Test
    fun parsePartialRoastResponseWithoutScore() {
        val rawText = """
            Roast: GlobalScope is dangerous.
            Fix: viewModelScope.launch { }
        """.trimIndent()

        val parsed = parseRoastUseCase(rawText)

        assertTrue(parsed.isParsed)
        assertEquals("GlobalScope is dangerous.", parsed.roast)
        assertEquals("viewModelScope.launch { }", parsed.fix)
        assertNull(parsed.score)
    }

    @Test
    fun parseUnformattedResponseReturnsNotParsed() {
        val rawText = "Please submit some valid Kotlin code for me to roast."

        val parsed = parseRoastUseCase(rawText)

        assertFalse(parsed.isParsed)
        assertNull(parsed.roast)
        assertNull(parsed.fix)
        assertNull(parsed.score)
        assertEquals(rawText, parsed.rawText)
    }
}
