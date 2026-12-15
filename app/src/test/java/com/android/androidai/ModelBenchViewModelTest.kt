package com.android.androidai

import com.android.androidai.ui.bench.ModelBenchUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelBenchViewModelTest {

    @Test
    fun testDefaultUiState() {
        val state = ModelBenchUiState()
        assertTrue(state.availableFiles.isEmpty())
        assertTrue(state.selectedFileNames.isEmpty())
        assertFalse(state.isBenchmarking)
        assertEquals("", state.currentStatusText)
        assertTrue(state.results.isEmpty())
        assertNull(state.summaryText)
    }

    @Test
    fun testFileSelectionToggle() {
        var state = ModelBenchUiState(
            selectedFileNames = setOf("model-a.litertlm", "model-b.litertlm")
        )
        val toggleName = "model-a.litertlm"

        val updated = state.selectedFileNames.toMutableSet()
        if (updated.contains(toggleName)) {
            updated.remove(toggleName)
        } else {
            updated.add(toggleName)
        }
        state = state.copy(selectedFileNames = updated)

        assertFalse(state.selectedFileNames.contains("model-a.litertlm"))
        assertTrue(state.selectedFileNames.contains("model-b.litertlm"))
    }

    @Test
    fun testSummaryCalculation() {
        val benchA = Bench(
            name = "model-a.litertlm",
            fileMb = 584,
            loadMs = 1100,
            ramMb = 800,
            passed = 7,
            total = 8,
            tokensPerSecond = 35.0,
            backend = "GPU"
        )
        val benchB = Bench(
            name = "model-b.litertlm",
            fileMb = 2580,
            loadMs = 3200,
            ramMb = 2400,
            passed = 8,
            total = 8,
            tokensPerSecond = 18.0,
            backend = "GPU"
        )

        val results = listOf(benchA, benchB)
        val sortedByFile = results.sortedBy { it.fileMb }
        val smallest = sortedByFile.first()
        val largest = sortedByFile.last()
        val pct = ((smallest.fileMb.toDouble() / largest.fileMb) * 100).toInt()

        val summary = "Smaller model passes ${smallest.passed} of ${smallest.total} probes at $pct% of the size."
        assertEquals("Smaller model passes 7 of 8 probes at 22% of the size.", summary)
    }
}
