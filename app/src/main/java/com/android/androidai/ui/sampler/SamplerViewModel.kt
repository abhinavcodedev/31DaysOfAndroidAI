package com.android.androidai.ui.sampler

import androidx.lifecycle.ViewModel
import com.android.androidai.pick
import com.android.androidai.probabilities
import com.android.androidai.scores
import com.android.androidai.shortlist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SamplerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SamplerUiState())
    val uiState: StateFlow<SamplerUiState> = _uiState.asStateFlow()

    init {
        updateSamplerState(temperature = 1.0, topK = 6, topP = 1.0)
    }

    fun onTemperatureChanged(newTemp: Double) {
        val clampedTemp = newTemp.coerceIn(0.1, 2.0)
        updateSamplerState(temperature = clampedTemp, topK = _uiState.value.topK, topP = _uiState.value.topP)
    }

    fun onTopKChanged(newK: Int) {
        val clampedK = newK.coerceIn(1, 6)
        updateSamplerState(temperature = _uiState.value.temperature, topK = clampedK, topP = _uiState.value.topP)
    }

    fun onTopPChanged(newP: Double) {
        val clampedP = newP.coerceIn(0.1, 1.0)
        updateSamplerState(temperature = _uiState.value.temperature, topK = _uiState.value.topK, topP = clampedP)
    }

    fun pickTwentyWords() {
        val shortlisted = _uiState.value.shortlistedWords
        if (shortlisted.isEmpty()) return

        val counts = mutableMapOf<String, Int>()
        repeat(20) {
            val word = pick(shortlisted)
            counts[word] = (counts[word] ?: 0) + 1
        }
        _uiState.update { it.copy(pickedCounts = counts) }
    }

    private fun updateSamplerState(temperature: Double, topK: Int, topP: Double) {
        val probs = probabilities(scores, temperature)
        val shortlistWords = shortlist(probs, topK, topP)
        val shortlistedNames = shortlistWords.map { it.first }.toSet()

        _uiState.update {
            it.copy(
                temperature = temperature,
                topK = topK,
                topP = topP,
                allProbabilities = probs,
                shortlistedWords = shortlistWords,
                shortlistedWordNames = shortlistedNames,
                pickedCounts = emptyMap()
            )
        }
    }
}
