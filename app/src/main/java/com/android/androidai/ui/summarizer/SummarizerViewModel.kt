package com.android.androidai.ui.summarizer

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.Event
import com.android.androidai.NanoSummarizer
import com.android.androidai.Route
import com.android.androidai.chooseRoute
import com.android.androidai.summarizeWithFallback
import com.android.androidai.toAiError
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SummarizerUiState(
    val nanoReady: Boolean = false,
    val isCheckingNano: Boolean = true,
    val downloadProgress: Float? = null,
    val statusLabel: String = "Checking Gemini Nano status...",
    val inputText: String = "",
    val cloudAllowed: Boolean = true,
    val isSummarizing: Boolean = false,
    val sourceLabel: String? = null,
    val summaryText: String = "",
    val firstWordMs: Long? = null,
    val doneMs: Long? = null,
    val errorMessage: String? = null
)

class SummarizerViewModel(application: Application) : AndroidViewModel(application) {
    private val nano = NanoSummarizer(application.applicationContext)
    private var summarizeJob: Job? = null

    private val _uiState = MutableStateFlow(SummarizerUiState())
    val uiState: StateFlow<SummarizerUiState> = _uiState.asStateFlow()

    init {
        checkNanoStatus()
    }

    private fun checkNanoStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingNano = true) }
            val isReady = withContext(Dispatchers.IO) {
                try {
                    nano.ensureReady { progress ->
                        _uiState.update { state ->
                            state.copy(
                                downloadProgress = progress,
                                statusLabel = "Downloading Gemini Nano… ${(progress * 100).toInt()}%"
                            )
                        }
                    }
                } catch (e: Exception) {
                    false
                }
            }

            _uiState.update { state ->
                state.copy(
                    nanoReady = isReady,
                    isCheckingNano = false,
                    downloadProgress = if (isReady) null else state.downloadProgress,
                    statusLabel = if (isReady) "Gemini Nano ready" else "No Gemini Nano on this phone"
                )
            }
        }
    }

    fun onInputTextChanged(text: String) {
        _uiState.update { it.copy(inputText = text, errorMessage = null) }
    }

    fun onCloudAllowedChanged(allowed: Boolean) {
        _uiState.update { it.copy(cloudAllowed = allowed) }
    }

    fun summarize() {
        val currentState = _uiState.value
        val route = chooseRoute(
            text = currentState.inputText,
            nanoReady = currentState.nanoReady,
            cloudAllowed = currentState.cloudAllowed
        )

        when (route) {
            is Route.Blocked -> {
                _uiState.update {
                    it.copy(
                        errorMessage = route.why,
                        sourceLabel = null,
                        summaryText = "",
                        firstWordMs = null,
                        doneMs = null,
                        isSummarizing = false
                    )
                }
                return
            }
            is Route.Device -> {
                startSummarization(isCloudRoute = false, cloudReason = null)
            }
            is Route.Cloud -> {
                startSummarization(isCloudRoute = true, cloudReason = route.why)
            }
        }
    }

    private fun startSummarization(isCloudRoute: Boolean, cloudReason: String?) {
        summarizeJob?.cancel()
        val text = _uiState.value.inputText
        val cloudAllowed = _uiState.value.cloudAllowed
        val startTime = SystemClock.elapsedRealtime()

        _uiState.update {
            it.copy(
                isSummarizing = true,
                errorMessage = null,
                summaryText = "",
                sourceLabel = if (isCloudRoute) "Cloud · $cloudReason" else null,
                firstWordMs = null,
                doneMs = null
            )
        }

        summarizeJob = viewModelScope.launch {
            try {
                if (isCloudRoute) {
                    nano.summarizeInCloud(text).catch { e ->
                        if (e is CancellationException) throw e
                        val msg = e.toAiError().message
                        _uiState.update {
                            it.copy(
                                errorMessage = msg,
                                isSummarizing = false
                            )
                        }
                    }.collect { piece ->
                        val now = SystemClock.elapsedRealtime()
                        _uiState.update { state ->
                            val firstWord = state.firstWordMs ?: (now - startTime)
                            state.copy(
                                summaryText = state.summaryText + piece,
                                firstWordMs = firstWord
                            )
                        }
                    }
                } else {
                    summarizeWithFallback(text, nano, cloudAllowed).catch { e ->
                        if (e is CancellationException) throw e
                        val msg = e.toAiError().message
                        _uiState.update {
                            it.copy(
                                errorMessage = msg,
                                isSummarizing = false
                            )
                        }
                    }.collect { event ->
                        val now = SystemClock.elapsedRealtime()
                        when (event) {
                            is Event.Source -> {
                                _uiState.update { it.copy(sourceLabel = event.label) }
                            }
                            is Event.Piece -> {
                                _uiState.update { state ->
                                    val firstWord = state.firstWordMs ?: (now - startTime)
                                    state.copy(
                                        summaryText = state.summaryText + event.text,
                                        firstWordMs = firstWord
                                    )
                                }
                            }
                            is Event.Reset -> {
                                _uiState.update {
                                    it.copy(
                                        summaryText = "",
                                        firstWordMs = null
                                    )
                                }
                            }
                            is Event.Blocked -> {
                                _uiState.update {
                                    it.copy(
                                        errorMessage = event.why,
                                        isSummarizing = false
                                    )
                                }
                            }
                        }
                    }
                }

                val totalTime = SystemClock.elapsedRealtime() - startTime
                _uiState.update {
                    it.copy(
                        isSummarizing = false,
                        doneMs = totalTime
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) return@launch
                val msg = e.toAiError().message
                _uiState.update {
                    it.copy(
                        errorMessage = msg,
                        isSummarizing = false
                    )
                }
            }
        }
    }

    fun cancelSummarizing() {
        summarizeJob?.cancel()
        _uiState.update { it.copy(isSummarizing = false, errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        nano.close()
    }
}
