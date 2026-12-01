package com.android.androidai.data.repository

import com.android.androidai.data.model.ChatResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

class ChatRepositoryImpl : ChatRepository {

    private val model by lazy {
        Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-3.5-flash-lite")
    }

    private val chatSession by lazy {
        model.startChat()
    }

    override suspend fun sendPrompt(prompt: String): ChatResult {
        return try {
            val totalTokens = model.countTokens(prompt).totalTokens
            val response = chatSession.sendMessage(prompt)
            val replyText = response.text ?: "No response text returned."
            ChatResult.Success(
                reply = replyText,
                tokenCount = totalTokens
            )
        } catch (e: Exception) {
            val safeErrorMessage = e.localizedMessage?.let { sanitizeErrorMessage(it) }
                ?: "An unexpected error occurred."
            ChatResult.Error(message = safeErrorMessage)
        }
    }

    private fun sanitizeErrorMessage(rawMessage: String): String {
        return rawMessage.replace(Regex("AIza[0-9A-Za-z-_]{35}"), "[REDACTED_KEY]")
    }
}
