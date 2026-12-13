package com.android.androidai

import android.content.Context
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.DownloadCallback
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.summarization.Summarization
import com.google.mlkit.genai.summarization.SummarizerOptions
import com.google.mlkit.genai.summarization.SummarizerOptions.InputType
import com.google.mlkit.genai.summarization.SummarizerOptions.Language
import com.google.mlkit.genai.summarization.SummarizerOptions.OutputType
import com.google.mlkit.genai.summarization.SummarizationRequest
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.guava.await

class NanoSummarizer(context: Context) {
    private val client = Summarization.getClient(
        SummarizerOptions.builder(context)
            .setInputType(InputType.ARTICLE)
            .setOutputType(OutputType.THREE_BULLETS)
            .setLanguage(Language.ENGLISH)
            .build()
    )

    private val cloudModel = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-3.5-flash-lite")

    /** true when ready; false if this phone can't. */
    suspend fun ensureReady(
        onProgress: (Float) -> Unit,
    ): Boolean {
        when (client.checkFeatureStatus().await()) {
            FeatureStatus.AVAILABLE -> Unit
            FeatureStatus.DOWNLOADABLE,
            FeatureStatus.DOWNLOADING -> download(onProgress)
            else -> return false
        }
        client.prepareInferenceEngine().await()
        return true
    }

    private suspend fun download(onProgress: (Float) -> Unit) {
        var totalBytes = 1L
        val future = client.downloadFeature(object : DownloadCallback {
            override fun onDownloadStarted(p0: Long) {
                if (p0 > 0) totalBytes = p0
            }

            override fun onDownloadProgress(p0: Long) {
                onProgress(p0.toFloat() / totalBytes)
            }

            override fun onDownloadCompleted() {
                onProgress(1f)
            }

            override fun onDownloadFailed(p0: GenAiException) {
            }
        })
        future.await()
    }

    fun summarize(text: String): Flow<String> = callbackFlow {
        val request = SummarizationRequest.builder(text).build()
        val future = client.runInference(request) { piece ->
            trySend(piece)
        }
        future.addListener({
            try {
                future.get()
                close()
            } catch (e: Exception) {
                close(e.cause ?: e)
            }
        }, Runnable::run)
        awaitClose { future.cancel(true) }
    }

    fun summarizeInCloud(text: String): Flow<String> =
        cloudModel.generateContentStream(
            "Summarise this in up to three short bullets. " +
                "Start each bullet with \"* \". " +
                "Use only facts from the text.\n\n" + text
        ).map { it.text.orEmpty() }

    fun close() = client.close()
}
