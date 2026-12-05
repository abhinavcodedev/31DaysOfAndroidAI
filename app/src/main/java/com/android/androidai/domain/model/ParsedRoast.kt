package com.android.androidai.domain.model

data class ParsedRoast(
    val roast: String?,
    val fix: String?,
    val score: Int?,
    val rawText: String,
    val isParsed: Boolean
)
