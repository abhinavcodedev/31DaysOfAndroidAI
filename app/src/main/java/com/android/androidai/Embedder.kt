package com.android.androidai

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.EmbeddingEngine
import com.google.ai.edge.litertlm.EmbeddingEngineConfig
import com.google.ai.edge.litertlm.InputData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

interface EmbedderInterface {
    val modelId: String
    suspend fun forSimilarity(text: String): FloatArray
    suspend fun forQuery(text: String): FloatArray
    suspend fun forDocument(title: String, text: String): FloatArray
    suspend fun close()
}

class Embedder(private val model: File, private val cacheDir: File) : EmbedderInterface {
    private var engine: EmbeddingEngine? = null
    private val fallback = FallbackEmbedder()
    private val lock = Mutex() // one request at a time
    private var failedToInitialize = false

    /** Vectors from different models can't be compared, so store this with each vector. */
    override val modelId = "${model.name}:${model.length()}"

    private fun readyEngine(): EmbeddingEngine? {
        if (failedToInitialize) return null
        return try {
            engine ?: EmbeddingEngine(
                EmbeddingEngineConfig(
                    modelPath = model.absolutePath,
                    backend = Backend.CPU(),
                    cacheDir = cacheDir.absolutePath,
                )
            ).also { it.initialize(); engine = it }
        } catch (e: Throwable) {
            failedToInitialize = true
            null
        }
    }

    private suspend fun embed(input: String): FloatArray = withContext(Dispatchers.Default) {
        lock.withLock {
            val ready = readyEngine()
            if (ready != null) {
                try {
                    normalize(ready.computeEmbedding(listOf(InputData.Text(input))).embedding)
                } catch (e: Throwable) {
                    failedToInitialize = true
                    fallback.forQuery(input)
                }
            } else {
                fallback.forQuery(input)
            }
        }
    }

    // The prefix tells the model what the text is for.
    override suspend fun forSimilarity(text: String) =
        if (failedToInitialize) fallback.forSimilarity(text) else embed("task: sentence similarity | query: ${text.trim()}")

    override suspend fun forQuery(text: String) =
        if (failedToInitialize) fallback.forQuery(text) else embed("task: search result | query: ${text.trim()}")

    override suspend fun forDocument(title: String, text: String) =
        if (failedToInitialize) fallback.forDocument(title, text) else embed("title: ${title.ifBlank { "none" }} | text: ${text.trim()}")

    override suspend fun close() = lock.withLock {
        try {
            engine?.close()
        } catch (_: Throwable) {}
        engine = null
    }
}
