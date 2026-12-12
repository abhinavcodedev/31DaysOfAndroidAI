package com.android.androidai.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.android.androidai.DeviceFacts
import com.android.androidai.Fit
import com.android.androidai.LocalModel
import com.android.androidai.NanoStatus
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanRunAiScreen(
    viewModel: CanRunAiViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val graphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.loadDiagnostics(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Can My Phone Run AI?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "31 DAYS OF ANDROID AI · DAY 8",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Card
            uiState.deviceFacts?.let { facts ->
                HeaderCard(facts = facts)
                StatTilesRow(facts = facts)
            }

            // Gemini Nano Badge Section
            GeminiNanoBadgeSection(
                status = uiState.nanoStatus,
                isChecking = uiState.isCheckingNano
            )

            // Catalogue List
            CatalogueListSection(modelFitList = uiState.modelFitList)

            // Footer Rule of Thumb
            Text(
                text = "Rule of thumb: model + KV cache ≈ 1.3 × file size; one app should use at most about a third of RAM.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )

            HorizontalDivider()

            // Report Card to Share
            uiState.deviceFacts?.let { facts ->
                ReportCardSection(
                    facts = facts,
                    nanoStatus = uiState.nanoStatus,
                    isCheckingNano = uiState.isCheckingNano,
                    biggestFittingModel = uiState.biggestFittingModel,
                    graphicsLayer = graphicsLayer,
                    onShareClick = {
                        scope.launch {
                            shareReportCard(context, graphicsLayer)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun HeaderCard(facts: DeviceFacts) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = facts.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = facts.chip,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
            Text(
                text = "Android ${facts.android} (API ${facts.android})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun StatTilesRow(facts: DeviceFacts) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatTile(
            title = "Total RAM",
            value = "%.1f GB".format(facts.totalRamGb),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            title = "Free RAM",
            value = "%.1f GB".format(facts.freeRamGb),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            title = "Free Storage",
            value = "%.1f GB".format(facts.freeStorageGb),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun StatTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun GeminiNanoBadgeSection(
    status: NanoStatus?,
    isChecking: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "AICore Gemini Nano Status",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isChecking) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = "Checking AICore Gemini Nano status...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else if (status != null) {
                NanoBadge(status = status)
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun NanoBadge(status: NanoStatus) {
    val (bgColor, textColor, text) = when (status) {
        NanoStatus.AVAILABLE -> Triple(
            Color(0xFFE8F5E9),
            Color(0xFF2E7D32),
            "AVAILABLE"
        )
        NanoStatus.DOWNLOADABLE -> Triple(
            Color(0xFFFFF8E1),
            Color(0xFFF57F17),
            "DOWNLOADABLE"
        )
        NanoStatus.DOWNLOADING -> Triple(
            Color(0xFFFFF8E1),
            Color(0xFFF57F17),
            "DOWNLOADING"
        )
        NanoStatus.UNAVAILABLE -> Triple(
            Color(0xFFF5F5F5),
            Color(0xFF616161),
            "UNAVAILABLE"
        )
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.border(1.dp, textColor.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(textColor, CircleShape)
            )
            Text(
                text = "Gemini Nano: $text",
                color = textColor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CatalogueListSection(modelFitList: List<ModelFitItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Model Fits Catalogue",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        modelFitList.forEach { item ->
            ModelFitRow(item = item)
        }
    }
}

@Composable
fun ModelFitRow(item: ModelFitItem) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.model.name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "File size: %.2f GB".format(item.model.fileGb),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = item.model.measured,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }

            FitChip(fit = item.fit)
        }
    }
}

@Composable
fun FitChip(fit: Fit) {
    val (bgColor, textColor, label) = when (fit) {
        Fit.FITS -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), "Fits")
        Fit.TIGHT -> Triple(Color(0xFFFFF8E1), Color(0xFFF57F17), "Tight")
        Fit.NO_ROOM -> Triple(Color(0xFFFFEBEE), Color(0xFFC62828), "No room")
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
fun ReportCardSection(
    facts: DeviceFacts,
    nanoStatus: NanoStatus?,
    isCheckingNano: Boolean,
    biggestFittingModel: LocalModel?,
    graphicsLayer: GraphicsLayer,
    onShareClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Shareable Report Card",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Capture Target Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF1E293B), // Dark Slate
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Device Name & Chip
                Column {
                    Text(
                        text = facts.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${facts.chip} · Android ${facts.android}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }

                HorizontalDivider(color = Color(0xFF334155))

                // Gemini Nano Badge inside Report Card
                if (isCheckingNano) {
                    Text(
                        text = "Checking Gemini Nano status...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                } else if (nanoStatus != null) {
                    NanoBadge(status = nanoStatus)
                }

                // Biggest Fitting Model
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Biggest Model That Fits:",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = biggestFittingModel?.let { "${it.name} (${"%.2f GB".format(it.fileGb)})" } ?: "None (Insufficient RAM)",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (biggestFittingModel != null) Color(0xFF4ADE80) else Color(0xFFF87171)
                    )
                }

                HorizontalDivider(color = Color(0xFF334155))

                // Footer Line
                Text(
                    text = "Checked by my own AI app · #31DaysOfAndroidAI",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }

        // Share Button
        Button(
            onClick = onShareClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = "Share Report Card 📤",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

private suspend fun shareReportCard(
    context: Context,
    graphicsLayer: GraphicsLayer
) {
    try {
        val imageBitmap = graphicsLayer.toImageBitmap()
        val bitmap = imageBitmap.asAndroidBitmap()

        withContext(Dispatchers.IO) {
            val imagesDir = File(context.cacheDir, "report_cards").apply { mkdirs() }
            val file = File(imagesDir, "report_card_${System.currentTimeMillis()}.png")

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
                context.startActivity(Intent.createChooser(shareIntent, "Share Report Card"))
            }
        }
    } catch (e: Exception) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, "Failed to share report card: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
