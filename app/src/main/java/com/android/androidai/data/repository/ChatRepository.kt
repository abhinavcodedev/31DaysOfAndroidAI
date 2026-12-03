package com.android.androidai.data.repository

import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun sendPromptStream(prompt: String): Flow<String>
    suspend fun countTokens(prompt: String): Int
}
