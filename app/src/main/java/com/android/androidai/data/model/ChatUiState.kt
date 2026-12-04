package com.android.androidai.data.model

import com.android.androidai.Style

data class ChatUiState(
    val prompt: String = "",
    val selectedStyle: Style = Style.EXAMPLES,
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)
