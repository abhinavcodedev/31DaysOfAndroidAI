package com.android.androidai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class HarnessTest {

    @Test
    fun testTaskAndRunResultDataClasses() {
        val task = Task(name = "Short Answer", prompt = "What is Kotlin?")
        val result = RunResult(
            engine = "Device · gemma",
            task = task.name,
            ttftMs = 120L,
            totalMs = 850L,
            tokensPerSecond = 25.4,
            outTokens = 30,
            error = null,
            thermal = 0
        )

        assertEquals("Short Answer", task.name)
        assertEquals("What is Kotlin?", task.prompt)
        assertEquals("Device · gemma", result.engine)
        assertEquals(120L, result.ttftMs)
        assertEquals(850L, result.totalMs)
        assertEquals(25.4, result.tokensPerSecond!!, 0.01)
        assertEquals(30, result.outTokens)
        assertNull(result.error)
        assertEquals(0, result.thermal)
    }

    @Test
    fun testTasksListContainsThreeTasks() {
        assertEquals(3, TASKS.size)
        assertEquals("short", TASKS[0].name)
        assertEquals("summary", TASKS[1].name)
        assertEquals("json", TASKS[2].name)
    }

    @Test
    fun testPercentileCalculation() {
        val list = listOf(10L, 20L, 30L, 40L, 50L)
        assertEquals(30L, list.pct(0.5))
        assertEquals(50L, list.pct(0.9))
        assertNull(emptyList<Long>().pct(0.5))
    }

    @Test
    fun testEngineReportRowsAndCsv() {
        val run1 = RunResult(
            engine = "Device · gemma-2b",
            task = "short",
            ttftMs = 100L,
            totalMs = 500L,
            tokensPerSecond = 20.0,
            outTokens = 10,
            error = null,
            thermal = 0
        )
        val run2 = RunResult(
            engine = "Device · gemma-2b",
            task = "short",
            ttftMs = 120L,
            totalMs = 520L,
            tokensPerSecond = 22.0,
            outTokens = 11,
            error = null,
            thermal = 0
        )
        val report = EngineReport(
            engine = "Device · gemma-2b",
            prepareMs = 300L,
            runs = listOf(run1, run2)
        )

        val rows = report.rows()
        assertEquals(1, rows.size)
        val row = rows[0]
        assertEquals("Device · gemma-2b", row.engine)
        assertEquals("short", row.task)
        assertEquals(120L, row.ttftMedian)
        assertEquals(120L, row.ttftP90)
        assertEquals(22.0, row.tpsMedian!!, 0.01)
        assertEquals(520L, row.totalMedian)
        assertEquals(0, row.errors)
        assertEquals(2, row.runs)

        val csv = listOf(report).toCsv()
        assertTrue(csv.startsWith("engine,task,ttft_ms,total_ms,tokens_per_s,out_tokens,error,thermal"))
        assertTrue(csv.contains("Device · gemma-2b,short,100,500,20.0,10,,0"))
        assertTrue(csv.contains("Device · gemma-2b,short,120,520,22.0,11,,0"))
    }

    @Test
    fun testErrorReportingWithExceptions() {
        val runErr = RunResult(
            engine = "Cloud · gemini-3.5-flash-lite",
            task = "short",
            ttftMs = null,
            totalMs = 150L,
            tokensPerSecond = null,
            outTokens = 0,
            error = IOException::class.java.simpleName,
            thermal = 0
        )
        val report = EngineReport(
            engine = "Cloud · gemini-3.5-flash-lite",
            prepareMs = 0L,
            runs = listOf(runErr)
        )

        val rows = report.rows()
        assertEquals(1, rows.size)
        assertEquals(1, rows[0].errors)
        assertEquals("IOException", runErr.error)

        val csv = listOf(report).toCsv()
        assertTrue(csv.contains("Cloud · gemini-3.5-flash-lite,short,,150,,0,IOException,0"))
    }
}
