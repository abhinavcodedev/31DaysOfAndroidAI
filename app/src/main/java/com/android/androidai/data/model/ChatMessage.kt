package com.android.androidai.data.model

import com.android.androidai.domain.model.ParsedRoast
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val tokenCount: Int? = null,
    val ttftMs: Long? = null,
    val totalTimeMs: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val parsedRoast: ParsedRoast? = null
)
