package com.android.androidai

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.io.File

enum class Where {
    DEVICE, CLOUD
}

interface InferenceEngine {
    val name: String
    val where: Where
    suspend fun prepare()
    fun generate(prompt: String): Flow<String>
    suspend fun close()
}

class DeviceEngine(
    context: Context,
    private val file: File,
) : InferenceEngine {
    private val llm = LocalLlm(context)

    override val name: String
        get() = "Device · ${file.nameWithoutExtension} (${llm.backend})"

    override val where: Where = Where.DEVICE

    override suspend fun prepare() {
        if (llm.backend == "none" && file.exists()) {
            llm.load(file)
        }
    }

    override fun generate(prompt: String): Flow<String> = flow {
        if (llm.backend == "none") {
            prepare()
        } else {
            llm.newChat(GREEDY)
        }
        llm.send(prompt).collect { emit(it) }
    }

    override suspend fun close() {
        llm.close()
    }
}

class CloudEngine(
    private val modelName: String = "gemini-3.5-flash-lite",
) : InferenceEngine {
    private val model =
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    temperature = 0.1f
                    maxOutputTokens = 512
                },
            )
    override val name get() = "Cloud · $modelName"
    override val where = Where.CLOUD
    override suspend fun prepare() = Unit
    override fun generate(prompt: String): Flow<String> =
        model.generateContentStream(prompt)
            .map { it.text.orEmpty() }
    override suspend fun close() = Unit
}
