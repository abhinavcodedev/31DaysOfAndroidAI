package com.android.androidai.data.repository

import com.android.androidai.data.model.ChatResult

interface ChatRepository {
    suspend fun sendPrompt(prompt: String): ChatResult
}
