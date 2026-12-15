package com.android.androidai.ui.bench

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.Bench
import com.android.androidai.LocalModelHelper
import com.android.androidai.bench
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class ModelBenchUiState(
    val availableFiles: List<File> = emptyList(),
    val selectedFileNames: Set<String> = emptySet(),
    val isBenchmarking: Boolean = false,
    val currentStatusText: String = "",
    val results: List<Bench> = emptyList(),
    val failedModels: List<String> = emptyList(),
    val summaryText: String? = null,
    val toastMessage: String? = null,
    val adbCommand: String = ""
)

class ModelBenchViewModel(app: Application) : AndroidViewModel(app) {
    private val _uiState = MutableStateFlow(ModelBenchUiState())
    val uiState: StateFlow<ModelBenchUiState> = _uiState.asStateFlow()

    init {
        refreshFiles()
    }

    fun refreshFiles() {
        val files = LocalModelHelper.getAvailableModels(getApplication())
        val pkg = getApplication<Application>().packageName
        val adbCmd = "adb push model-a.litertlm /sdcard/Android/data/$pkg/files/\n" +
            "adb push model-b.litertlm /sdcard/Android/data/$pkg/files/"
        _uiState.update { state ->
            state.copy(
                availableFiles = files,
                selectedFileNames = files.map { it.name }.toSet(),
                adbCommand = adbCmd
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

    fun runBenchmark() {
        val filesToBench = uiState.value.availableFiles.filter {
            uiState.value.selectedFileNames.contains(it.name)
        }
        if (filesToBench.isEmpty() || uiState.value.isBenchmarking) return

        _uiState.update {
            it.copy(
                isBenchmarking = true,
                currentStatusText = "Starting benchmark…",
                results = emptyList(),
                failedModels = emptyList(),
                summaryText = null
            )
        }

        viewModelScope.launch(Dispatchers.Default) {
            val completed = mutableListOf<Bench>()
            val failed = mutableListOf<String>()

            for (file in filesToBench) {
                try {
                    val benchResult = bench(
                        context = getApplication(),
                        file = file,
                        onProgress = { progressMsg ->
                            _uiState.update { it.copy(currentStatusText = progressMsg) }
                        }
                    )
                    completed.add(benchResult)
                } catch (e: Exception) {
                    failed.add("${file.name}: ${e.localizedMessage ?: "Failed to load/bench"}")
                }
            }

            val summary = computeSummary(completed)

            _uiState.update {
                it.copy(
                    isBenchmarking = false,
                    currentStatusText = "",
                    results = completed,
                    failedModels = failed,
                    summaryText = summary
                )
            }
        }
    }

    private fun computeSummary(results: List<Bench>): String? {
        if (results.size < 2) return null
        val sortedByFile = results.sortedBy { it.fileMb }
        val smallest = sortedByFile.first()
        val largest = sortedByFile.last()
        if (largest.fileMb <= 0) return null

        val pct = ((smallest.fileMb.toDouble() / largest.fileMb) * 100).toInt()
        return "Smaller model passes ${smallest.passed} of ${smallest.total} probes at $pct% of the size."
    }

    fun copyResultsToClipboard() {
        val results = uiState.value.results
        if (results.isEmpty()) return

        val sb = StringBuilder()
        sb.appendLine("Model Benchmarking Results:")
        sb.appendLine("----------------------------------------")
        results.forEach { b ->
            sb.appendLine("Model: ${b.name}")
            sb.appendLine("  Size: ${b.fileMb} MB")
            sb.appendLine("  Backend: ${b.backend}")
            sb.appendLine("  Load Time: ${b.loadMs} ms")
            sb.appendLine("  Peak RAM: ${b.ramMb} MB")
            sb.appendLine("  Probes Passed: ${b.passed}/${b.total}")
            sb.appendLine("  Speed: ${String.format(java.util.Locale.US, "%.1f", b.tokensPerSecond)} tok/s")
            sb.appendLine()
        }
        uiState.value.summaryText?.let {
            sb.appendLine("Summary: $it")
        }

        val clipboard = getApplication<Application>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Model Bench Results", sb.toString())
        clipboard.setPrimaryClip(clip)

        _uiState.update { it.copy(toastMessage = "Results copied to clipboard!") }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
