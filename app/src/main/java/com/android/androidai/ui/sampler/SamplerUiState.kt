package com.android.androidai.ui.sampler

data class SamplerUiState(
    val temperature: Double = 1.0,
    val topK: Int = 6,
    val topP: Double = 1.0,
    val allProbabilities: List<Pair<String, Double>> = emptyList(),
    val shortlistedWords: List<Pair<String, Double>> = emptyList(),
    val shortlistedWordNames: Set<String> = emptySet(),
    val pickedCounts: Map<String, Int> = emptyMap()
)
