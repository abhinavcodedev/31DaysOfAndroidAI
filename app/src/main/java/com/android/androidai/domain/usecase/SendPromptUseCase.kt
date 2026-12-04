package com.android.androidai.domain.usecase

import com.android.androidai.Style
import com.android.androidai.data.repository.ChatRepository
import kotlinx.coroutines.flow.Flow

class SendPromptUseCase(
    private val repository: ChatRepository
) {
    fun stream(prompt: String, style: Style = Style.EXAMPLES): Flow<String> {
        val trimmedPrompt = prompt.trim()
        require(trimmedPrompt.isNotEmpty()) { "Prompt cannot be empty." }
        return repository.sendPromptStream(trimmedPrompt, style)
    }

    suspend fun countTokens(prompt: String): Int {
        return repository.countTokens(prompt.trim())
    }
}
