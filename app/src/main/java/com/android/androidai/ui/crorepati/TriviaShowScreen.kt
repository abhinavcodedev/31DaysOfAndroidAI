package com.android.androidai.ui.crorepati

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.androidai.Question
import com.android.androidai.ui.theme.AndroidAITheme

val TriviaDarkBg = Color(0xFF0B1D3A)
val TriviaDarkCard = Color(0xFF13294B)
val TriviaGold = Color(0xFFF2C14E)
val TriviaCorrect = Color(0xFF2E9E62)
val TriviaWrong = Color(0xFFD9534F)

@Composable
fun TriviaShowApp(viewModel: TriviaShowViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    TriviaShowScreenContent(
        uiState = uiState,
        onSelectTopic = viewModel::selectTopic,
        onCustomTopicChange = viewModel::updateCustomTopic,
        onStartGame = { viewModel.start() },
        onSelectOption = viewModel::answer,
        onUseFiftyFifty = viewModel::useFiftyFifty,
        onUseAskAi = viewModel::useAskAi,
        onReportWrongAnswer = { question, topic -> viewModel.reportWrongAnswer(question, topic) },
        onShowReportDialog = viewModel::setShowReportDialog,
        onPlayAgain = viewModel::playAgain,
        getShareText = viewModel::getShareText
    )
}

@Composable
fun TriviaShowScreenContent(
    uiState: TriviaShowUiState,
    onSelectTopic: (String) -> Unit,
    onCustomTopicChange: (String) -> Unit,
    onStartGame: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onUseFiftyFifty: () -> Unit,
    onUseAskAi: () -> Unit,
    onReportWrongAnswer: (String, String) -> Unit,
    onShowReportDialog: (Boolean) -> Unit,
    onPlayAgain: () -> Unit,
    getShareText: () -> String
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    val backgroundColor = if (isDark) TriviaDarkBg else MaterialTheme.colorScheme.background
    val context = LocalContext.current
    val clipboardManager: ClipboardManager = LocalClipboardManager.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Report feedback toast banner if present
            AnimatedVisibility(visible = uiState.reportMessage != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = TriviaCorrect)
                ) {
                    Text(
                        text = uiState.reportMessage ?: "",
                        color = Color.White,
                        modifier = Modifier.padding(12.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (uiState.currentScreen) {
                    is TriviaScreen.Topic -> {
                        TriviaTopicScreen(
                            selectedTopic = uiState.selectedTopic,
                            customTopicInput = uiState.customTopicInput,
                            isLoading = uiState.isLoading,
                            errorMessage = uiState.errorMessage,
                            onSelectTopic = onSelectTopic,
                            onCustomTopicChange = onCustomTopicChange,
                            onStartGame = onStartGame
                        )
                    }
                    is TriviaScreen.Question -> {
                        TriviaQuestionScreen(
                            uiState = uiState,
                            onSelectOption = onSelectOption,
                            onUseFiftyFifty = onUseFiftyFifty,
                            onUseAskAi = onUseAskAi,
                            onReportWrongAnswer = { onShowReportDialog(true) }
                        )
                    }
                    is TriviaScreen.Result -> {
                        TriviaResultScreen(
                            uiState = uiState,
                            onPlayAgain = onPlayAgain,
                            onReportWrongAnswer = { onShowReportDialog(true) }
                        )
                    }
                }
            }
        }

        // Report Wrong Answer Dialog
        if (uiState.showReportDialog) {
            val currentQ = if (uiState.currentScreen is TriviaScreen.Result) uiState.missedQuestion else uiState.questions.getOrNull(uiState.currentQuestionIndex)
            AlertDialog(
                onDismissRequest = { onShowReportDialog(false) },
                title = { Text("Report Wrong Answer") },
                text = { Text("Would you like to report this question as incorrect or flawed? This will forgive the penalty and let you continue.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (currentQ != null) {
                                onReportWrongAnswer(currentQ.question, uiState.selectedTopic)
                            } else {
                                onShowReportDialog(false)
                            }
                        }
                    ) {
                        Text("Report & Continue")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onShowReportDialog(false) }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

// ---------------------------------------------------------
// Screen 1: Topic Selection
// ---------------------------------------------------------
@Composable
fun TriviaTopicScreen(
    selectedTopic: String,
    customTopicInput: String,
    isLoading: Boolean,
    errorMessage: String?,
    onSelectTopic: (String) -> Unit,
    onCustomTopicChange: (String) -> Unit,
    onStartGame: () -> Unit
) {
    val topics = listOf("Cricket", "Bollywood", "Space", "Indian history", "Food", "Geography")
    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    val cardBg = if (isDark) TriviaDarkCard else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isDark) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "AI Crorepati",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TriviaGold
            )
            Text(
                text = "Pick any topic. The AI writes the questions.",
                fontSize = 16.sp,
                color = subTextColor
            )

            // Error message banner if checks failed
            AnimatedVisibility(visible = errorMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = TriviaWrong.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, TriviaWrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            color = TriviaWrong,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = onStartGame,
                            colors = ButtonDefaults.buttonColors(containerColor = TriviaWrong),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("Retry", color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Topic Chips Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.height(200.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(topics) { topic ->
                    val isSelected = (selectedTopic == topic && customTopicInput.isEmpty())
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable { onSelectTopic(topic) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) TriviaGold else cardBg,
                        border = if (isSelected) null else BorderStroke(1.dp, TriviaGold.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = topic,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) TriviaDarkBg else textColor
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customTopicInput,
                onValueChange = onCustomTopicChange,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text("Or type your own...", color = textColor.copy(alpha = 0.5f)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TriviaGold,
                    unfocusedBorderColor = TriviaGold.copy(alpha = 0.5f),
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    cursorColor = TriviaGold
                ),
                singleLine = true
            )
        }

        // Start Game Button (Min height 48dp)
        Button(
            onClick = onStartGame,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TriviaGold),
            enabled = !isLoading
        ) {
            if (isLoading) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = TriviaDarkBg,
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Writing your questions…",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TriviaDarkBg
                    )
                }
            } else {
                Text(
                    text = "Start the game",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TriviaDarkBg
                )
            }
        }
    }
}

// ---------------------------------------------------------
// Screen 2: Question
// ---------------------------------------------------------
@Composable
fun TriviaQuestionScreen(
    uiState: TriviaShowUiState,
    onSelectOption: (Int) -> Unit,
    onUseFiftyFifty: () -> Unit,
    onUseAskAi: () -> Unit,
    onReportWrongAnswer: () -> Unit
) {
    val currentQ = uiState.questions.getOrNull(uiState.currentQuestionIndex) ?: return
    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    val cardBg = if (isDark) TriviaDarkCard else MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Prize and Slim 10-step ladder
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Question ${uiState.currentQuestionIndex + 1} for",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Text(
                    text = com.android.androidai.prizes.getOrElse(uiState.currentQuestionIndex) { "₹1 crore" },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TriviaGold
                )
            }

            // Slim 10-step ladder indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(10) { index ->
                    val isActive = index <= uiState.currentQuestionIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isActive) TriviaGold else Color.White.copy(alpha = 0.2f))
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Question Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, TriviaGold.copy(alpha = 0.3f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentQ.question,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Options A, B, C, D
            val labels = listOf("A", "B", "C", "D")
            currentQ.options.forEachIndexed { index, optionText ->
                if (!uiState.hiddenOptions.contains(index)) {
                    val isSelected = (uiState.selectedOption == index)
                    val isCorrectOpt = (index == currentQ.answer)

                    val buttonColor = when {
                        uiState.selectedOption != null && isCorrectOpt -> TriviaCorrect
                        isSelected && uiState.isAnswerCorrect == true -> TriviaCorrect
                        isSelected && uiState.isAnswerCorrect == false -> TriviaWrong
                        else -> cardBg
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable(enabled = uiState.selectedOption == null) {
                                onSelectOption(index)
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = buttonColor,
                        border = BorderStroke(1.dp, if (isSelected || (uiState.selectedOption != null && isCorrectOpt)) Color.Transparent else TriviaGold.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = labels[index],
                                fontWeight = FontWeight.Bold,
                                color = TriviaGold,
                                fontSize = 16.sp,
                                modifier = Modifier.width(32.dp)
                            )
                            Text(
                                text = optionText,
                                fontSize = 16.sp,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // AI Help text banner if used
            AnimatedVisibility(visible = uiState.aiHelpText != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = TriviaGold.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, TriviaGold)
                ) {
                    Text(
                        text = uiState.aiHelpText ?: "",
                        fontSize = 14.sp,
                        color = TriviaGold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Lifelines and Report
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = onUseFiftyFifty,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cardBg,
                        disabledContainerColor = cardBg.copy(alpha = 0.4f)
                    ),
                    enabled = !uiState.isFiftyFiftyUsed && uiState.selectedOption == null,
                    border = BorderStroke(1.dp, TriviaGold)
                ) {
                    Text(text = "50:50", color = TriviaGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                Button(
                    onClick = onUseAskAi,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cardBg,
                        disabledContainerColor = cardBg.copy(alpha = 0.4f)
                    ),
                    enabled = !uiState.isAskAiUsed && uiState.selectedOption == null,
                    border = BorderStroke(1.dp, TriviaGold)
                ) {
                    Text(text = "Ask the AI", color = TriviaGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            TextButton(
                onClick = onReportWrongAnswer,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Report a wrong answer",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

// ---------------------------------------------------------
// Screen 3: Result
// ---------------------------------------------------------
@Composable
fun TriviaResultScreen(
    uiState: TriviaShowUiState,
    onPlayAgain: () -> Unit,
    onReportWrongAnswer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TriviaScoreCard(
                wonAmount = uiState.wonAmount,
                topic = uiState.selectedTopic,
                isGameWon = uiState.isGameWon,
                missedQuestion = uiState.missedQuestion,
                correctAnswerText = uiState.correctAnswerText,
                explanationText = uiState.explanationText,
                onReportWrongAnswer = onReportWrongAnswer
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onPlayAgain,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TriviaGold)
        ) {
            Text(
                text = "Play again",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TriviaDarkBg
            )
        }
    }
}

// ---------------------------------------------------------
// Previews (without FakeQuiz)
// ---------------------------------------------------------
val previewSampleQuestion = Question(
    question = "Who captained India to the 2011 Cricket World Cup title?",
    options = listOf("Sourav Ganguly", "MS Dhoni", "Rahul Dravid", "Virat Kohli"),
    answer = 1,
    explanation = "MS Dhoni hit the winning six against Sri Lanka in Mumbai to secure the 2011 World Cup.",
    level = "medium"
)

@Preview(name = "Trivia Topic Screen - Dark", backgroundColor = 0xFF0B1D3A, showBackground = true)
@Composable
fun TriviaTopicScreenDarkPreview() {
    AndroidAITheme(darkTheme = true) {
        Box(modifier = Modifier.size(400.dp, 700.dp).padding(16.dp)) {
            TriviaTopicScreen(
                selectedTopic = "Cricket",
                customTopicInput = "",
                isLoading = false,
                errorMessage = null,
                onSelectTopic = {},
                onCustomTopicChange = {},
                onStartGame = {}
            )
        }
    }
}

@Preview(name = "Trivia Topic Screen - Light", showBackground = true)
@Composable
fun TriviaTopicScreenLightPreview() {
    AndroidAITheme(darkTheme = false) {
        Box(modifier = Modifier.size(400.dp, 700.dp).padding(16.dp)) {
            TriviaTopicScreen(
                selectedTopic = "Cricket",
                customTopicInput = "",
                isLoading = false,
                errorMessage = null,
                onSelectTopic = {},
                onCustomTopicChange = {},
                onStartGame = {}
            )
        }
    }
}

@Preview(name = "Trivia Question Screen - Dark", backgroundColor = 0xFF0B1D3A, showBackground = true)
@Composable
fun TriviaQuestionScreenDarkPreview() {
    AndroidAITheme(darkTheme = true) {
        Box(modifier = Modifier.size(400.dp, 750.dp).padding(16.dp)) {
            TriviaQuestionScreen(
                uiState = TriviaShowUiState(
                    currentScreen = TriviaScreen.Question,
                    currentQuestionIndex = 6,
                    selectedTopic = "Cricket",
                    questions = listOf(previewSampleQuestion)
                ),
                onSelectOption = {},
                onUseFiftyFifty = {},
                onUseAskAi = {},
                onReportWrongAnswer = {}
            )
        }
    }
}

@Preview(name = "Trivia Question Screen - Light", showBackground = true)
@Composable
fun TriviaQuestionScreenLightPreview() {
    AndroidAITheme(darkTheme = false) {
        Box(modifier = Modifier.size(400.dp, 750.dp).padding(16.dp)) {
            TriviaQuestionScreen(
                uiState = TriviaShowUiState(
                    currentScreen = TriviaScreen.Question,
                    currentQuestionIndex = 6,
                    selectedTopic = "Cricket",
                    questions = listOf(previewSampleQuestion)
                ),
                onSelectOption = {},
                onUseFiftyFifty = {},
                onUseAskAi = {},
                onReportWrongAnswer = {}
            )
        }
    }
}

@Preview(name = "Trivia Result Screen - Dark", backgroundColor = 0xFF0B1D3A, showBackground = true)
@Composable
fun TriviaResultScreenDarkPreview() {
    AndroidAITheme(darkTheme = true) {
        Box(modifier = Modifier.size(400.dp, 700.dp).padding(16.dp)) {
            TriviaResultScreen(
                uiState = TriviaShowUiState(
                    currentScreen = TriviaScreen.Result,
                    selectedTopic = "Cricket",
                    wonAmount = "₹12,50,000",
                    isGameWon = false,
                    missedQuestion = previewSampleQuestion,
                    correctAnswerText = "MS Dhoni",
                    explanationText = "MS Dhoni hit the winning six against Sri Lanka in Mumbai to secure the 2011 World Cup."
                ),
                onPlayAgain = {},
                onReportWrongAnswer = {}
            )
        }
    }
}

@Preview(name = "Trivia Result Screen - Light", showBackground = true)
@Composable
fun TriviaResultScreenLightPreview() {
    AndroidAITheme(darkTheme = false) {
        Box(modifier = Modifier.size(400.dp, 700.dp).padding(16.dp)) {
            TriviaResultScreen(
                uiState = TriviaShowUiState(
                    currentScreen = TriviaScreen.Result,
                    selectedTopic = "Cricket",
                    wonAmount = "₹12,50,000",
                    isGameWon = false,
                    missedQuestion = previewSampleQuestion,
                    correctAnswerText = "MS Dhoni",
                    explanationText = "MS Dhoni hit the winning six against Sri Lanka in Mumbai to secure the 2011 World Cup."
                ),
                onPlayAgain = {},
                onReportWrongAnswer = {}
            )
        }
    }
}
