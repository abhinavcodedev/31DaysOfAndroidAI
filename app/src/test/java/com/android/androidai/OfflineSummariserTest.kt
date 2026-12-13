package com.android.androidai

import com.google.mlkit.genai.common.GenAiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineSummariserTest {

    @Test
    fun testPath1_PasteTweet_TooShort_NoCallMade() {
        val tweet = "Just setting up my twttr" // < 400 chars
        val route = chooseRoute(tweet, nanoReady = true, cloudAllowed = true)
        assertTrue(route is Route.Blocked)
        assertEquals("Too short. Paste more text.", (route as Route.Blocked).why)
    }

    @Test
    fun testPath2_Paste500WordArticle_OnNanoPhone_RoutesToOnDevice() {
        val article500Words = "Word ".repeat(500) // ~2500 chars, ~625 tokens
        val route = chooseRoute(article500Words, nanoReady = true, cloudAllowed = true)
        assertEquals(Route.OnDevice, route)
    }

    @Test
    fun testPath3_Paste15000Chars_TooLongForOnDevice_RoutesToCloud() {
        val longArticle = "a".repeat(15_000) // ~3750 tokens (>3500)
        val route = chooseRoute(longArticle, nanoReady = true, cloudAllowed = true)
        assertTrue(route is Route.Cloud)
        assertEquals("Too long for on-device", (route as Route.Cloud).why)
    }

    @Test
    fun testPath4_RunOnEmulator_NoNano_CloudAllowed_RoutesToCloud() {
        val article = "Word ".repeat(100) // 500 chars (>400)
        val route = chooseRoute(article, nanoReady = false, cloudAllowed = true)
        assertTrue(route is Route.Cloud)
        assertEquals("No Gemini Nano on this phone", (route as Route.Cloud).why)
    }

    @Test
    fun testPath5_RunOnEmulator_NoNano_CloudSwitchOff_BlockedWithClearMessage() {
        val article = "Word ".repeat(100)
        val route = chooseRoute(article, nanoReady = false, cloudAllowed = false)
        assertTrue(route is Route.Blocked)
        assertEquals("No Gemini Nano on this phone, and the cloud is off.", (route as Route.Blocked).why)
    }

    @Test
    fun testPath6_QuotaOrBusyError_TriggersFallbackReason() {
        val busyEx = GenAiException("Busy", null, GenAiException.ErrorCode.BUSY)
        val reason = fallbackReason(busyEx)
        assertEquals("Gemini Nano was busy", reason)
    }

    @Test
    fun testPath7_BackgroundUseBlocked_NoFallbackToCloud() {
        val bgEx = GenAiException("Background blocked", null, GenAiException.ErrorCode.REQUEST_PROCESSING_ERROR)
        val reason = fallbackReason(bgEx)
        assertEquals("On-device error 4", reason)
    }
}
