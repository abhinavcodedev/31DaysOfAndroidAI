package com.android.androidai

import com.android.androidai.data.db.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class VectorMathTest {

    @Test
    fun testDotProductCalculation() {
        val a = floatArrayOf(0.6f, 0.8f)
        val b = floatArrayOf(0.8f, 0.6f)
        val result = dot(a, b)
        assertEquals(0.96f, result, 0.001f)
    }

    @Test
    fun testDotProductUnrelatedVectors() {
        val a = floatArrayOf(0.6f, 0.8f)
        val b = floatArrayOf(-0.8f, 0.6f)
        val result = dot(a, b)
        assertEquals(0.0f, result, 0.001f)
    }

    @Test
    fun testNormalizeScalesToLengthOne() {
        val unnormalized = floatArrayOf(3.0f, 4.0f)
        val norm = normalize(unnormalized)
        val length = sqrt(dot(norm, norm))
        assertEquals(1.0f, length, 0.0001f)
        assertEquals(0.6f, norm[0], 0.001f)
        assertEquals(0.8f, norm[1], 0.001f)
    }

    @Test
    fun testCosineSimilarityIdenticalVectors() {
        val v = floatArrayOf(0.5f, 0.5f, 0.5f, 0.5f)
        val sim = cosine(v, v)
        assertEquals(1.0f, sim, 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testDifferentVectorSizesThrowException() {
        val a = floatArrayOf(1f, 2f)
        val b = floatArrayOf(1f, 2f, 3f)
        dot(a, b)
    }

    @Test
    fun testTestPairsDatasetHasSameAndDiffEntries() {
        val sameCount = testPairs.count { it.same }
        val diffCount = testPairs.count { !it.same }
        assertTrue("Should have SAME pairs", sameCount >= 4)
        assertTrue("Should have diff pairs", diffCount >= 4)
    }
}
