package com.android.androidai.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.DeviceFacts
import com.android.androidai.Fit
import com.android.androidai.LocalModel
import com.android.androidai.NanoStatus
import com.android.androidai.catalogue
import com.android.androidai.checkNano
import com.android.androidai.fitOf
import com.android.androidai.readDeviceFacts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ModelFitItem(
    val model: LocalModel,
    val fit: Fit
)

data class CanRunAiUiState(
    val deviceFacts: DeviceFacts? = null,
    val nanoStatus: NanoStatus? = null,
    val isCheckingNano: Boolean = true,
    val modelFitList: List<ModelFitItem> = emptyList(),
    val biggestFittingModel: LocalModel? = null
)

class CanRunAiViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CanRunAiUiState())
    val uiState: StateFlow<CanRunAiUiState> = _uiState.asStateFlow()

    fun loadDiagnostics(context: Context) {
        viewModelScope.launch {
            val facts = withContext(Dispatchers.IO) {
                readDeviceFacts(context)
            }

            val modelFits = catalogue.map { model ->
                ModelFitItem(model, fitOf(model, facts))
            }

            val biggestFit = modelFits
                .filter { it.fit == Fit.FITS }
                .maxByOrNull { it.model.fileGb }
                ?.model

            _uiState.update {
                it.copy(
                    deviceFacts = facts,
                    modelFitList = modelFits,
                    biggestFittingModel = biggestFit
                )
            }

            val nano = withContext(Dispatchers.IO) {
                checkNano(context)
            }

            _uiState.update {
                it.copy(
                    nanoStatus = nano,
                    isCheckingNano = false
                )
            }
        }
    }
}
