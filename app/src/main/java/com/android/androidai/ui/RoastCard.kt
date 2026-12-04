package com.android.androidai.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ParsedRoast(
    val roast: String?,
    val fix: String?,
    val score: Int?,
    val rawText: String,
    val isParsed: Boolean,
)

fun parseRoastResponse(text: String): ParsedRoast {
    var roast: String? = null
    var fix: String? = null
    var score: Int? = null

    val lines = text.lines()
    val fixLines = mutableListOf<String>()
    var currentSection: String? = null

    for (line in lines) {
        val trimmed = line.trim()
        val lower = trimmed.lowercase()

        when {
            lower.startsWith("roast:") -> {
                roast = trimmed.substringAfter(":").trim()
                currentSection = "roast"
            }
            lower.startsWith("fix:") -> {
                val contentAfterFix = trimmed.substringAfter(":").trim()
                if (contentAfterFix.isNotEmpty()) {
                    fixLines.add(contentAfterFix)
                }
                currentSection = "fix"
            }
            lower.startsWith("score:") -> {
                val scoreStr = trimmed.substringAfter(":").trim().takeWhile { it.isDigit() }
                score = scoreStr.toIntOrNull()
                currentSection = "score"
            }
            else -> {
                if ((currentSection == "fix") && !lower.startsWith("score:")) {
                    fixLines.add(line)
                } else if ((currentSection == "roast") && roast != null && !lower.startsWith("fix:")) {
                    roast += "\n$line"
                }
            }
        }
    }

    if (fixLines.isNotEmpty()) {
        fix = fixLines.joinToString("\n").trim()
    }

    val isParsed = roast != null && (fix != null || score != null)
    return ParsedRoast(
        roast = roast,
        fix = fix,
        score = score?.coerceIn(0, 10),
        rawText = text,
        isParsed = isParsed,
    )
}

@Composable
fun RoastCard(
    userCode: String,
    rawResponseText: String,
    modifier: Modifier = Modifier,
) {
    val parsed = remember(rawResponseText) { parseRoastResponse(rawResponseText) }
    val graphicsLayer = rememberGraphicsLayer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF111622), // Deep Navy dark card
                contentColor = Color(0xFFF8FAFC)
            ),
            shape = RoundedCornerShape(20.dp),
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
                    .padding(20.dp)
            ) {
                // Code block snippet limited to 6 lines max
                val truncatedCode = remember(userCode) {
                    val lines = userCode.lines()
                    if (lines.size > 6) {
                        lines.take(6).joinToString("\n") + "..."
                    } else {
                        userCode
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1B202E), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF2A3142), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = truncatedCode.ifEmpty { "// User code" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1),
                        maxLines = 7,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (parsed.isParsed) {
                    // Roast Text
                    parsed.roast?.let { roast ->
                        Text(
                            text = roast,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 32.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                    }

                    // Fix Section
                    parsed.fix?.let { fix ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1B202E), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFF2A3142), RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Column {
                                Text(
                                    text = "FIX",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8),
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = fix,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    color = Color(0xFF7DD3FC), // Cyan code syntax color
                                    lineHeight = 20.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Score Section (Count-up animation & Color indicator)
                    parsed.score?.let { targetScore ->
                        val animatedScore by animateIntAsState(
                            targetValue = targetScore,
                            animationSpec = tween(durationMillis = 1200),
                            label = "scoreAnimation"
                        )

                        val scoreColor = when (targetScore) {
                            in 0..4 -> Color(0xFFEF4444) // Red
                            in 5..7 -> Color(0xFFF59E0B) // Amber
                            else -> Color(0xFF10B981)   // Green
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            Text(
                                text = "$animatedScore",
                                fontSize = 56.sp,
                                fontWeight = FontWeight.Black,
                                color = scoreColor
                            )
                            Text(
                                text = " /10",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }
                } else {
                    // Fallback to plain output if format is not labeled
                    Text(
                        text = rawResponseText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                HorizontalDivider(color = Color(0xFF262C3A), thickness = 1.dp)

                Spacer(modifier = Modifier.height(16.dp))

                // Card Footer
                Text(
                    text = "Roasted by my own AI app · #31DaysOfAndroidAI",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Share Button below Card
        Button(
            onClick = {
                scope.launch {
                    shareRoastCardAsImage(context, graphicsLayer)
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFD8B4FE), // Light purple
                contentColor = Color(0xFF1E1035)
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Share Roast Card 📤", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

private suspend fun shareRoastCardAsImage(
    context: Context,
    graphicsLayer: GraphicsLayer
) {
    try {
        val imageBitmap = graphicsLayer.toImageBitmap()
        val bitmap = imageBitmap.asAndroidBitmap()

        withContext(Dispatchers.IO) {
            val imagesDir = File(context.cacheDir, "roast_images").apply { mkdirs() }
            val file = File(imagesDir, "roast_card_${System.currentTimeMillis()}.png")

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
                context.startActivity(Intent.createChooser(shareIntent, "Share Roast Card"))
            }
        }
    } catch (e: Exception) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, "Failed to share image: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
