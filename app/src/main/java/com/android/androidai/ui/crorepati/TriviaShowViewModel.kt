package com.android.androidai.ui.crorepati

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.Question
import com.android.androidai.fiftyFifty
import com.android.androidai.hintModel
import com.android.androidai.newGame
import com.android.androidai.prizes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TriviaShowViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TriviaShowUiState())
    val uiState: StateFlow<TriviaShowUiState> = _uiState.asStateFlow()

    private val reportedQuestions = mutableListOf<Pair<String, String>>() // Pair(topic, question)

    fun selectTopic(topic: String) {
        _uiState.update { it.copy(selectedTopic = topic, customTopicInput = "", errorMessage = null) }
    }

    fun updateCustomTopic(input: String) {
        _uiState.update { it.copy(customTopicInput = input, selectedTopic = input, errorMessage = null) }
    }

    fun start(topic: String = _uiState.value.let { if (it.customTopicInput.isNotBlank()) it.customTopicInput else it.selectedTopic }) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val activeTopic = if (_uiState.value.customTopicInput.isNotBlank()) {
                _uiState.value.customTopicInput
            } else {
                _uiState.value.selectedTopic
            }

            val generatedQuestions = runCatching { newGame(activeTopic) }.getOrNull()

            if (generatedQuestions.isNullOrEmpty() || generatedQuestions.size < 10) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Those questions didn't pass our checks. Try again."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = null,
                        currentScreen = TriviaScreen.Question,
                        selectedTopic = activeTopic,
                        questions = generatedQuestions,
                        currentQuestionIndex = 0,
                        selectedOption = null,
                        isAnswerCorrect = null,
                        isFiftyFiftyUsed = false,
                        isAskAiUsed = false,
                        hiddenOptions = emptyList(),
                        aiHelpText = null,
                        wonAmount = "₹0"
                    )
                }
            }
        }
    }

    fun answer(index: Int) {
        val currentState = _uiState.value
        if (currentState.selectedOption != null || currentState.isAnswerCorrect == true) return

        val currentQ = currentState.questions.getOrNull(currentState.currentQuestionIndex) ?: return
        val isCorrect = (index == currentQ.answer)

        _uiState.update {
            it.copy(
                selectedOption = index,
                isAnswerCorrect = isCorrect
            )
        }

        viewModelScope.launch {
            delay(1200)
            if (isCorrect) {
                val nextIndex = currentState.currentQuestionIndex + 1
                val prize = prizes.getOrElse(currentState.currentQuestionIndex) { "₹1 crore" }
                if (nextIndex >= currentState.questions.size || nextIndex >= 10) {
                    _uiState.update { state ->
                        state.copy(
                            currentScreen = TriviaScreen.Result,
                            wonAmount = "₹1 crore",
                            isGameWon = true
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            currentQuestionIndex = nextIndex,
                            selectedOption = null,
                            isAnswerCorrect = null,
                            hiddenOptions = emptyList(),
                            aiHelpText = null,
                            wonAmount = prize
                        )
                    }
                }
            } else {
                val previousPrize = if (currentState.currentQuestionIndex > 0) {
                    prizes.getOrElse(currentState.currentQuestionIndex - 1) { "₹0" }
                } else {
                    "₹0"
                }
                _uiState.update { state ->
                    state.copy(
                        currentScreen = TriviaScreen.Result,
                        wonAmount = previousPrize,
                        missedQuestion = currentQ,
                        correctAnswerText = currentQ.options[currentQ.answer],
                        explanationText = currentQ.explanation,
                        isGameWon = false
                    )
                }
            }
        }
    }

    fun useFiftyFifty() {
        val currentState = _uiState.value
        if (currentState.isFiftyFiftyUsed || currentState.selectedOption != null) return

        val currentQ = currentState.questions.getOrNull(currentState.currentQuestionIndex) ?: return
        val toHide = currentQ.fiftyFifty().toList()

        _uiState.update {
            it.copy(
                isFiftyFiftyUsed = true,
                hiddenOptions = toHide
            )
        }
    }

    fun useAskAi() {
        val currentState = _uiState.value
        if (currentState.isAskAiUsed || currentState.selectedOption != null) return

        val currentQ = currentState.questions.getOrNull(currentState.currentQuestionIndex) ?: return

        _uiState.update { it.copy(isAskAiUsed = true) }

        viewModelScope.launch {
            try {
                val prompt = "Question: ${currentQ.question}\nOptions: ${currentQ.options.joinToString()}"
                val response = hintModel.generateContent(prompt)
                val hint = response.text?.trim() ?: "Think carefully about the core concepts in this topic."
                _uiState.update { it.copy(aiHelpText = "AI Hint: $hint") }
            } catch (e: Exception) {
                _uiState.update { it.copy(aiHelpText = "AI Hint: Consider the context of ${currentState.selectedTopic}.") }
            }
        }
    }

    fun reportWrongAnswer(questionText: String, topic: String) {
        reportedQuestions.add(Pair(topic, questionText))
        _uiState.update {
            it.copy(
                showReportDialog = false,
                reportMessage = "Thank you! Question reported successfully."
            )
        }
        viewModelScope.launch {
            delay(3000)
            _uiState.update { it.copy(reportMessage = null) }
        }
    }

    fun setShowReportDialog(show: Boolean) {
        _uiState.update { it.copy(showReportDialog = show) }
    }

    fun getShareText(): String {
        val state = _uiState.value
        return "I reached ${state.wonAmount} on my AI Crorepati 💰\nTopic: ${state.selectedTopic}\nCan you beat me?\n#31DaysOfAndroidAI"
    }

    fun playAgain() {
        _uiState.update {
            TriviaShowUiState(
                currentScreen = TriviaScreen.Topic,
                selectedTopic = "Cricket"
            )
        }
    }
}
