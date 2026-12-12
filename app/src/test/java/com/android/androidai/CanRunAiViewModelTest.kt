package com.android.androidai

import com.android.androidai.ui.CanRunAiUiState
import com.android.androidai.ui.ModelFitItem
import org.junit.Assert.assertEquals
import org.junit.Test

class CanRunAiViewModelTest {

    @Test
    fun testUiStateDataClassDefaults() {
        val defaultState = CanRunAiUiState()
        assertEquals(null, defaultState.deviceFacts)
        assertEquals(null, defaultState.nanoStatus)
        assertEquals(true, defaultState.isCheckingNano)
        assertEquals(emptyList<ModelFitItem>(), defaultState.modelFitList)
        assertEquals(null, defaultState.biggestFittingModel)
    }

    @Test
    fun testModelFitItemHolder() {
        val model = catalogue[0]
        val item = ModelFitItem(model, Fit.FITS)
        assertEquals(model, item.model)
        assertEquals(Fit.FITS, item.fit)
    }
}
