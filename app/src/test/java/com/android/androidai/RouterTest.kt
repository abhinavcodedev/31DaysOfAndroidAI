package com.android.androidai

import com.google.mlkit.genai.common.GenAiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterTest {

    @Test
    fun testTooShortTextReturnsBlocked() {
        val route = chooseRoute("short text", nanoReady = true, cloudAllowed = true)
        assertTrue(route is Route.Blocked)
        assertEquals("Too short. Paste more text.", (route as Route.Blocked).why)
    }

    @Test
    fun testNanoReadyNormalTextReturnsOnDevice() {
        val longText = "a".repeat(500)
        val route = chooseRoute(longText, nanoReady = true, cloudAllowed = false)
        assertEquals(Route.OnDevice, route)
    }

    @Test
    fun testNoNanoCloudAllowedReturnsCloud() {
        val longText = "a".repeat(500)
        val route = chooseRoute(longText, nanoReady = false, cloudAllowed = true)
        assertTrue(route is Route.Cloud)
        assertEquals("No Gemini Nano on this phone", (route as Route.Cloud).why)
    }

    @Test
    fun testNoNanoCloudDisallowedReturnsBlocked() {
        val longText = "a".repeat(500)
        val route = chooseRoute(longText, nanoReady = false, cloudAllowed = false)
        assertTrue(route is Route.Blocked)
        assertEquals("No Gemini Nano on this phone, and the cloud is off.", (route as Route.Blocked).why)
    }

    @Test
    fun testTooLongTextReturnsCloudWhenAllowed() {
        val veryLongText = "a".repeat(15_000)
        val route = chooseRoute(veryLongText, nanoReady = true, cloudAllowed = true)
        assertTrue(route is Route.Cloud)
        assertEquals("Too long for on-device", (route as Route.Cloud).why)
    }

    @Test
    fun testFallbackReasonMapping() {
        val busyEx = GenAiException("Busy", null, GenAiException.ErrorCode.BUSY)
        assertEquals("Gemini Nano was busy", fallbackReason(busyEx))

        val tooLargeEx = GenAiException("Too large", null, GenAiException.ErrorCode.REQUEST_TOO_LARGE)
        assertEquals("Too long for on-device", fallbackReason(tooLargeEx))

        val unknownEx = GenAiException("Error", null, GenAiException.ErrorCode.UNKNOWN)
        assertEquals("On-device error 0", fallbackReason(unknownEx))
    }
}
