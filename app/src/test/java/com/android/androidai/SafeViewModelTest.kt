package com.android.androidai

import com.android.androidai.ui.SafeViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class SafeViewModelTest {

    @Test
    fun testInitialStateIsIdle() {
        val viewModel = SafeViewModel()
        assertEquals(UiState.Idle, viewModel.state.value)
    }
}
