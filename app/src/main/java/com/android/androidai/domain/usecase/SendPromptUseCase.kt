package com.android.androidai.domain.usecase

import com.android.androidai.data.model.ChatResult
import com.android.androidai.data.repository.ChatRepository

class SendPromptUseCase(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(prompt: String): ChatResult {
        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isEmpty()) {
            return ChatResult.Error("Prompt cannot be empty.")
        }
        return repository.sendPrompt(trimmedPrompt)
    }
}
