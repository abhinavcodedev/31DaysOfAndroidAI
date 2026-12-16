package com.android.androidai.ui.ondevice

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.android.androidai.LocalLlm
import com.android.androidai.LocalModelHelper
import com.android.androidai.ModelState
import com.android.androidai.ReplyStats
import com.android.androidai.WORK
import com.android.androidai.modelState
import com.android.androidai.sendMeasured
import com.android.androidai.startModelDownload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ModelLoadState {
    data object NotLoaded : ModelLoadState
    data object Loading : ModelLoadState
    data class Loaded(val backend: String, val loadTimeMs: Long) : ModelLoadState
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
    private val connectivityManager = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _wifiOnly = MutableStateFlow(false)
    val wifiOnly: StateFlow<Boolean> = _wifiOnly.asStateFlow()

    val modelState: StateFlow<ModelState> = modelState(app)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ModelState.NotDownloaded
        )

    private val _isWifiConnected = MutableStateFlow(checkInitialWifiConnection())
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            updateWifiStatus(network)
        }
        override fun onLost(network: Network) {
            _isWifiConnected.value = checkInitialWifiConnection()
        }
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            updateWifiStatus(network)
        }
    }

    private val _uiState = MutableStateFlow(OnDeviceChatUiState())
    val uiState: StateFlow<OnDeviceChatUiState> = _uiState.asStateFlow()

    private var streamingJob: Job? = null

    init {
        registerNetworkCallback()
    }

    private fun checkInitialWifiConnection(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun updateWifiStatus(network: Network) {
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        _isWifiConnected.value = isWifi
    }

    private fun registerNetworkCallback() {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        try {
            connectivityManager.registerNetworkCallback(request, networkCallback)
        } catch (_: Exception) {}
    }

    fun setWifiOnly(enabled: Boolean) {
        _wifiOnly.value = enabled
        val currentState = modelState.value
        if (currentState is ModelState.Downloading || currentState is ModelState.Waiting) {
            startModelDownload(getApplication(), enabled, replace = true)
        }
    }

    fun startDownload() {
        startModelDownload(getApplication(), _wifiOnly.value, replace = true)
    }

    fun cancelDownload() {
        WorkManager.getInstance(getApplication()).cancelUniqueWork(WORK)
    }

    fun loadModel() {
        val modelFile = LocalModelHelper.getModelFile(getApplication())
        if (!modelFile.exists()) return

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
                val stats = llm.sendMeasured(text) { piece : String ->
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
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {}
        CoroutineScope(Dispatchers.IO).launch {
            try {
                llm.close()
            } catch (_: Exception) {}
        }
    }
}
