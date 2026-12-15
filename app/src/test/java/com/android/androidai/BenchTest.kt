package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Test

class BenchTest {

    @Test
    fun testBenchDataClass() {
        val bench = Bench(
            name = "gemma-3-1b-it.litertlm",
            fileMb = 584,
            loadMs = 1200,
            ramMb = 850,
            passed = 7,
            total = 8,
            tokensPerSecond = 34.5,
            backend = "GPU"
        )
        assertEquals("gemma-3-1b-it.litertlm", bench.name)
        assertEquals(584L, bench.fileMb)
        assertEquals(1200L, bench.loadMs)
        assertEquals(850, bench.ramMb)
        assertEquals(7, bench.passed)
        assertEquals(8, bench.total)
        assertEquals(34.5, bench.tokensPerSecond, 0.01)
        assertEquals("GPU", bench.backend)
    }
}
