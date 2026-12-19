package com.android.androidai

import com.android.androidai.data.db.toBytes
import com.android.androidai.data.db.toFloats
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class IndexDbTest {

    @Test
    fun testFloatArrayToBytesAndBack() {
        val original = floatArrayOf(0.1234f, -0.5678f, 1.0f, 0.0f, 999.99f)
        val bytes = original.toBytes()
        assertEquals(original.size * 4, bytes.size)

        val restored = bytes.toFloats()
        assertArrayEquals(original, restored, 0.00001f)
    }
}
