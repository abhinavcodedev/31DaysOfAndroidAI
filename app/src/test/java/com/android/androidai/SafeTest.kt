package com.android.androidai

import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeTest {

    @Suppress("UNCHECKED_CAST")
    private fun <T : Throwable> allocateException(clazz: Class<T>): T {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val field = unsafeClass.getDeclaredField("theUnsafe")
        field.isAccessible = true
        val unsafe = field.get(null)
        val allocateMethod = unsafeClass.getMethod("allocateInstance", Class::class.java)
        return allocateMethod.invoke(unsafe, clazz) as T
    }

    @Test
    fun testIoExceptionMapsToTemporary() {
        val error = IOException("Network error").toAiError()
        assertTrue(error is Temporary)
        assertTrue(error.retry)
        assertEquals("No internet. Connect and tap Retry.", error.message)
    }

    @Test
    fun testCauseIoExceptionMapsToTemporary() {
        val error = Exception("Wrapped", IOException("Socket closed")).toAiError()
        assertTrue(error is Temporary)
        assertTrue(error.retry)
        assertEquals("No internet. Connect and tap Retry.", error.message)
    }

    @Test
    fun testQuotaExceededMapsToTemporary() {
        val ex = allocateException(QuotaExceededException::class.java)
        val error = ex.toAiError()
        assertTrue(error is Temporary)
        assertTrue(error.retry)
        assertEquals("Lots of people here. Trying again…", error.message)
    }

    @Test
    fun testServerExceptionMapsToTemporary() {
        val ex = allocateException(ServerException::class.java)
        val error = ex.toAiError()
        assertTrue(error is Temporary)
        assertTrue(error.retry)
        assertEquals("The AI is busy. Trying again…", error.message)
    }

    @Test
    fun testRequestTimeoutMapsToTemporary() {
        val ex = allocateException(RequestTimeoutException::class.java)
        val error = ex.toAiError()
        assertTrue(error is Temporary)
        assertTrue(error.retry)
        assertEquals("Taking too long. Check your internet.", error.message)
    }

    @Test
    fun testPromptBlockedMapsToPermanent() {
        val ex = allocateException(PromptBlockedException::class.java)
        val error = ex.toAiError()
        assertTrue(error is Permanent)
        assertFalse(error.retry)
        assertEquals("That was blocked. Try other words.", error.message)
    }

    @Test
    fun testResponseStoppedMapsToPermanent() {
        val ex = allocateException(ResponseStoppedException::class.java)
        val error = ex.toAiError()
        assertTrue(error is Permanent)
        assertFalse(error.retry)
        assertEquals("The AI stopped early. Try again.", error.message)
    }

    @Test
    fun testInvalidApiKeyMapsToPermanent() {
        val ex = allocateException(InvalidAPIKeyException::class.java)
        val error = ex.toAiError()
        assertTrue(error is Permanent)
        assertFalse(error.retry)
        assertEquals("App isn't set up right. Update it.", error.message)
    }

    @Test
    fun testServiceDisabledMapsToPermanent() {
        val ex = allocateException(ServiceDisabledException::class.java)
        val error = ex.toAiError()
        assertTrue(error is Permanent)
        assertFalse(error.retry)
        assertEquals("App isn't set up right. Update it.", error.message)
    }

    @Test
    fun testUnknownExceptionMapsToPermanent() {
        val error = IllegalStateException("Random error").toAiError()
        assertTrue(error is Permanent)
        assertFalse(error.retry)
        assertEquals("Something went wrong. Tap Retry.", error.message)
    }

    @Test
    fun testWithRetrySucceedsImmediately() = runBlocking {
        var attempts = 0
        val result = withRetry {
            attempts++
            "Success"
        }
        assertEquals("Success", result)
        assertEquals(1, attempts)
    }

    @Test
    fun testWithRetryRetriesOnTemporaryErrorThenSucceeds() = runBlocking {
        var attempts = 0
        val result = withRetry {
            attempts++
            if (attempts == 1) {
                throw IOException("Temporary failure")
            }
            "Recovered"
        }
        assertEquals("Recovered", result)
        assertEquals(2, attempts)
    }

    @Test
    fun testWithRetryThrowsImmediatelyOnPermanentError() = runBlocking {
        var attempts = 0
        var caught = false
        try {
            withRetry {
                attempts++
                throw IllegalStateException("Permanent failure")
            }
        } catch (e: Exception) {
            caught = true
            assertTrue(e is IllegalStateException)
        }
        assertTrue("Exception should be caught", caught)
        assertEquals(1, attempts)
    }

    @Test
    fun testWithRetryThrowsImmediatelyOnCancellation() = runBlocking {
        var attempts = 0
        var caught = false
        try {
            withRetry {
                attempts++
                throw CancellationException("Cancelled")
            }
        } catch (e: Exception) {
            caught = true
            assertTrue(e is CancellationException)
        }
        assertTrue("CancellationException should be caught", caught)
        assertEquals(1, attempts)
    }
}
