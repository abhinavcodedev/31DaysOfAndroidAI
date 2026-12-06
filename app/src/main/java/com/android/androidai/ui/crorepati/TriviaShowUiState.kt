package com.android.androidai.ui.crorepati

import androidx.compose.runtime.Immutable
import com.android.androidai.Question

sealed interface TriviaScreen {
    data object Topic : TriviaScreen
    data object Question : TriviaScreen
    data object Result : TriviaScreen
}

@Immutable
data class TriviaShowUiState(
    val currentScreen: TriviaScreen = TriviaScreen.Topic,
    val selectedTopic: String = "Cricket",
    val customTopicInput: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val questions: List<Question> = emptyList(),
    val currentQuestionIndex: Int = 0, // 0 to 9
    val selectedOption: Int? = null,
    val isAnswerCorrect: Boolean? = null,
    val isFiftyFiftyUsed: Boolean = false,
    val isAskAiUsed: Boolean = false,
    val hiddenOptions: List<Int> = emptyList(),
    val aiHelpText: String? = null,
    val wonAmount: String = "₹0",
    val missedQuestion: Question? = null,
    val correctAnswerText: String? = null,
    val explanationText: String? = null,
    val isGameWon: Boolean = false,
    val showReportDialog: Boolean = false,
    val reportMessage: String? = null
)
