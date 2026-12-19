package com.android.androidai.ui.yaad

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.android.androidai.SearchProbe
import com.android.androidai.data.db.Note

@Composable
fun YaadSearchScreen(
    viewModel: YaadSearchViewModel,
    onNoteClick: (Note) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val query by viewModel.query.collectAsState()
    val filterMode by viewModel.filterMode.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val isIndexing by viewModel.isIndexing.collectAsState()
    val allNotes by viewModel.allNotes.collectAsState()
    val testProbes by viewModel.testProbes.collectAsState()
    val benchmarkReport by viewModel.benchmarkReport.collectAsState()
    val isRunningBenchmark by viewModel.isRunningBenchmark.collectAsState()

    var showTestScreenDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header & Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Yaad Vector Search",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = { showTestScreenDialog = true },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Test my search", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Search Input Field with 300 ms Debounce
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.onQueryChanged(it) },
            placeholder = { Text("Search notes semantically or by keywords...") },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChanged("") }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )

        // Three Filter Chips: Words, Meaning, Both (Default)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = filterMode == SearchFilterMode.BOTH,
                onClick = { viewModel.onFilterModeChanged(SearchFilterMode.BOTH) },
                label = { Text("⚡ Both (Hybrid)", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = if (filterMode == SearchFilterMode.BOTH) {
                    { Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else null
            )

            FilterChip(
                selected = filterMode == SearchFilterMode.MEANING,
                onClick = { viewModel.onFilterModeChanged(SearchFilterMode.MEANING) },
                label = { Text("✨ Meaning", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = if (filterMode == SearchFilterMode.MEANING) {
                    { Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else null
            )

            FilterChip(
                selected = filterMode == SearchFilterMode.WORDS,
                onClick = { viewModel.onFilterModeChanged(SearchFilterMode.WORDS) },
                label = { Text("🔤 Words", style = MaterialTheme.typography.labelMedium) }
            )
        }

        // Indexing Banner
        if (isIndexing) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Indexing your notes…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Search Loading Line
        if (isSearching) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Results or Empty State
        if (query.isNotBlank() && searchResults.isEmpty() && !isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nothing close to that. Try other words.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = searchResults,
                    key = { it.note.id }
                ) { item ->
                    SearchResultCard(
                        item = item,
                        onClick = { onNoteClick(item.note) }
                    )
                }
            }
        }
    }

    // Test My Search Dialog Screen
    if (showTestScreenDialog) {
        TestSearchDialog(
            testProbes = testProbes,
            allNotes = allNotes,
            benchmarkReport = benchmarkReport,
            isRunning = isRunningBenchmark,
            onAddProbe = { q, id -> viewModel.addTestProbe(q, id) },
            onRunBenchmark = { viewModel.runBenchmark() },
            onDismiss = { showTestScreenDialog = false }
        )
    }
}

@Composable
fun SearchResultCard(
    item: SearchResultItem,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                item.note.date?.let { dateStr ->
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = item.bestChunkText,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 2.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Text(
                text = "meaning %.2f · %d words".format(item.cosine, item.wordCount),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun TestSearchDialog(
    testProbes: List<SearchProbe>,
    allNotes: List<Note>,
    benchmarkReport: SearchBenchmarkReport?,
    isRunning: Boolean,
    onAddProbe: (String, Long) -> Unit,
    onRunBenchmark: () -> Unit,
    onDismiss: () -> Unit
) {
    var newQuestion by remember { mutableStateOf("") }
    var selectedNote by remember { mutableStateOf<Note?>(allNotes.firstOrNull()) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🧪 Test My Search (Recall@5)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Add Probe Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "Add Test Question", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)

                        OutlinedTextField(
                            value = newQuestion,
                            onValueChange = { newQuestion = it },
                            placeholder = { Text("Type test question...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Box {
                            OutlinedButton(
                                onClick = { dropdownExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = selectedNote?.let { "Expected: ${it.title}" } ?: "Select Expected Note",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                allNotes.forEach { note ->
                                    DropdownMenuItem(
                                        text = { Text(note.title) },
                                        onClick = {
                                            selectedNote = note
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                selectedNote?.let { note ->
                                    if (newQuestion.isNotBlank()) {
                                        onAddProbe(newQuestion, note.id)
                                        newQuestion = ""
                                    }
                                }
                            },
                            enabled = newQuestion.isNotBlank() && selectedNote != null,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save Question")
                        }
                    }
                }

                // Run Benchmark Button
                Button(
                    onClick = onRunBenchmark,
                    enabled = !isRunning && testProbes.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Running Search Benchmark...")
                    } else {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Recall@5 Benchmark (${testProbes.size} questions)")
                    }
                }

                // Benchmark Report Table
                benchmarkReport?.let { report ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "📊 Recall@5 & Latency Benchmark Table", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)

                            HorizontalDivider()

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "Strategy", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(text = "Recall@5", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                Text(text = "Latency (ms)", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                            }

                            HorizontalDivider()

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "🔤 Words", modifier = Modifier.weight(1f))
                                Text(text = "%.0f%%".format(report.wordsResult.recallAt5 * 100), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                Text(text = "${report.wordsResult.latencyMs} ms", modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "✨ Meaning", modifier = Modifier.weight(1f))
                                Text(text = "%.0f%%".format(report.meaningResult.recallAt5 * 100), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                Text(text = "${report.meaningResult.latencyMs} ms", modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "⚡ Both (RRF)", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(text = "%.0f%%".format(report.bothResult.recallAt5 * 100), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                Text(text = "${report.bothResult.latencyMs} ms", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                            }
                        }
                    }

                    // Failed Questions List
                    if (report.failedQuestions.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "❌ Failed Questions (${report.failedQuestions.size})",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.titleSmall
                                )

                                report.failedQuestions.forEach { failed ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(text = "• Q: \"${failed.question}\"", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                        Text(text = "  Expected: ${failed.expectedNoteTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                        Text(
                                            text = "  Top 5 matches: ${failed.topHitsTitles.ifEmpty { listOf("None") }.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
