package com.android.androidai.ui.interview

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.android.androidai.Interview
import com.android.androidai.Memory
import com.android.androidai.modelFor
import com.android.androidai.toAiError
import com.android.androidai.usage
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface InterviewScreenState {
    data object Setup : InterviewScreenState
    data object Interview : InterviewScreenState
    data object Scorecard : InterviewScreenState
}

@Immutable
data class InterviewMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean
)

@Immutable
data class MemoryComparison(
    val fullMemoryScore: String = "7/10",
    val fullMemoryTokens: String = "1,200 tokens",
    val last3TurnsScore: String = "6/10",
    val last3TurnsTokens: String = "800 tokens"
)

@Immutable
data class InterviewUiState(
    val currentScreen: InterviewScreenState = InterviewScreenState.Setup,
    val selectedTopic: String = "Compose",
    val selectedLevel: String = "Senior",
    val topics: List<String> = listOf("Compose", "Coroutines", "Architecture", "Performance", "Testing"),
    val levels: List<String> = listOf("Junior", "Mid", "Senior"),
    val currentQuestionIndex: Int = 1,
    val totalQuestions: Int = 5,
    val totalTokens: Int = 0,
    val estimatedCost: Double = 0.0,
    val requestTokens: List<Int> = emptyList(),
    val messages: List<InterviewMessage> = emptyList(),
    val answerInput: String = "",
    val isWaitingForResponse: Boolean = false,
    val error: String? = null,
    val finalScore: Int = 0,
    val maxScore: Int = 10,
    val strongestAnswerTitle: String = "Strongest answer",
    val strongestAnswerDetail: String = "Pending interview completion...",
    val weakestAnswerTitle: String = "Weakest answer",
    val weakestAnswerDetail: String = "Pending interview completion...",
    val studyNextTitle: String = "Study next",
    val studyNextDetail: String = "Pending interview completion...",
    val memoryComparison: MemoryComparison = MemoryComparison()
)

object FakeInterviewData {
    val initialMessages = listOf(
        InterviewMessage(
            id = "1",
            text = "How do you keep state when the screen rotates?",
            isUser = false
        ),
        InterviewMessage(
            id = "2",
            text = "I'd use rememberSaveable for UI state, and a ViewModel for the rest.",
            isUser = true
        ),
        InterviewMessage(
            id = "3",
            text = "You said a ViewModel. What happens to it if the system kills your app?",
            isUser = false
        ),
        InterviewMessage(
            id = "4",
            text = "It's lost, so I'd save the ID in SavedStateHandle.",
            isUser = true
        )
    )

    val setupUiState = InterviewUiState(
        currentScreen = InterviewScreenState.Setup,
        messages = initialMessages
    )

    val interviewUiState = InterviewUiState(
        currentScreen = InterviewScreenState.Interview,
        currentQuestionIndex = 3,
        messages = initialMessages,
        isWaitingForResponse = true,
        totalTokens = 1240,
        estimatedCost = 0.0009,
        requestTokens = listOf(150, 280, 320, 490)
    )

    val scorecardUiState = InterviewUiState(
        currentScreen = InterviewScreenState.Scorecard,
        messages = initialMessages,
        isWaitingForResponse = false,
        finalScore = 7,
        strongestAnswerDetail = "Answer 1: clear on state",
        weakestAnswerDetail = "Answer 4: vague on keys",
        studyNextDetail = "Side effects in Compose"
    )
}

class InterviewViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(InterviewUiState())
    val uiState: StateFlow<InterviewUiState> = _uiState.asStateFlow()

    private var interviewSession: Interview? = null

    fun selectTopic(topic: String) {
        _uiState.update { it.copy(selectedTopic = topic) }
    }

    fun selectLevel(level: String) {
        _uiState.update { it.copy(selectedLevel = level) }
    }

    fun updateAnswerInput(input: String) {
        _uiState.update { it.copy(answerInput = input) }
    }

    fun startInterview(
        topic: String = _uiState.value.selectedTopic,
        level: String = _uiState.value.selectedLevel
    ) {
        val model = modelFor(topic, level)
        val session = Interview(model)
        interviewSession = session

        _uiState.update {
            it.copy(
                currentScreen = InterviewScreenState.Interview,
                selectedTopic = topic,
                selectedLevel = level,
                currentQuestionIndex = 1,
                totalTokens = 0,
                estimatedCost = 0.0,
                requestTokens = emptyList(),
                messages = emptyList(),
                answerInput = "",
                isWaitingForResponse = true,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                val initialPrompt = "I'm ready. Ask question 1."
                val response = session.ask(initialPrompt, Memory.FULL)

                // Call remember only after successful reply
                session.remember(initialPrompt, response)

                val replyText = response.text ?: "Ready when you are. Ask away!"
                val usage = response.usage()
                val newTokens = usage.input + usage.output
                val newCost = usage.usd

                _uiState.update { current ->
                    current.copy(
                        messages = listOf(
                            InterviewMessage(text = replyText, isUser = false)
                        ),
                        isWaitingForResponse = false,
                        totalTokens = current.totalTokens + newTokens,
                        estimatedCost = current.estimatedCost + newCost,
                        requestTokens = current.requestTokens + usage.input
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val aiError = e.toAiError()
                _uiState.update { current ->
                    current.copy(
                        isWaitingForResponse = false,
                        error = aiError.message
                    )
                }
            }
        }
    }

    fun submitAnswer() {
        val session = interviewSession ?: return
        val currentInput = _uiState.value.answerInput.trim()
        if (currentInput.isEmpty() || _uiState.value.isWaitingForResponse) return

        val questionNumber = _uiState.value.currentQuestionIndex

        // Add user message to UI state immediately
        val userMsg = InterviewMessage(text = currentInput, isUser = true)

        _uiState.update { current ->
            current.copy(
                answerInput = "", // Clear input field while sending
                messages = current.messages + userMsg,
                isWaitingForResponse = true,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                if (questionNumber < 5) {
                    val prompt = "Answer $questionNumber of 5: $currentInput"
                    val reply = session.ask(prompt, Memory.FULL)

                    // Call remember ONLY after successful reply
                    session.remember(prompt, reply)

                    val replyText = reply.text ?: "Could you elaborate on that?"
                    val usage = reply.usage()
                    val newTokens = usage.input + usage.output
                    val newCost = usage.usd

                    _uiState.update { current ->
                        current.copy(
                            messages = current.messages + InterviewMessage(text = replyText, isUser = false),
                            currentQuestionIndex = current.currentQuestionIndex + 1,
                            isWaitingForResponse = false,
                            totalTokens = current.totalTokens + newTokens,
                            estimatedCost = current.estimatedCost + newCost,
                            requestTokens = current.requestTokens + usage.input
                        )
                    }
                } else {
                    // Answer 5 of 5: Final Question!
                    val lastPrompt = "Answer 5 of 5: $currentInput"

                    // Ask twice: once with FULL memory and once with LAST_3 turns
                    val fullReply = session.ask(lastPrompt, Memory.FULL)
                    val shortReply = session.ask(lastPrompt, Memory.LAST_3)

                    // DO NOT call remember() for either as per requirements!

                    val fullUsage = fullReply.usage()
                    val shortUsage = shortReply.usage()

                    val fullText = fullReply.text ?: ""
                    val shortText = shortReply.text ?: ""

                    val parsedFull = parseScorecardResponse(fullText)
                    val parsedShort = parseScorecardResponse(shortText)

                    val totalNewTokens = (fullUsage.input + fullUsage.output) + (shortUsage.input + shortUsage.output)
                    val totalNewCost = fullUsage.usd + shortUsage.usd

                    _uiState.update { current ->
                        current.copy(
                            currentScreen = InterviewScreenState.Scorecard,
                            isWaitingForResponse = false,
                            totalTokens = current.totalTokens + totalNewTokens,
                            estimatedCost = current.estimatedCost + totalNewCost,
                            requestTokens = current.requestTokens + fullUsage.input + shortUsage.input,
                            finalScore = parsedFull.score,
                            strongestAnswerDetail = parsedFull.strongest.ifBlank { fullText },
                            weakestAnswerDetail = parsedFull.weakest.ifBlank { "N/A" },
                            studyNextDetail = parsedFull.studyNext.ifBlank { "N/A" },
                            memoryComparison = MemoryComparison(
                                fullMemoryScore = "${parsedFull.score}/10",
                                fullMemoryTokens = "${fullUsage.input} tokens",
                                last3TurnsScore = "${parsedShort.score}/10",
                                last3TurnsTokens = "${shortUsage.input} tokens"
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val aiError = e.toAiError()
                _uiState.update { current ->
                    current.copy(
                        answerInput = currentInput, // Keep typed answer on error for retry!
                        isWaitingForResponse = false,
                        error = aiError.message
                    )
                }
            }
        }
    }

    fun resetInterview() {
        _uiState.update {
            InterviewUiState(
                currentScreen = InterviewScreenState.Setup,
                selectedTopic = it.selectedTopic,
                selectedLevel = it.selectedLevel
            )
        }
    }

    companion object {
        fun Factory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return InterviewViewModel() as T
            }
        }
    }
}

data class ParsedScorecard(
    val score: Int = 7,
    val strongest: String = "",
    val weakest: String = "",
    val studyNext: String = ""
)

fun parseScorecardResponse(text: String): ParsedScorecard {
    var score = 7
    var strongest = ""
    var weakest = ""
    var studyNext = ""

    text.lines().forEach { line ->
        val trimmed = line.trim()
        when {
            trimmed.startsWith("Score:", ignoreCase = true) -> {
                val scoreStr = trimmed.substringAfter(":").trim()
                val firstNum = scoreStr.takeWhile { it.isDigit() }
                if (firstNum.isNotEmpty()) {
                    score = firstNum.toIntOrNull() ?: 7
                }
            }
            trimmed.startsWith("Strongest:", ignoreCase = true) -> {
                strongest = trimmed.substringAfter(":").trim()
            }
            trimmed.startsWith("Weakest:", ignoreCase = true) -> {
                weakest = trimmed.substringAfter(":").trim()
            }
            trimmed.startsWith("Study next:", ignoreCase = true) -> {
                studyNext = trimmed.substringAfter(":").trim()
            }
        }
    }

    return ParsedScorecard(
        score = score,
        strongest = strongest.ifEmpty { text },
        weakest = weakest,
        studyNext = studyNext
    )
}
