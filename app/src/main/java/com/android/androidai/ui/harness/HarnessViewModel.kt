package com.android.androidai.ui.harness

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.CloudEngine
import com.android.androidai.DeviceEngine
import com.android.androidai.EngineReport
import com.android.androidai.InferenceEngine
import com.android.androidai.LocalModelHelper
import com.android.androidai.runHarness
import com.android.androidai.toCsv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class HarnessUiState(
    val availableModelFiles: List<File> = emptyList(),
    val selectedFileNames: Set<String> = emptySet(),
    val includeCloud: Boolean = true,
    val runsPerTask: Int = 5,
    val isRunning: Boolean = false,
    val currentStepText: String = "",
    val reports: List<EngineReport> = emptyList(),
    val toastMessage: String? = null
)

class HarnessViewModel(app: Application) : AndroidViewModel(app) {
    private val _uiState = MutableStateFlow(HarnessUiState())
    val uiState: StateFlow<HarnessUiState> = _uiState.asStateFlow()

    private var harnessJob: Job? = null

    init {
        refreshFiles()
    }

    fun refreshFiles() {
        val files = LocalModelHelper.getAvailableModels(getApplication())
        _uiState.update { state ->
            state.copy(
                availableModelFiles = files,
                selectedFileNames = files.map { it.name }.toSet()
            )
        }
    }

    fun toggleFileSelection(fileName: String) {
        _uiState.update { state ->
            val updated = state.selectedFileNames.toMutableSet()
            if (updated.contains(fileName)) {
                updated.remove(fileName)
            } else {
                updated.add(fileName)
            }
            state.copy(selectedFileNames = updated)
        }
    }

    fun toggleCloudSelection() {
        _uiState.update { it.copy(includeCloud = !it.includeCloud) }
    }

    fun setRunsPerTask(runs: Int) {
        val clamped = runs.coerceIn(3, 10)
        _uiState.update { it.copy(runsPerTask = clamped) }
    }

    fun startHarness() {
        if (uiState.value.isRunning) return

        val selectedFiles = uiState.value.availableModelFiles.filter {
            uiState.value.selectedFileNames.contains(it.name)
        }
        val includeCloud = uiState.value.includeCloud
        if (selectedFiles.isEmpty() && !includeCloud) return

        val engines = mutableListOf<InferenceEngine>()
        selectedFiles.forEach { file ->
            engines.add(DeviceEngine(getApplication(), file))
        }
        if (includeCloud) {
            engines.add(CloudEngine())
        }

        _uiState.update {
            it.copy(
                isRunning = true,
                currentStepText = "Preparing engines…",
                reports = emptyList()
            )
        }

        harnessJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                val reports = runHarness(
                    context = getApplication(),
                    engines = engines,
                    runs = uiState.value.runsPerTask,
                    onProgress = { step ->
                        _uiState.update { it.copy(currentStepText = step) }
                    }
                )
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        currentStepText = "",
                        reports = reports
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        currentStepText = "",
                        toastMessage = e.localizedMessage ?: "Harness execution stopped"
                    )
                }
            }
        }
    }

    fun stopHarness() {
        harnessJob?.cancel()
        harnessJob = null
        _uiState.update {
            it.copy(
                isRunning = false,
                currentStepText = "Stopped"
            )
        }
    }

    fun copyCsvToClipboard() {
        val reports = uiState.value.reports
        if (reports.isEmpty()) return

        val csvText = reports.toCsv()
        val clipboard = getApplication<Application>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Harness Results CSV", csvText)
        clipboard.setPrimaryClip(clip)

        _uiState.update { it.copy(toastMessage = "CSV copied to clipboard!") }
    }

    fun shareCsv() {
        val reports = uiState.value.reports
        if (reports.isEmpty()) return

        val csvText = reports.toCsv()
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, csvText)
            type = "text/plain"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserIntent = Intent.createChooser(sendIntent, "Share Harness CSV").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        getApplication<Application>().startActivity(chooserIntent)
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
