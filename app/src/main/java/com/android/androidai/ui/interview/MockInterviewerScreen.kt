package com.android.androidai.ui.interview

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.android.androidai.ui.theme.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MockInterviewerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            background = NotebookBgDark,
            onBackground = NotebookTextDark,
            primary = PrimaryGreenDark,
            secondary = AccentBlueDark,
            surface = CardBgDark,
            onSurface = NotebookTextDark,
            outline = BorderDark
        )
    } else {
        lightColorScheme(
            background = NotebookBgLight,
            onBackground = NotebookTextLight,
            primary = PrimaryGreenLight,
            secondary = AccentBlueLight,
            surface = CardBgLight,
            onSurface = NotebookTextLight,
            outline = BorderLight
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@Composable
fun MockInterviewerApp(
    viewModel: InterviewViewModel = remember { InterviewViewModel() }
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    MockInterviewerTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            MockInterviewerScreen(
                uiState = uiState,
                onTopicSelected = { topic -> viewModel.selectTopic(topic) },
                onLevelSelected = { level -> viewModel.selectLevel(level) },
                onStartInterview = { viewModel.startInterview() },
                onAnswerChanged = { answer -> viewModel.updateAnswerInput(answer) },
                onSendAnswer = { viewModel.submitAnswer() },
                onRetry = { viewModel.submitAnswer() },
                onShare = { graphicsLayer ->
                    scope.launch {
                        shareScorecardAsImage(context, graphicsLayer)
                    }
                },
                onNewInterview = { viewModel.resetInterview() }
            )
        }
    }
}

@Composable
fun MockInterviewerScreen(
    uiState: InterviewUiState,
    onTopicSelected: (String) -> Unit = {},
    onLevelSelected: (String) -> Unit = {},
    onStartInterview: () -> Unit = {},
    onAnswerChanged: (String) -> Unit = {},
    onSendAnswer: () -> Unit = {},
    onRetry: () -> Unit = {},
    onShare: (GraphicsLayer) -> Unit = {},
    onNewInterview: () -> Unit = {}
) {
    when (uiState.currentScreen) {
        InterviewScreenState.Setup -> SetupScreenContent(
            uiState = uiState,
            onTopicSelected = onTopicSelected,
            onLevelSelected = onLevelSelected,
            onStartInterview = onStartInterview
        )
        InterviewScreenState.Interview -> InterviewScreenContent(
            uiState = uiState,
            onAnswerChanged = onAnswerChanged,
            onSendAnswer = onSendAnswer,
            onRetry = onRetry
        )
        InterviewScreenState.Scorecard -> ScorecardScreenContent(
            uiState = uiState,
            onShare = onShare,
            onNewInterview = onNewInterview
        )
    }
}

// ==========================================
// SCREEN 1: SETUP
// ==========================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreenContent(
    uiState: InterviewUiState,
    onTopicSelected: (String) -> Unit,
    onLevelSelected: (String) -> Unit,
    onStartInterview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val primaryColor = if (dark) PrimaryGreenDark else PrimaryGreenLight
    val textPrimary = if (dark) NotebookTextDark else NotebookTextLight

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Title & Subtitle
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ready for your\ninterview?",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    lineHeight = 38.sp
                )
                Text(
                    text = "5 questions. About 10 minutes.",
                    fontSize = 16.sp,
                    color = textPrimary.copy(alpha = 0.7f)
                )
            }

            // Topic Selection
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Topic",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    uiState.topics.forEach { topic ->
                        val isSelected = topic == uiState.selectedTopic
                        ChipItem(
                            label = topic,
                            isSelected = isSelected,
                            primaryColor = primaryColor,
                            onClick = { onTopicSelected(topic) }
                        )
                    }
                }
            }

            // Level Selection
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Level",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    uiState.levels.forEach { level ->
                        val isSelected = level == uiState.selectedLevel
                        ChipItem(
                            label = level,
                            isSelected = isSelected,
                            primaryColor = primaryColor,
                            onClick = { onLevelSelected(level) }
                        )
                    }
                }
            }
        }

        // Start Interview Button
        Button(
            onClick = onStartInterview,
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryColor,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = "Start interview",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ChipItem(
    label: String,
    isSelected: Boolean,
    primaryColor: Color,
    onClick: () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val borderColor = if (dark) BorderDark else BorderLight
    val textPrimary = if (dark) NotebookTextDark else NotebookTextLight
    val bgSurface = if (dark) CardBgDark else CardBgLight

    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (isSelected) primaryColor else bgSurface)
            .border(
                width = 1.dp,
                color = if (isSelected) primaryColor else borderColor,
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else textPrimary
        )
    }
}

// ==========================================
// SCREEN 2: INTERVIEW
// ==========================================
@Composable
fun InterviewScreenContent(
    uiState: InterviewUiState,
    onAnswerChanged: (String) -> Unit,
    onSendAnswer: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val primaryColor = if (dark) PrimaryGreenDark else PrimaryGreenLight
    val accentColor = if (dark) AccentBlueDark else AccentBlueLight
    val warningColor = if (dark) WarningOrangeDark else WarningOrangeLight
    val textPrimary = if (dark) NotebookTextDark else NotebookTextLight
    val cardBg = if (dark) CardBgDark else CardBgLight
    val borderColor = if (dark) BorderDark else BorderLight

    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Section: Progress Header
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Question ${uiState.currentQuestionIndex} of ${uiState.totalQuestions}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            }

            // 5-step Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (step in 1..uiState.totalQuestions) {
                    val isCompleted = step <= uiState.currentQuestionIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (isCompleted) primaryColor else borderColor
                            )
                    )
                }
            }
        }

        // Token Meter Card
        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val formattedCost = String.format(Locale.US, "%.4f", uiState.estimatedCost)
                Text(
                    text = "${String.format("%,d", uiState.totalTokens)} tokens · \$$formattedCost",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )

                TokenBarChart(
                    tokens = uiState.requestTokens,
                    barColor = accentColor,
                    modifier = Modifier
                        .width(64.dp)
                        .height(24.dp)
                )
            }
        }

        // Error banner if any
        uiState.error?.let { errText ->
            Surface(
                color = warningColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, warningColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errText,
                        fontSize = 14.sp,
                        color = warningColor,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = warningColor, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Retry", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Chat Message List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.messages, key = { it.id }) { message ->
                if (message.isUser) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Surface(
                            color = primaryColor,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            Text(
                                text = message.text,
                                fontSize = 16.sp,
                                color = Color.White,
                                modifier = Modifier.padding(14.dp),
                                lineHeight = 22.sp
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Surface(
                            color = cardBg,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                        ) {
                            Text(
                                text = message.text,
                                fontSize = 16.sp,
                                color = textPrimary,
                                modifier = Modifier.padding(14.dp),
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            }

            if (uiState.isWaitingForResponse) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Surface(
                            color = cardBg,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.border(1.dp, borderColor, RoundedCornerShape(16.dp))
                        ) {
                            AnimatedThreeDots(
                                dotColor = textPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Answer Input & Send Button (Disabled while waiting)
        val canSend = !uiState.isWaitingForResponse && uiState.answerInput.isNotBlank()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = uiState.answerInput,
                onValueChange = onAnswerChanged,
                placeholder = {
                    Text(
                        "Type your answer...",
                        fontSize = 16.sp,
                        color = textPrimary.copy(alpha = 0.5f)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp, max = 140.dp),
                minLines = 1,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    focusedBorderColor = primaryColor,
                    unfocusedBorderColor = borderColor,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                enabled = !uiState.isWaitingForResponse
            )

            IconButton(
                onClick = onSendAnswer,
                enabled = canSend,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(if (canSend) primaryColor else primaryColor.copy(alpha = 0.4f)),
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
            ) {
                UpArrowCanvasIcon(
                    color = Color.White.copy(alpha = if (canSend) 1f else 0.5f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun UpArrowCanvasIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 3.dp.toPx()
        val width = size.width
        val height = size.height

        drawLine(
            color = color,
            start = Offset(width / 2f, height * 0.8f),
            end = Offset(width / 2f, height * 0.2f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(width * 0.25f, height * 0.45f),
            end = Offset(width / 2f, height * 0.2f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(width * 0.75f, height * 0.45f),
            end = Offset(width / 2f, height * 0.2f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun TokenBarChart(
    tokens: List<Int>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val maxVal = (tokens.maxOrNull() ?: 1).coerceAtLeast(1)
        val count = tokens.size.coerceAtLeast(1)
        val spacing = 4.dp.toPx()
        val totalSpacing = spacing * (count - 1)
        val barWidth = ((size.width - totalSpacing) / count).coerceAtLeast(2.dp.toPx())

        tokens.forEachIndexed { i, value ->
            val barHeight = (size.height * (value.toFloat() / maxVal)).coerceAtLeast(4.dp.toPx())
            val left = i * (barWidth + spacing)
            val top = size.height - barHeight
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun AnimatedThreeDots(
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "dots")
    val dot1Alpha by transition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "dot1"
    )
    val dot2Alpha by transition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 200), RepeatMode.Reverse), label = "dot2"
    )
    val dot3Alpha by transition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 400), RepeatMode.Reverse), label = "dot3"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor.copy(alpha = dot1Alpha)))
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor.copy(alpha = dot2Alpha)))
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor.copy(alpha = dot3Alpha)))
    }
}

// ==========================================
// SCREEN 3: SCORECARD
// ==========================================
@Composable
fun ScorecardScreenContent(
    uiState: InterviewUiState,
    onShare: (GraphicsLayer) -> Unit,
    onNewInterview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val primaryColor = if (dark) PrimaryGreenDark else PrimaryGreenLight
    val accentColor = if (dark) AccentBlueDark else AccentBlueLight
    val warningColor = if (dark) WarningOrangeDark else WarningOrangeLight
    val textPrimary = if (dark) NotebookTextDark else NotebookTextLight
    val cardBg = if (dark) CardBgDark else CardBgLight
    val borderColor = if (dark) BorderDark else BorderLight

    val graphicsLayer = rememberGraphicsLayer()

    val animatedScore = remember { Animatable(0f) }
    LaunchedEffect(uiState.finalScore) {
        animatedScore.animateTo(
            targetValue = uiState.finalScore.toFloat(),
            animationSpec = tween(durationMillis = 1000, easing = LinearEasing)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawContent()
                },
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header: Topic & Level
                    Text(
                        text = "${uiState.selectedTopic} · ${uiState.selectedLevel}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary.copy(alpha = 0.7f)
                    )

                    // Huge Score
                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "${animatedScore.value.toInt()}",
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Black,
                            color = primaryColor
                        )
                        Text(
                            text = "/${uiState.maxScore}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ScoreCardIndicatorItem(
                            title = uiState.strongestAnswerTitle,
                            detail = uiState.strongestAnswerDetail,
                            indicatorColor = primaryColor,
                            bgColor = cardBg,
                            borderColor = borderColor,
                            textColor = textPrimary
                        )
                        ScoreCardIndicatorItem(
                            title = uiState.weakestAnswerTitle,
                            detail = uiState.weakestAnswerDetail,
                            indicatorColor = warningColor,
                            bgColor = cardBg,
                            borderColor = borderColor,
                            textColor = textPrimary
                        )
                        ScoreCardIndicatorItem(
                            title = uiState.studyNextTitle,
                            detail = uiState.studyNextDetail,
                            indicatorColor = accentColor,
                            bgColor = cardBg,
                            borderColor = borderColor,
                            textColor = textPrimary
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Same interview, two memories",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MemoryComparisonColumn(
                                title = "Full memory",
                                score = uiState.memoryComparison.fullMemoryScore,
                                tokens = uiState.memoryComparison.fullMemoryTokens,
                                accentColor = primaryColor,
                                bgColor = cardBg,
                                textColor = textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MemoryComparisonColumn(
                                title = "Last 3 turns",
                                score = uiState.memoryComparison.last3TurnsScore,
                                tokens = uiState.memoryComparison.last3TurnsTokens,
                                accentColor = accentColor,
                                bgColor = cardBg,
                                textColor = textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = borderColor, thickness = 1.dp)

                    // Card Footer
                    Text(
                        text = "Interviewed by my own AI app · #31DaysOfAndroidAI",
                        fontSize = 12.sp,
                        color = textPrimary.copy(alpha = 0.6f),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { onShare(graphicsLayer) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("Share", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onNewInterview,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, primaryColor),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("New interview", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private suspend fun shareScorecardAsImage(
    context: Context,
    graphicsLayer: GraphicsLayer
) {
    try {
        val imageBitmap = graphicsLayer.toImageBitmap()
        val bitmap = imageBitmap.asAndroidBitmap()

        withContext(Dispatchers.IO) {
            val imagesDir = File(context.cacheDir, "scorecard_images").apply { mkdirs() }
            val file = File(imagesDir, "scorecard_${System.currentTimeMillis()}.png")

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Scorecard"))
            }
        }
    } catch (e: Exception) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, "Failed to share scorecard: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun ScoreCardIndicatorItem(
    title: String,
    detail: String,
    indicatorColor: Color,
    bgColor: Color,
    borderColor: Color,
    textColor: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(indicatorColor)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = indicatorColor
                )
                Text(
                    text = detail,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor
                )
            }
        }
    }
}

@Composable
private fun MemoryComparisonColumn(
    title: String,
    score: String,
    tokens: String,
    accentColor: Color,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.5.dp, accentColor, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = score,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = textColor
            )
            Text(
                text = tokens,
                fontSize = 12.sp,
                color = textColor.copy(alpha = 0.6f)
            )
        }
    }
}

// ==========================================
// PREVIEWS
// ==========================================

@Preview(name = "1. Setup - Light", showBackground = true)
@Preview(name = "1. Setup - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun SetupScreenPreview() {
    MockInterviewerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            SetupScreenContent(
                uiState = FakeInterviewData.setupUiState,
                onTopicSelected = {},
                onLevelSelected = {},
                onStartInterview = {}
            )
        }
    }
}

@Preview(name = "2. Interview - Light", showBackground = true)
@Preview(name = "2. Interview - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun InterviewScreenPreview() {
    MockInterviewerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            InterviewScreenContent(
                uiState = FakeInterviewData.interviewUiState,
                onAnswerChanged = {},
                onSendAnswer = {},
                onRetry = {}
            )
        }
    }
}

@Preview(name = "3. Scorecard - Light", showBackground = true)
@Preview(name = "3. Scorecard - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun ScorecardScreenPreview() {
    MockInterviewerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ScorecardScreenContent(
                uiState = FakeInterviewData.scorecardUiState,
                onShare = {},
                onNewInterview = {}
            )
        }
    }
}
