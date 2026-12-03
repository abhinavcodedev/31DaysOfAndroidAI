package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Test

class SamplerTest {

    @Test
    fun probabilitiesAddUpTo1() {
        val temperatures = listOf(0.1, 0.5, 1.0, 1.5, 2.0)
        for (temp in temperatures) {
            val probs = probabilities(scores, temp)
            val sum = probs.sumOf { it.second }
            assertEquals("Probabilities sum for temp $temp should equal 1.0", 1.0, sum, 0.0001)
        }
    }

    @Test
    fun topK1AlwaysPicksFlexible() {
        val probs = probabilities(scores, temperature = 1.0)
        val shortlisted = shortlist(probs, topK = 1, topP = 1.0)

        assertEquals(1, shortlisted.size)
        assertEquals("flexible", shortlisted.first().first)

        repeat(50) {
            val pickedWord = pick(shortlisted)
            assertEquals("flexible", pickedWord)
        }
    }
}
