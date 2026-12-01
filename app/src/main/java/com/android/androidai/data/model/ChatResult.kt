package com.android.androidai.data.model

sealed class ChatResult {
    data class Success(
        val reply: String,
        val tokenCount: Int
    ) : ChatResult()

    data class Error(
        val message: String
    ) : ChatResult()
}
