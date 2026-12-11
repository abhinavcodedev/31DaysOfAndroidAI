package com.android.androidai.ui.crorepati

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.android.androidai.Question
import com.android.androidai.ui.theme.AndroidAITheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TriviaScoreCard(
    wonAmount: String,
    topic: String,
    isGameWon: Boolean,
    missedQuestion: Question?,
    correctAnswerText: String?,
    explanationText: String?,
    modifier: Modifier = Modifier,
    onReportWrongAnswer: () -> Unit = {}
) {
    val graphicsLayer = rememberGraphicsLayer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = TriviaDarkCard,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, TriviaGold),
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawContent()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "AI Crorepati 💰",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TriviaGold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Topic: $topic",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "You won",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = wonAmount,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = TriviaGold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                if (isGameWon) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TriviaCorrect.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .border(1.dp, TriviaCorrect, RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🎉 Grand Prize Winner! ₹1 Crore Claimed! 🎉",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TriviaCorrect,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (missedQuestion != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = TriviaDarkBg),
                        border = BorderStroke(1.dp, TriviaWrong.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Missed Question",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TriviaWrong
                            )
                            Text(
                                text = missedQuestion.question,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = "Correct Answer: $correctAnswerText",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TriviaCorrect
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                HorizontalDivider(color = TriviaGold.copy(alpha = 0.3f), thickness = 1.dp)

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Can you beat my score? · #31DaysOfAndroidAI",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        shareScoreCardAsImage(context, graphicsLayer)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TriviaGold,
                    contentColor = TriviaDarkBg
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = "Share 📤",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1
                )
            }

            if (missedQuestion != null && !isGameWon) {
                Button(
                    onClick = onReportWrongAnswer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TriviaWrong,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, TriviaGold),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Report Bug 🚀",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

suspend fun shareScoreCardAsImage(
    context: Context,
    graphicsLayer: GraphicsLayer
) {
    try {
        val imageBitmap = graphicsLayer.toImageBitmap()
        val bitmap = imageBitmap.asAndroidBitmap()

        withContext(Dispatchers.IO) {
            val imagesDir = File(context.cacheDir, "crorepati_images").apply { mkdirs() }
            val file = File(imagesDir, "crorepati_score_${System.currentTimeMillis()}.png")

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

// ---------------------------------------------------------
// Previews
// ---------------------------------------------------------
val previewCardQuestion = Question(
    question = "Who captained India to the 2011 Cricket World Cup title?",
    options = listOf("Sourav Ganguly", "MS Dhoni", "Rahul Dravid", "Virat Kohli"),
    answer = 1,
    explanation = "MS Dhoni hit the winning six against Sri Lanka in Mumbai to secure the 2011 World Cup.",
    level = "medium"
)

@Preview(name = "Trivia Score Card - Won (Dark)", backgroundColor = 0xFF0B1D3A, showBackground = true)
@Composable
fun TriviaScoreCardWonDarkPreview() {
    AndroidAITheme(darkTheme = true) {
        Box(modifier = Modifier.padding(16.dp)) {
            TriviaScoreCard(
                wonAmount = "₹1 crore",
                topic = "Cricket",
                isGameWon = true,
                missedQuestion = null,
                correctAnswerText = null,
                explanationText = null
            )
        }
    }
}

@Preview(name = "Trivia Score Card - Lost (Dark)", backgroundColor = 0xFF0B1D3A, showBackground = true)
@Composable
fun TriviaScoreCardLostDarkPreview() {
    AndroidAITheme(darkTheme = true) {
        Box(modifier = Modifier.padding(16.dp)) {
            TriviaScoreCard(
                wonAmount = "₹12,50,000",
                topic = "Cricket",
                isGameWon = false,
                missedQuestion = previewCardQuestion,
                correctAnswerText = "MS Dhoni",
                explanationText = "MS Dhoni hit the winning six against Sri Lanka in Mumbai to secure the 2011 World Cup."
            )
        }
    }
}

@Preview(name = "Trivia Score Card - Won (Light)", showBackground = true)
@Composable
fun TriviaScoreCardWonLightPreview() {
    AndroidAITheme(darkTheme = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            TriviaScoreCard(
                wonAmount = "₹1 crore",
                topic = "Cricket",
                isGameWon = true,
                missedQuestion = null,
                correctAnswerText = null,
                explanationText = null
            )
        }
    }
}

@Preview(name = "Trivia Score Card - Lost (Light)", showBackground = true)
@Composable
fun TriviaScoreCardLostLightPreview() {
    AndroidAITheme(darkTheme = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            TriviaScoreCard(
                wonAmount = "₹12,50,000",
                topic = "Cricket",
                isGameWon = false,
                missedQuestion = previewCardQuestion,
                correctAnswerText = "MS Dhoni",
                explanationText = "MS Dhoni hit the winning six against Sri Lanka in Mumbai to secure the 2011 World Cup."
            )
        }
    }
}
