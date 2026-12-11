package com.android.androidai.data.repository

import com.android.androidai.Style
import com.android.androidai.checkOnline
import com.android.androidai.modelFor
import com.android.androidai.toAiError
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.RequestOptions
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class ChatRepositoryImpl : ChatRepository {

    private val defaultModel by lazy {
        Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel(
            modelName = "gemini-3.5-flash-lite",
            requestOptions = RequestOptions(timeoutInMillis = 30_000)
        )
    }

    override fun sendPromptStream(prompt: String, style: Style): Flow<String> = flow {
        checkOnline()
        val model = modelFor(style)
        var textReceived = false
        var wait = 1000L

        for (attempt in 1..3) {
            try {
                model.generateContentStream(prompt).collect { response ->
                    response.text?.let { chunkText ->
                        if (chunkText.isNotEmpty()) {
                            textReceived = true
                            emit(chunkText)
                        }
                    }
                }
                break
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                if (textReceived || !e.toAiError().retry || attempt == 3) {
                    throw e
                }
                delay((wait + Random.nextLong(250)).milliseconds)
                wait *= 2
                checkOnline()
            }
        }
    }

    override suspend fun countTokens(prompt: String): Int {
        return try {
            defaultModel.countTokens(prompt).totalTokens
        } catch (e: Exception) {
            0
        }
    }
}
