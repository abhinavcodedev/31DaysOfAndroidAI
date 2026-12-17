package com.android.androidai.ui.router

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.AiRequest
import com.android.androidai.CloudEngine
import com.android.androidai.CloudPolicy
import com.android.androidai.Decision
import com.android.androidai.DeviceEngine
import com.android.androidai.Event
import com.android.androidai.InferenceEngine
import com.android.androidai.Kind
import com.android.androidai.LocalModelHelper
import com.android.androidai.ModelState
import com.android.androidai.RoutingRules
import com.android.androidai.Where
import com.android.androidai.answer
import com.android.androidai.data.RouterSettingsRepository
import com.android.androidai.modelFile
import com.android.androidai.modelState
import com.android.androidai.readConditions
import com.android.androidai.startModelDownload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HybridRouterUiState(
    val selectedKind: Kind = Kind.SHORT,
    val inputText: String = "",
    val isPrivate: Boolean = false,
    val cloudPolicy: CloudPolicy = CloudPolicy.WIFI_ONLY,
    val modelState: ModelState = ModelState.NotDownloaded,
    val deviceReady: Boolean = false,
    val isGenerating: Boolean = false,
    val sourceLabel: String? = null,
    val sourceWhere: Where? = null,
    val responseText: String = "",
    val blockedReason: String? = null,
    val decisions: List<Decision> = emptyList()
)

class HybridRouterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RouterSettingsRepository(application)
    private val _uiState = MutableStateFlow(HybridRouterUiState())
    val uiState: StateFlow<HybridRouterUiState> = _uiState.asStateFlow()

    private var deviceEngine: DeviceEngine? = null
    private val cloudEngine: InferenceEngine = CloudEngine()
    private var isDeviceEnginePrepared = false
    private var generateJob: Job? = null

    private val activityLifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
        override fun onActivityStarted(activity: Activity) {}
        override fun onActivityResumed(activity: Activity) {}
        override fun onActivityPaused(activity: Activity) {}
        override fun onActivityStopped(activity: Activity) {
            // Close DeviceEngine when app / activity goes to background
            closeDeviceEngine()
        }
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
        override fun onActivityDestroyed(activity: Activity) {}
    }

    init {
        getApplication<Application>().registerActivityLifecycleCallbacks(activityLifecycleCallbacks)

        // Collect CloudPolicy from DataStore
        viewModelScope.launch {
            repository.cloudPolicyFlow.collect { policy ->
                _uiState.update { it.copy(cloudPolicy = policy) }
            }
        }

        // Collect ModelState from WorkManager & File existence
        viewModelScope.launch {
            modelState(getApplication()).collectLatest { state ->
                val isReady = state is ModelState.Ready || LocalModelHelper.isModelAvailable(getApplication())
                _uiState.update {
                    it.copy(
                        modelState = if (isReady) ModelState.Ready else state,
                        deviceReady = isReady
                    )
                }
                if (isReady && !isDeviceEnginePrepared) {
                    prepareDeviceEngine()
                }
            }
        }
    }

    private fun prepareDeviceEngine() {
        val file = modelFile(getApplication())
        if (!file.exists()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (deviceEngine == null) {
                    deviceEngine = DeviceEngine(getApplication(), file)
                }
                deviceEngine?.prepare()
                isDeviceEnginePrepared = true
            } catch (_: Exception) {
                isDeviceEnginePrepared = false
            }
        }
    }

    private fun closeDeviceEngine() {
        val engine = deviceEngine
        deviceEngine = null
        isDeviceEnginePrepared = false
        if (engine != null) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    engine.close()
                } catch (_: Exception) {}
            }
        }
    }

    fun onKindSelected(kind: Kind) {
        _uiState.update { it.copy(selectedKind = kind) }
    }

    fun onInputTextChanged(text: String) {
        _uiState.update { it.copy(inputText = text, blockedReason = null) }
    }

    fun onPrivateToggled(isPrivate: Boolean) {
        _uiState.update { it.copy(isPrivate = isPrivate) }
    }

    fun setCloudPolicy(policy: CloudPolicy) {
        viewModelScope.launch {
            repository.updateCloudPolicy(policy)
        }
    }

    fun triggerModelDownload() {
        val wifiOnly = uiState.value.cloudPolicy == CloudPolicy.WIFI_ONLY
        startModelDownload(getApplication(), wifiOnly = wifiOnly, replace = true)
    }

    fun sendPrompt() {
        val currentState = uiState.value
        if (currentState.inputText.isBlank() || currentState.isGenerating) return

        generateJob?.cancel()

        // Read conditions fresh on send
        val freshConditions = readConditions(
            context = getApplication(),
            deviceReady = currentState.deviceReady,
            policy = currentState.cloudPolicy
        )

        val request = AiRequest(
            kind = currentState.selectedKind,
            prompt = currentState.inputText,
            private = currentState.isPrivate
        )

        val devEngine = deviceEngine ?: DeviceEngine(getApplication(), modelFile(getApplication())).also {
            deviceEngine = it
        }

        _uiState.update {
            it.copy(
                isGenerating = true,
                sourceLabel = null,
                sourceWhere = null,
                responseText = "",
                blockedReason = null
            )
        }

        generateJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                devEngine.prepare()
                answer(
                    req = request,
                    c = freshConditions,
                    rules = RoutingRules(),
                    device = devEngine,
                    cloud = cloudEngine,
                    onDecision = { decision ->
                        addDecision(decision)
                    }
                ).collect { event ->
                    when (event) {
                        is Event.Source -> {
                            val where = if (event.label.startsWith("On this phone")) Where.DEVICE else Where.CLOUD
                            _uiState.update {
                                it.copy(
                                    sourceLabel = event.label,
                                    sourceWhere = where
                                )
                            }
                        }
                        is Event.Piece -> {
                            _uiState.update { state ->
                                state.copy(responseText = state.responseText + event.text)
                            }
                        }
                        is Event.Reset -> {
                            _uiState.update { state ->
                                state.copy(responseText = "")
                            }
                        }
                        is Event.Blocked -> {
                            _uiState.update { state ->
                                state.copy(
                                    blockedReason = event.why,
                                    isGenerating = false
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is kotlin.coroutines.cancellation.CancellationException) throw e
                _uiState.update { state ->
                    state.copy(
                        blockedReason = e.localizedMessage ?: "Generation failed",
                        isGenerating = false
                    )
                }
            } finally {
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    private fun addDecision(decision: Decision) {
        _uiState.update { state ->
            val updated = (state.decisions + decision).takeLast(50)
            state.copy(decisions = updated)
        }
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().unregisterActivityLifecycleCallbacks(activityLifecycleCallbacks)
        closeDeviceEngine()
    }
}
