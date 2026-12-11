package com.android.androidai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.UiState
import com.android.androidai.safeModel
import com.android.androidai.toAiError
import com.android.androidai.withRetry
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SafeViewModel : ViewModel() {

    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun send(prompt: String) = viewModelScope.launch {
        _state.value = UiState.Loading
        _state.value = try {
            val text = withRetry {
                safeModel.generateContent(prompt)
                    .text.orEmpty()
            }
            UiState.Reply(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            UiState.Error(e.toAiError().message)
        }
    }
}
