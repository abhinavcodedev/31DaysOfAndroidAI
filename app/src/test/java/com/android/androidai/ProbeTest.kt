package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProbeTest {

    @Test
    fun testProbeSet() {
        assertEquals(8, PROBES.size)
        assertTrue(SPEED_PROMPT.contains("120 words"))
    }

    @Test
    fun testProbeItem() {
        val probe = Probe("Question?", listOf("answer"))
        assertEquals("Question?", probe.question)
        assertEquals(listOf("answer"), probe.mustContain)
    }
}
