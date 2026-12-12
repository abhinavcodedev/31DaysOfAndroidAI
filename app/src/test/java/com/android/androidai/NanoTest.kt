package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Test

class NanoTest {

    @Test
    fun testNanoStatusLabels() {
        assertEquals("Ready on this phone", NanoStatus.AVAILABLE.label)
        assertEquals("Supported. Downloads on first use", NanoStatus.DOWNLOADABLE.label)
        assertEquals("Supported. Downloading now", NanoStatus.DOWNLOADING.label)
        assertEquals("Not supported here. Use the cloud", NanoStatus.UNAVAILABLE.label)
    }
}
