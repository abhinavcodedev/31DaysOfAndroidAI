package com.android.androidai.ui.ondevice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.LocalLlm
import com.android.androidai.LocalModelHelper
import com.android.androidai.ReplyStats
import com.android.androidai.sendMeasured
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ModelLoadState {
    data object NotLoaded : ModelLoadState
    data object Loading : ModelLoadState
    data class Loaded(val backend: String, val loadTimeMs: Long) : ModelLoadState
    data class MissingFile(val path: String, val adbCommand: String) : ModelLoadState
    data class Error(val message: String) : ModelLoadState
}

data class ChatMessageItem(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val stats: ReplyStats? = null
)

data class OnDeviceChatUiState(
    val modelState: ModelLoadState = ModelLoadState.NotLoaded,
    val messages: List<ChatMessageItem> = emptyList(),
    val inputText: String = "",
    val isStreaming: Boolean = false,
    val errorMessage: String? = null
)

class OnDeviceChatViewModel(app: Application) : AndroidViewModel(app) {
    private val llm = LocalLlm(app)
    private val _uiState = MutableStateFlow(OnDeviceChatUiState())
    val uiState: StateFlow<OnDeviceChatUiState> = _uiState.asStateFlow()

    private var streamingJob: Job? = null

    init {
        checkModelFile()
    }

    fun checkModelFile() {
        val modelFile = LocalModelHelper.getModelFile(getApplication())
        if (!modelFile.exists()) {
            val pkg = getApplication<Application>().packageName
            val adbCmd = "adb push gemma.litertlm /sdcard/Android/data/$pkg/files/"
            _uiState.update {
                it.copy(modelState = ModelLoadState.MissingFile(modelFile.absolutePath, adbCmd))
            }
        }
    }

    fun loadModel() {
        val modelFile = LocalModelHelper.getModelFile(getApplication())
        if (!modelFile.exists()) {
            checkModelFile()
            return
        }

        _uiState.update { it.copy(modelState = ModelLoadState.Loading, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val time = llm.load(modelFile)
                _uiState.update {
                    it.copy(modelState = ModelLoadState.Loaded(llm.backend, time))
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        modelState = ModelLoadState.Error(
                            e.localizedMessage ?: "Failed to load model on GPU or CPU"
                        )
                    )
                }
            }
        }
    }

    fun onInputTextChange(newText: String) {
        _uiState.update { it.copy(inputText = newText) }
    }

    fun sendMessage() {
        val text = uiState.value.inputText.trim()
        if (text.isEmpty() || uiState.value.isStreaming) return

        val userMsg = ChatMessageItem(isUser = true, text = text)
        val modelMsgId = UUID.randomUUID().toString()
        val emptyModelMsg = ChatMessageItem(id = modelMsgId, isUser = false, text = "")

        _uiState.update {
            it.copy(
                inputText = "",
                messages = it.messages + userMsg + emptyModelMsg,
                isStreaming = true,
                errorMessage = null
            )
        }

        streamingJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                var accumulatedText = ""
                val stats = llm.sendMeasured(text) { piece ->
                    accumulatedText += piece
                    val currentText = accumulatedText
                    _uiState.update { state ->
                        val updatedMessages = state.messages.map { msg ->
                            if (msg.id == modelMsgId) msg.copy(text = currentText) else msg
                        }
                        state.copy(messages = updatedMessages)
                    }
                }
                _uiState.update { state ->
                    val updatedMessages = state.messages.map { msg ->
                        if (msg.id == modelMsgId) msg.copy(stats = stats) else msg
                    }
                    state.copy(messages = updatedMessages, isStreaming = false)
                }
            } catch (e: Exception) {
                _uiState.update { state ->
                    val updatedMessages = state.messages.map { msg ->
                        if (msg.id == modelMsgId && msg.text.isEmpty()) {
                            msg.copy(text = "Error generating reply: ${e.localizedMessage ?: "Unknown error"}")
                        } else msg
                    }
                    state.copy(
                        messages = updatedMessages,
                        isStreaming = false,
                        errorMessage = "Error generating response"
                    )
                }
            }
        }
    }

    fun stopStreaming() {
        streamingJob?.cancel()
        streamingJob = null
        _uiState.update { it.copy(isStreaming = false) }
    }

    fun newChat() {
        stopStreaming()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                llm.newChat()
            } catch (_: Exception) {}
            _uiState.update { it.copy(messages = emptyList(), errorMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopStreaming()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                llm.close()
            } catch (_: Exception) {}
        }
    }
}
