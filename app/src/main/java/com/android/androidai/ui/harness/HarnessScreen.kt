package com.android.androidai.ui.harness

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.androidai.Row
import com.android.androidai.rows
import java.util.Locale

@Composable
fun HarnessScreen(
    viewModel: HarnessViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    // Keep screen on while running benchmark
    DisposableEffect(uiState.isRunning) {
        if (uiState.isRunning) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    HarnessContent(
        uiState = uiState,
        onToggleFile = { viewModel.toggleFileSelection(it) },
        onToggleCloud = { viewModel.toggleCloudSelection() },
        onRunsChanged = { viewModel.setRunsPerTask(it) },
        onStartHarness = { viewModel.startHarness() },
        onStopHarness = { viewModel.stopHarness() },
        onCopyCsv = { viewModel.copyCsvToClipboard() },
        onShareCsv = { viewModel.shareCsv() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarnessContent(
    uiState: HarnessUiState,
    onToggleFile: (String) -> Unit = {},
    onToggleCloud: () -> Unit = {},
    onRunsChanged: (Int) -> Unit = {},
    onStartHarness: () -> Unit = {},
    onStopHarness: () -> Unit = {},
    onCopyCsv: () -> Unit = {},
    onShareCsv: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Inference Harness",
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
            // Engine Selection Card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Select Engines",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Local Device Engines
                    uiState.availableModelFiles.forEach { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = uiState.selectedFileNames.contains(file.name),
                                onCheckedChange = { onToggleFile(file.name) },
                                enabled = !uiState.isRunning
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Device · ${file.nameWithoutExtension}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${file.length() / 1_000_000} MB (.litertlm)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }

                    // Cloud Engine
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = uiState.includeCloud,
                            onCheckedChange = { onToggleCloud() },
                            enabled = !uiState.isRunning
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Cloud · gemini-3.5-flash-lite",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Firebase AI Logic (GenerativeBackend.googleAI)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Runs per task stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Runs per task",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = { onRunsChanged(uiState.runsPerTask - 1) },
                                enabled = !uiState.isRunning && uiState.runsPerTask > 3
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease runs")
                            }
                            Text(
                                text = "${uiState.runsPerTask}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            IconButton(
                                onClick = { onRunsChanged(uiState.runsPerTask + 1) },
                                enabled = !uiState.isRunning && uiState.runsPerTask < 10
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase runs")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action buttons (Run / Stop)
                    if (uiState.isRunning) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = uiState.currentStepText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onStopHarness,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Stop Harness")
                            }
                        }
                    } else {
                        Button(
                            onClick = onStartHarness,
                            enabled = uiState.selectedFileNames.isNotEmpty() || uiState.includeCloud,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Run Harness")
                        }
                    }
                }
            }

            // Results Section
            if (uiState.reports.isNotEmpty()) {
                // Cold start card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Engine Cold Start (prepare)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        uiState.reports.forEach { report ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = report.engine,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${report.prepareMs} ms",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // CSV Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyCsv,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy CSV")
                    }
                    OutlinedButton(
                        onClick = onShareCsv,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share CSV")
                    }
                }

                // Grouped Task Tables
                val allRows = uiState.reports.flatMap { it.rows() }
                val taskGroups = allRows.groupBy { it.task }

                taskGroups.forEach { (taskName, rows) ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Task: $taskName",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            HarnessTaskTable(rows = rows)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HarnessTaskTable(rows: List<Row>) {
    // Find best total median (lowest value among non-nulls)
    val bestTotalMedian = rows.mapNotNull { it.totalMedian }.minOrNull()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .width(maxOf(420.dp, 130.dp * (rows.size + 1)))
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
                HarnessTableCell(text = "Engine", weight = 1.8f, isHeader = true)
                HarnessTableCell(text = "1st Token (med/p90)", weight = 1.6f, isHeader = true)
                HarnessTableCell(text = "Speed (tok/s)", weight = 1.3f, isHeader = true)
                HarnessTableCell(text = "Total (med)", weight = 1.3f, isHeader = true)
                HarnessTableCell(text = "Errors", weight = 1.0f, isHeader = true)
            }

            // Engine Rows
            rows.forEach { row ->
                val isBest = bestTotalMedian != null && row.totalMedian == bestTotalMedian

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        .background(
                            if (isBest) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.surface
                        )
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ttftText = if (row.ttftMedian != null) {
                        "${row.ttftMedian} / ${row.ttftP90 ?: "-"} ms"
                    } else "N/A"

                    val speedText = if (row.tpsMedian != null) {
                        String.format(Locale.US, "%.1f", row.tpsMedian)
                    } else "N/A"

                    val totalText = if (row.totalMedian != null) {
                        "${row.totalMedian} ms"
                    } else "N/A"

                    val errorText = "${row.errors}/${row.runs}"

                    HarnessTableCell(text = row.engine, weight = 1.8f, isBest = isBest)
                    HarnessTableCell(text = ttftText, weight = 1.6f, isBest = isBest)
                    HarnessTableCell(text = speedText, weight = 1.3f, isBest = isBest)
                    HarnessTableCell(text = totalText, weight = 1.3f, isBest = isBest)
                    HarnessTableCell(text = errorText, weight = 1.0f, isBest = isBest)
                }
            }
        }
    }
}

@Composable
fun RowScope.HarnessTableCell(
    text: String,
    weight: Float,
    isHeader: Boolean = false,
    isBest: Boolean = false
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .padding(2.dp)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            fontWeight = when {
                isHeader || isBest -> FontWeight.Bold
                else -> FontWeight.Normal
            },
            fontSize = if (isHeader) 11.sp else 12.sp,
            color = when {
                isBest -> MaterialTheme.colorScheme.primary
                isHeader -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
