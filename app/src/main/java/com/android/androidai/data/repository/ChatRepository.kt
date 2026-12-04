package com.android.androidai.data.repository

import com.android.androidai.Style
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun sendPromptStream(prompt: String, style: Style = Style.EXAMPLES): Flow<String>
    suspend fun countTokens(prompt: String): Int
}
