package com.android.androidai

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.concurrent.TimeUnit

data class ModelSpec(
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
    val fileName: String
)

val MODEL = ModelSpec(
    url = "https://huggingface.co/On-device/Gemma3-1B-IT-litert-lm/resolve/a80fead6e2330d45cc5fc2873780e424bd91579f/gemma3-1b-it-int4.litertlm",
    sha256 = "1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be",
    sizeBytes = 584_417_280L,
    fileName = LocalModelHelper.MODEL_FILE_NAME,
)

fun modelFile(context: Context): File =
    File(context.noBackupFilesDir, MODEL.fileName)

const val WORK = "model-download"

fun startModelDownload(
    context: Context, wifiOnly: Boolean,
    replace: Boolean = false,
) {
    val request =
        OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setInputData(
                workDataOf(
                    "wifi_only" to wifiOnly,
                    ModelDownloadWorker.KEY_URL to MODEL.url,
                    ModelDownloadWorker.KEY_SHA256 to MODEL.sha256,
                    ModelDownloadWorker.KEY_OUTPUT_FILENAME to MODEL.fileName
                )
            )
            .setConstraints(Constraints.Builder()
                .setRequiredNetworkType(
                    if (wifiOnly) NetworkType.UNMETERED
                    else NetworkType.CONNECTED)
                .setRequiresStorageNotLow(true)
                .build())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
    WorkManager.getInstance(context).enqueueUniqueWork(WORK,
        if (replace) ExistingWorkPolicy.REPLACE
        else ExistingWorkPolicy.KEEP, request)
}

sealed interface ModelState {
    data object NotDownloaded : ModelState
    data object Waiting : ModelState
    data class Downloading(val doneMb: Long, val totalMb: Long) : ModelState
    data object Checking : ModelState
    data object Ready : ModelState
    data class Failed(val reason: String) : ModelState
}

fun modelState(context: Context): Flow<ModelState> =
    WorkManager.getInstance(context)
        .getWorkInfosForUniqueWorkFlow(WORK).map { infos ->
            val info = infos.firstOrNull()
            when {
                modelFile(context).exists() -> ModelState.Ready
                info == null -> ModelState.NotDownloaded
                info.state == WorkInfo.State.ENQUEUED ||
                        info.state == WorkInfo.State.BLOCKED ->
                    ModelState.Waiting
                info.state == WorkInfo.State.RUNNING ->
                    if (info.progress.getString("stage") == "checking")
                        ModelState.Checking
                    else ModelState.Downloading(
                        info.progress.getLong("done", 0) / 1_000_000,
                        MODEL.sizeBytes / 1_000_000)
                info.state == WorkInfo.State.FAILED ->
                    ModelState.Failed(info.outputData
                        .getString("error") ?: "Unknown error")
                else -> ModelState.NotDownloaded // cancelled
            }
        }

object LocalModelHelper {
    const val MODEL_FILE_NAME = "gemma3-1b-it-int4.litertlm"

    fun getModelFile(context: Context): File {
        return modelFile(context)
    }

    fun isModelAvailable(context: Context): Boolean {
        return getModelFile(context).exists()
    }

    fun getAvailableModels(context: Context): List<File> {
        val files = mutableListOf<File>()
        context.getExternalFilesDir(null)?.listFiles { f -> f.extension == "litertlm" }?.let {
            files.addAll(it)
        }
        context.noBackupFilesDir?.listFiles { f -> f.extension == "litertlm" }?.let {
            files.addAll(it)
        }
        return files.distinctBy { it.absolutePath }.sortedBy { it.length() }
    }
}
