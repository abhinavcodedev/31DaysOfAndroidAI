package com.android.androidai.ui.crorepati

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.Question
import com.android.androidai.fiftyFifty
import com.android.androidai.hintModel
import com.android.androidai.newGame
import com.android.androidai.prizes
import com.android.androidai.toAiError
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TriviaShowViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TriviaShowUiState(
            selectedTopic = savedStateHandle["selectedTopic"] ?: "Cricket",
            customTopicInput = savedStateHandle["customTopicInput"] ?: "",
            currentScreen = when (savedStateHandle.get<String>("currentScreen")) {
                "Question" -> TriviaScreen.Question
                "Result" -> TriviaScreen.Result
                else -> TriviaScreen.Topic
            },
            wonAmount = savedStateHandle["wonAmount"] ?: "₹0",
            currentQuestionIndex = savedStateHandle.get<Int>("currentQuestionIndex") ?: 0,
            isGameWon = savedStateHandle.get<Boolean>("isGameWon") ?: false
        )
    )
    val uiState: StateFlow<TriviaShowUiState> = _uiState.asStateFlow()

    private val reportedQuestions = mutableListOf<Pair<String, String>>() // Pair(topic, question)

    private fun updateState(updateBlock: (TriviaShowUiState) -> TriviaShowUiState) {
        _uiState.update { state ->
            val newState = updateBlock(state)
            savedStateHandle["selectedTopic"] = newState.selectedTopic
            savedStateHandle["customTopicInput"] = newState.customTopicInput
            savedStateHandle["currentScreen"] = when (newState.currentScreen) {
                is TriviaScreen.Question -> "Question"
                is TriviaScreen.Result -> "Result"
                else -> "Topic"
            }
            savedStateHandle["wonAmount"] = newState.wonAmount
            savedStateHandle["currentQuestionIndex"] = newState.currentQuestionIndex
            savedStateHandle["isGameWon"] = newState.isGameWon
            newState
        }
    }

    fun selectTopic(topic: String) {
        updateState { it.copy(selectedTopic = topic, customTopicInput = "", errorMessage = null) }
    }

    fun updateCustomTopic(input: String) {
        updateState { it.copy(customTopicInput = input, selectedTopic = input, errorMessage = null) }
    }

    fun start(topic: String = _uiState.value.let { if (it.customTopicInput.isNotBlank()) it.customTopicInput else it.selectedTopic }) {
        updateState { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val activeTopic = if (_uiState.value.customTopicInput.isNotBlank()) {
                _uiState.value.customTopicInput
            } else {
                _uiState.value.selectedTopic
            }

            var catchedError: String? = null
            val generatedQuestions = runCatching { newGame(activeTopic) }
                .onFailure { e -> catchedError = e.toAiError().message }
                .getOrNull()

            if (generatedQuestions.isNullOrEmpty() || generatedQuestions.size < 10) {
                updateState {
                    it.copy(
                        isLoading = false,
                        errorMessage = catchedError ?: "Those questions didn't pass our checks. Try again."
                    )
                }
            } else {
                updateState {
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

        updateState {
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
                    updateState { state ->
                        state.copy(
                            currentScreen = TriviaScreen.Result,
                            wonAmount = "₹1 crore",
                            isGameWon = true
                        )
                    }
                } else {
                    updateState { state ->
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
                updateState { state ->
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

        updateState {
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

        updateState { it.copy(isAskAiUsed = true) }

        viewModelScope.launch {
            try {
                val prompt = "Question: ${currentQ.question}\nOptions: ${currentQ.options.joinToString()}"
                val response = hintModel.generateContent(prompt)
                val hint = response.text?.trim() ?: "Think carefully about the core concepts in this topic."
                updateState { it.copy(aiHelpText = "AI Hint: $hint") }
            } catch (e: Exception) {
                val aiError = e.toAiError()
                updateState { it.copy(aiHelpText = "AI Hint error: ${aiError.message}") }
            }
        }
    }

    fun reportWrongAnswer(questionText: String, topic: String) {
        reportedQuestions.add(Pair(topic, questionText))
        val currentState = _uiState.value
        val failedIndex = currentState.currentQuestionIndex
        val nextIndex = failedIndex + 1
        val prize = prizes.getOrElse(failedIndex) { "₹1 crore" }

        if (nextIndex < currentState.questions.size && nextIndex < 10) {
            updateState {
                it.copy(
                    showReportDialog = false,
                    currentScreen = TriviaScreen.Question,
                    currentQuestionIndex = nextIndex,
                    selectedOption = null,
                    isAnswerCorrect = null,
                    hiddenOptions = emptyList(),
                    aiHelpText = null,
                    wonAmount = prize,
                    reportMessage = "AI hallucination reported! Question skipped & prize secured."
                )
            }
        } else {
            updateState {
                it.copy(
                    showReportDialog = false,
                    currentScreen = TriviaScreen.Result,
                    wonAmount = prize,
                    isGameWon = true,
                    reportMessage = "AI hallucination reported! Game completed."
                )
            }
        }

        viewModelScope.launch {
            delay(3000)
            updateState { it.copy(reportMessage = null) }
        }
    }

    fun setShowReportDialog(show: Boolean) {
        updateState { it.copy(showReportDialog = show) }
    }

    fun getShareText(): String {
        val state = _uiState.value
        return "I reached ${state.wonAmount} on my AI Crorepati 💰\nTopic: ${state.selectedTopic}\nCan you beat me?\n#31DaysOfAndroidAI"
    }

    fun playAgain() {
        updateState {
            TriviaShowUiState(
                currentScreen = TriviaScreen.Topic,
                selectedTopic = "Cricket"
            )
        }
    }
}
