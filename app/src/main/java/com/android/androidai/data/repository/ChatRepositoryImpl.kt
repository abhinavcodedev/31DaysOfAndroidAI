package com.android.androidai.data.repository

import com.android.androidai.Style
import com.android.androidai.modelFor
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class ChatRepositoryImpl : ChatRepository {

    private val defaultModel by lazy {
        Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-3.5-flash-lite")
    }

    override fun sendPromptStream(prompt: String, style: Style): Flow<String> = flow {
        val model = modelFor(style)
        model.generateContentStream(prompt).collect { response ->
            response.text?.let { chunkText ->
                emit(chunkText)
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
