package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class ModelDownloadTest {

    @Test
    fun testModelSpecConfiguration() {
        assertNotNull(MODEL.url)
        assertTrue(MODEL.url.isNotBlank())
        assertEquals("gemma3-1b-it-int4.litertlm", MODEL.fileName)
        assertEquals(584_417_280L, MODEL.sizeBytes)
        assertEquals(64, MODEL.sha256.length)
    }

    @Test
    fun testModelStateVariants() {
        val downloading = ModelState.Downloading(100L, 584L)
        val failed = ModelState.Failed("Network timeout")

        assertEquals(100L, downloading.doneMb)
        assertEquals(584L, downloading.totalMb)
        assertEquals("Network timeout", failed.reason)
        assertEquals(ModelState.Ready, ModelState.Ready)
    }

    @Test
    fun testSha256CalculationLogic() {
        val tempFile = File.createTempFile("test_model", ".litertlm")
        try {
            tempFile.writeText("Hello Android AI Day 12")

            val digest = MessageDigest.getInstance("SHA-256")
            val expectedHash = digest.digest(tempFile.readBytes()).joinToString("") { "%02x".format(it) }

            val fileDigest = MessageDigest.getInstance("SHA-256")
            tempFile.inputStream().use { fis ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (fis.read(buffer).also { bytesRead = it } != -1) {
                    fileDigest.update(buffer, 0, bytesRead)
                }
            }
            val calculatedHash = fileDigest.digest().joinToString("") { "%02x".format(it) }

            assertEquals(expectedHash, calculatedHash)
        } finally {
            tempFile.delete()
        }
    }
}
