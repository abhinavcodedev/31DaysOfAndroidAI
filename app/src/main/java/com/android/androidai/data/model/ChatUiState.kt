package com.android.androidai.data.model

import com.android.androidai.Style

enum class ChatMode {
    NORMAL,
    ROAST
}

data class ChatUiState(
    val chatMode: ChatMode = ChatMode.NORMAL,
    val normalPrompt: String = "",
    val normalMessages: List<ChatMessage> = emptyList(),
    val roastPrompt: String = "",
    val roastMessages: List<ChatMessage> = emptyList(),
    val selectedStyle: Style = Style.EXAMPLES,
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val currentPrompt: String
        get() = when (chatMode) {
            ChatMode.NORMAL -> normalPrompt
            ChatMode.ROAST -> roastPrompt
        }

    val currentMessages: List<ChatMessage>
        get() = when (chatMode) {
            ChatMode.NORMAL -> normalMessages
            ChatMode.ROAST -> roastMessages
        }
}
