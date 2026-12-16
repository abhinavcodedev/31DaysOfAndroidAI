package com.android.androidai.ui.bench

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.androidai.Bench
import java.util.Locale

@Composable
fun ModelBenchScreen(
    viewModel: ModelBenchViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    ModelBenchContent(
        uiState = uiState,
        onToggleFile = { viewModel.toggleFileSelection(it) },
        onRunBenchmark = { viewModel.runBenchmark() },
        onCopyResults = { viewModel.copyResultsToClipboard() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelBenchContent(
    uiState: ModelBenchUiState,
    onToggleFile: (String) -> Unit = {},
    onRunBenchmark: () -> Unit = {},
    onCopyResults: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Model Bench",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "31 DAYS OF ANDROID AI",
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
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Instruction card if fewer than 2 models found
            if (uiState.availableFiles.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "No model files found",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Download a model in On-Device Chat or push via ADB:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp)),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = uiState.adbCommand,
                                modifier = Modifier.padding(8.dp),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else if (uiState.availableFiles.size == 1) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "1 model available. You can benchmark it, or add another model to compare side-by-side.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Model Selection Card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Available Model Files (.litertlm)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (uiState.availableFiles.isEmpty()) {
                        Text(
                            text = "No .litertlm files found in external files dir.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    } else {
                        uiState.availableFiles.forEach { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = uiState.selectedFileNames.contains(file.name),
                                    onCheckedChange = { onToggleFile(file.name) },
                                    enabled = !uiState.isBenchmarking
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${file.length() / 1_000_000} MB",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onRunBenchmark,
                        enabled = !uiState.isBenchmarking && uiState.selectedFileNames.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Bench")
                    }

                    if (uiState.isBenchmarking) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = uiState.currentStatusText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Failed models info
            if (uiState.failedModels.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Load Failures / Out of Memory",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        uiState.failedModels.forEach { err ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "• $err",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Results Section
            if (uiState.results.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Benchmark Results",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(onClick = onCopyResults) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy results")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        ResultsTable(results = uiState.results)

                        if (uiState.summaryText != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp)),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = uiState.summaryText,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResultsTable(results: List<Bench>) {
    val bestFileMb = results.minOfOrNull { it.fileMb }
    val bestLoadMs = results.minOfOrNull { it.loadMs }
    val bestRamMb = results.minOfOrNull { it.ramMb }
    val bestPassed = results.maxOfOrNull { it.passed }
    val bestSpeed = results.maxOfOrNull { it.tokensPerSecond }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .width(maxOf(360.dp, 125.dp * (results.size + 1)))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(8.dp)
                )
                .clip(RoundedCornerShape(8.dp))
        ) {
            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableCell(text = "Metric", weight = 1.2f, isHeader = true)
                results.forEach { bench ->
                    TableCell(text = bench.name, weight = 1.5f, isHeader = true)
                }
            }

            // Row 1: File Size
            TableRow(
                label = "File Size",
                values = results.map { "${it.fileMb} MB" },
                bestIndices = results.indices.filter { results[it].fileMb == bestFileMb }.toSet()
            )

            // Row 2: Backend
            TableRow(
                label = "Backend",
                values = results.map { it.backend },
                bestIndices = emptySet<Int>()
            )

            // Row 3: Load Time
            TableRow(
                label = "Load Time",
                values = results.map { "${String.format(Locale.US, "%,d", it.loadMs)} ms" },
                bestIndices = results.indices.filter { results[it].loadMs == bestLoadMs }.toSet()
            )

            // Row 4: Peak Memory
            TableRow(
                label = "Peak Memory",
                values = results.map { "${it.ramMb} MB" },
                bestIndices = results.indices.filter { results[it].ramMb == bestRamMb }.toSet()
            )

            // Row 5: Probes Passed
            TableRow(
                label = "Probes Passed",
                values = results.map { "${it.passed}/${it.total}" },
                bestIndices = results.indices.filter { results[it].passed == bestPassed }.toSet()
            )

            // Row 6: Speed
            TableRow(
                label = "Speed",
                values = results.map { "${String.format(Locale.US, "%.1f", it.tokensPerSecond)} tok/s" },
                bestIndices = results.indices.filter { results[it].tokensPerSecond == bestSpeed }.toSet()
            )
        }
    }
}

@Composable
fun TableRow(
    label: String,
    values: List<String>,
    bestIndices: Set<Int>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableCell(text = label, weight = 1.2f, isHeader = false, isLabel = true)
        values.forEachIndexed { index, valText ->
            val isBest = bestIndices.contains(index)
            TableCell(
                text = valText,
                weight = 1.5f,
                isHeader = false,
                isBest = isBest
            )
        }
    }
}

@Composable
fun RowScope.TableCell(
    text: String,
    weight: Float,
    isHeader: Boolean = false,
    isLabel: Boolean = false,
    isBest: Boolean = false
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .padding(2.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(
                if (isBest) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
            )
            .padding(vertical = 4.dp, horizontal = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            fontWeight = when {
                isHeader || isBest -> FontWeight.Bold
                isLabel -> FontWeight.Medium
                else -> FontWeight.Normal
            },
            fontSize = if (isHeader) 12.sp else 13.sp,
            color = when {
                isBest -> MaterialTheme.colorScheme.onPrimaryContainer
                isHeader -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
