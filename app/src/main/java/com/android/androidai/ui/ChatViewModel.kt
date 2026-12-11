package com.android.androidai.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.android.androidai.Style
import com.android.androidai.data.model.ChatMessage
import com.android.androidai.data.model.ChatUiState
import com.android.androidai.data.repository.ChatRepositoryImpl
import com.android.androidai.domain.usecase.ParseRoastUseCase
import com.android.androidai.domain.usecase.SendPromptUseCase
import com.android.androidai.toAiError
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatViewModel(
    private val sendPromptUseCase: SendPromptUseCase = SendPromptUseCase(ChatRepositoryImpl()),
    private val parseRoastUseCase: ParseRoastUseCase = ParseRoastUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var streamJob: kotlinx.coroutines.Job? = null

    fun onChatModeSelected(mode: com.android.androidai.data.model.ChatMode) {
        _uiState.update { it.copy(chatMode = mode, error = null) }
    }

    fun onPromptChanged(newPrompt: String) {
        _uiState.update { currentState ->
            when (currentState.chatMode) {
                com.android.androidai.data.model.ChatMode.NORMAL -> currentState.copy(normalPrompt = newPrompt)
                com.android.androidai.data.model.ChatMode.ROAST -> currentState.copy(roastPrompt = newPrompt)
            }
        }
    }

    fun onStyleSelected(style: Style) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun loadVictimCode() {
        val victimCode = """
            fun loadUsers() {
                Thread.sleep(5000) // wait for the API
                textView.text = users!!.toString()
            }
        """.trimIndent()
        _uiState.update { it.copy(roastPrompt = victimCode) }
    }

    fun clearNormalChat() {
        _uiState.update { it.copy(normalMessages = emptyList(), error = null) }
    }

    fun retry() {
        val mode = _uiState.value.chatMode
        val isNormal = mode == com.android.androidai.data.model.ChatMode.NORMAL
        val currentMessages = if (isNormal) _uiState.value.normalMessages else _uiState.value.roastMessages

        val lastUserMsg = currentMessages.lastOrNull { it.isUser } ?: return

        _uiState.update { state ->
            val cleaned = currentMessages.filterNot { !it.isUser && it.text.isEmpty() }
            val withoutLastUser = cleaned.filterNot { it.id == lastUserMsg.id }
            if (isNormal) {
                state.copy(normalMessages = withoutLastUser, normalPrompt = lastUserMsg.text, error = null)
            } else {
                state.copy(roastMessages = withoutLastUser, roastPrompt = lastUserMsg.text, error = null)
            }
        }

        sendPrompt()
    }

    fun cancelStreaming() {
        streamJob?.cancel()
        _uiState.update { currentState ->
            val isNormal = currentState.chatMode == com.android.androidai.data.model.ChatMode.NORMAL
            val targetMessages = if (isNormal) currentState.normalMessages else currentState.roastMessages
            val updatedMessages = targetMessages.map { msg ->
                if (!msg.isUser && msg.text.isEmpty()) {
                    msg.copy(text = "[Request cancelled]")
                } else {
                    msg
                }
            }
            if (isNormal) {
                currentState.copy(normalMessages = updatedMessages, isLoading = false)
            } else {
                currentState.copy(roastMessages = updatedMessages, isLoading = false)
            }
        }
    }

    fun sendPrompt() {
        val mode = _uiState.value.chatMode
        val isNormal = mode == com.android.androidai.data.model.ChatMode.NORMAL
        val currentPrompt = _uiState.value.currentPrompt.trim()
        val currentStyle = if (isNormal) Style.PLAIN else _uiState.value.selectedStyle
        if (currentPrompt.isEmpty() || _uiState.value.isLoading) return

        val userMessage = ChatMessage(
            text = currentPrompt,
            isUser = true
        )

        val aiMessageId = UUID.randomUUID().toString()
        val initialAiMessage = ChatMessage(
            id = aiMessageId,
            text = "",
            isUser = false
        )

        _uiState.update { currentState ->
            if (isNormal) {
                currentState.copy(
                    normalPrompt = "",
                    normalMessages = currentState.normalMessages + userMessage + initialAiMessage,
                    isLoading = true,
                    error = null
                )
            } else {
                currentState.copy(
                    roastPrompt = "",
                    roastMessages = currentState.roastMessages + userMessage + initialAiMessage,
                    isLoading = true,
                    error = null
                )
            }
        }

        streamJob = viewModelScope.launch {
            val tokenCount = sendPromptUseCase.countTokens(currentPrompt)
            _uiState.update { currentState ->
                val updateList = fun(list: List<ChatMessage>) = list.map { msg ->
                    if (msg.id == aiMessageId) msg.copy(tokenCount = tokenCount) else msg
                }
                if (isNormal) {
                    currentState.copy(normalMessages = updateList(currentState.normalMessages))
                } else {
                    currentState.copy(roastMessages = updateList(currentState.roastMessages))
                }
            }

            val start = kotlin.time.TimeSource.Monotonic.markNow()
            var ttftDuration: kotlin.time.Duration? = null

            try {
                sendPromptUseCase.stream(currentPrompt, currentStyle)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.e("GeminiStream", "Streaming error", e)
                        val aiError = e.toAiError()
                        _uiState.update { currentState ->
                            currentState.copy(error = aiError.message)
                        }
                    }
                    .collect { chunkText ->
                        if (ttftDuration == null) {
                            val elapsed = start.elapsedNow()
                            ttftDuration = elapsed
                            Log.d("GeminiStream", "TTFT: ${elapsed.inWholeMilliseconds} ms")
                        }
                        Log.d("GeminiStream", "Chunk received: $chunkText")
                        _uiState.update { currentState ->
                            val updateList = fun(list: List<ChatMessage>) = list.map { msg ->
                                if (msg.id == aiMessageId) {
                                    val updatedText = msg.text + chunkText
                                    msg.copy(
                                        text = updatedText,
                                        ttftMs = ttftDuration?.inWholeMilliseconds,
                                        parsedRoast = if (!isNormal) parseRoastUseCase(updatedText) else null
                                    )
                                } else {
                                    msg
                                }
                            }
                            if (isNormal) {
                                currentState.copy(normalMessages = updateList(currentState.normalMessages))
                            } else {
                                currentState.copy(roastMessages = updateList(currentState.roastMessages))
                            }
                        }
                    }

                val totalDuration = start.elapsedNow()
                Log.d("GeminiStream", "Total time: ${totalDuration.inWholeMilliseconds} ms")
                _uiState.update { currentState ->
                    val updateList = fun(list: List<ChatMessage>) = list.map { msg ->
                        if (msg.id == aiMessageId) {
                            msg.copy(totalTimeMs = totalDuration.inWholeMilliseconds)
                        } else {
                            msg
                        }
                    }
                    if (isNormal) {
                        currentState.copy(normalMessages = updateList(currentState.normalMessages))
                    } else {
                        currentState.copy(roastMessages = updateList(currentState.roastMessages))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val aiError = e.toAiError()
                _uiState.update { currentState ->
                    currentState.copy(error = aiError.message)
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    companion object {
        fun Factory(
            sendPromptUseCase: SendPromptUseCase = SendPromptUseCase(ChatRepositoryImpl()),
            parseRoastUseCase: ParseRoastUseCase = ParseRoastUseCase()
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ChatViewModel(sendPromptUseCase, parseRoastUseCase) as T
            }
        }
    }
}
