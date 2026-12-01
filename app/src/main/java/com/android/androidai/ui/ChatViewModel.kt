package com.android.androidai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.android.androidai.data.model.ChatMessage
import com.android.androidai.data.model.ChatResult
import com.android.androidai.data.model.ChatUiState
import com.android.androidai.data.repository.ChatRepositoryImpl
import com.android.androidai.domain.usecase.SendPromptUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatViewModel(
    private val sendPromptUseCase: SendPromptUseCase = SendPromptUseCase(ChatRepositoryImpl())
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    fun onPromptChanged(newPrompt: String) {
        _uiState.update { it.copy(prompt = newPrompt) }
    }

    fun sendPrompt() {
        val currentPrompt = _uiState.value.prompt.trim()
        if (currentPrompt.isEmpty()) return

        val userMessage = ChatMessage(
            text = currentPrompt,
            isUser = true
        )

        _uiState.update { currentState ->
            currentState.copy(
                prompt = "",
                messages = currentState.messages + userMessage,
                isLoading = true,
                error = null
            )
        }

        viewModelScope.launch {
            when (val result = sendPromptUseCase(currentPrompt)) {
                is ChatResult.Success -> {
                    val aiMessage = ChatMessage(
                        text = result.reply,
                        isUser = false,
                        tokenCount = result.tokenCount
                    )
                    _uiState.update { currentState ->
                        currentState.copy(
                            isLoading = false,
                            messages = currentState.messages + aiMessage,
                            error = null
                        )
                    }
                }
                is ChatResult.Error -> {
                    _uiState.update { currentState ->
                        currentState.copy(
                            isLoading = false,
                            error = result.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun Factory(
            sendPromptUseCase: SendPromptUseCase = SendPromptUseCase(ChatRepositoryImpl())
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ChatViewModel(sendPromptUseCase) as T
            }
        }
    }
}
