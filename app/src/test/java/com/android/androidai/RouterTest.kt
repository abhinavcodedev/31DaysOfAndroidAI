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
        assertTrue(route is Route.Device)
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

    @Test
    fun testPureRouteDecisionTree() {
        val rules = RoutingRules(deviceMaxInputTokens = 100, deviceWins = setOf(Kind.SHORT, Kind.JSON))

        // 1. Neither device nor cloud available -> Blocked
        val condNoDeviceNoCloud = Conditions(
            deviceReady = false, online = false, metered = false, powerSave = false, thermal = 0, cloudPolicy = CloudPolicy.NEVER
        )
        val r1 = route(AiRequest(Kind.SHORT, "hello"), condNoDeviceNoCloud, rules)
        assertTrue(r1 is Route.Blocked)
        assertTrue(r1.why.contains("isn't downloaded yet"))

        // 2. Private request -> Device (stays on phone)
        val condPrivate = Conditions(
            deviceReady = true, online = true, metered = false, powerSave = false, thermal = 0, cloudPolicy = CloudPolicy.ALLOWED
        )
        val r2 = route(AiRequest(Kind.SHORT, "private prompt", private = true), condPrivate, rules)
        assertTrue(r2 is Route.Device)
        assertEquals("private, stays on this phone", r2.why)

        // 3. Thermal severe -> Cloud
        val condHot = Conditions(
            deviceReady = true, online = true, metered = false, powerSave = false, thermal = 3, cloudPolicy = CloudPolicy.ALLOWED
        )
        val r3 = route(AiRequest(Kind.SHORT, "hello"), condHot, rules)
        assertTrue(r3 is Route.Cloud)
        assertEquals("phone is hot", r3.why)

        // 4. Battery saver -> Cloud
        val condSaver = Conditions(
            deviceReady = true, online = true, metered = false, powerSave = true, thermal = 0, cloudPolicy = CloudPolicy.ALLOWED
        )
        val r4 = route(AiRequest(Kind.SHORT, "hello"), condSaver, rules)
        assertTrue(r4 is Route.Cloud)
        assertEquals("battery saver is on", r4.why)

        // 5. Device wins task -> Device
        val condNormal = Conditions(
            deviceReady = true, online = true, metered = false, powerSave = false, thermal = 0, cloudPolicy = CloudPolicy.ALLOWED
        )
        val r5 = route(AiRequest(Kind.SHORT, "hello"), condNormal, rules)
        assertTrue(r5 is Route.Device)
        assertEquals("faster here for this task", r5.why)

        // 6. Summary task -> Cloud
        val r6 = route(AiRequest(Kind.SUMMARY, "hello"), condNormal, rules)
        assertTrue(r6 is Route.Cloud)
        assertEquals("better in the cloud for this task", r6.why)
    }

    class FakeEngine(
        override val name: String,
        override val where: Where,
        private val output: String,
        private val fail: Boolean = false,
    ) : InferenceEngine {
        override suspend fun prepare() = Unit
        override fun generate(prompt: String): kotlinx.coroutines.flow.Flow<String> = kotlinx.coroutines.flow.flow {
            if (fail) throw IllegalStateException("Engine failed")
            emit(output)
        }
        override suspend fun close() = Unit
    }

    @Test
    fun testAnswerFlowWithFallbackAndDecisionLogging() = kotlinx.coroutines.runBlocking {
        val devEngine = FakeEngine("Device Engine", Where.DEVICE, "OnDevice response", fail = true)
        val cloudEngine = FakeEngine("Cloud Engine", Where.CLOUD, "Cloud response", fail = false)
        val cond = Conditions(
            deviceReady = true, online = true, metered = false, powerSave = false, thermal = 0, cloudPolicy = CloudPolicy.ALLOWED
        )
        val rules = RoutingRules(deviceMaxInputTokens = 100, deviceWins = setOf(Kind.SHORT))
        val req = AiRequest(Kind.SHORT, "test prompt")

        val events = mutableListOf<Event>()
        var loggedDecision: Decision? = null

        answer(req, cond, rules, devEngine, cloudEngine) { decision ->
            loggedDecision = decision
        }.collect { events.add(it) }

        assertEquals(4, events.size)
        assertTrue(events[0] is Event.Source)
        assertEquals("On this phone · faster here for this task", (events[0] as Event.Source).label)
        assertTrue(events[1] is Event.Reset)
        assertTrue(events[2] is Event.Source)
        assertEquals("Cloud · on-device failed", (events[2] as Event.Source).label)
        assertTrue(events[3] is Event.Piece)
        assertEquals("Cloud response", (events[3] as Event.Piece).text)

        assertEquals(Kind.SHORT, loggedDecision?.kind)
        assertEquals("DEVICE", loggedDecision?.route)
        assertEquals("faster here for this task", loggedDecision?.why)
        assertTrue(loggedDecision?.fellBack == true)
    }
}
