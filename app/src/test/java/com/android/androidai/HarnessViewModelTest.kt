package com.android.androidai

import com.android.androidai.ui.harness.HarnessUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HarnessViewModelTest {

    @Test
    fun testInitialHarnessUiState() {
        val state = HarnessUiState()
        assertTrue(state.availableModelFiles.isEmpty())
        assertTrue(state.selectedFileNames.isEmpty())
        assertTrue(state.includeCloud)
        assertEquals(5, state.runsPerTask)
        assertFalse(state.isRunning)
        assertEquals("", state.currentStepText)
        assertTrue(state.reports.isEmpty())
    }

    @Test
    fun testStateCopyWithClampedRuns() {
        val state = HarnessUiState()
        val updated3 = state.copy(runsPerTask = 3.coerceIn(3, 10))
        assertEquals(3, updated3.runsPerTask)

        val updated10 = state.copy(runsPerTask = 12.coerceIn(3, 10))
        assertEquals(10, updated10.runsPerTask)
    }
}
