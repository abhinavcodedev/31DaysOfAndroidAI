package com.android.androidai.data.repository

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class ChatRepositoryImpl : ChatRepository {

    private val model by lazy {
        Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-3.5-flash-lite")
    }

    private val chatSession by lazy {
        model.startChat()
    }

    override fun sendPromptStream(prompt: String): Flow<String> = flow {
        chatSession.sendMessageStream(prompt).collect { response ->
            response.text?.let { chunkText ->
                emit(chunkText)
            }
        }
    }

    override suspend fun countTokens(prompt: String): Int {
        return try {
            model.countTokens(prompt).totalTokens
        } catch (e: Exception) {
            0
        }
    }

    private fun sanitizeErrorMessage(rawMessage: String): String {
        return rawMessage.replace(Regex("AIza[0-9A-Za-z-_]{35}"), "[REDACTED_KEY]")
    }
}
