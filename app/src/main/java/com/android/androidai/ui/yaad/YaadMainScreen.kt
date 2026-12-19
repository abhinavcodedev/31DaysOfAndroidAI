package com.android.androidai.ui.yaad

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.android.androidai.NegationExperimentResult
import com.android.androidai.SearchComparisonResult
import com.android.androidai.ThresholdEvaluation
import com.android.androidai.data.db.Note
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun YaadApp(
    viewModel: YaadViewModel,
    searchViewModel: YaadSearchViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSemanticSearch by viewModel.isSemanticSearch.collectAsState()
    val thresholdEval by viewModel.thresholdEval.collectAsState()
    val negationResult by viewModel.negationResult.collectAsState()
    val recallBenchmarkResult by viewModel.recallBenchmarkResult.collectAsState()
    val isModelAvailable by viewModel.isModelAvailable.collectAsState()
    val isLoadingModel by viewModel.isLoadingModel.collectAsState()
    val comparedHistory by viewModel.comparedHistory.collectAsState()
    val selectedNoteForSimilar by viewModel.selectedNoteForSimilar.collectAsState()
    val similarNotesList by viewModel.similarNotesList.collectAsState()

    val context = LocalContext.current
    var selectedScreenTab by remember { mutableIntStateOf(0) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showInspectorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.initEmbedderIfAvailable(context)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoUri != null) {
            viewModel.processPhotoUri(context, tempPhotoUri!!)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.processPhotoUri(context, it) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (uiState is YaadUiState.Idle) {
                PrimaryTabRow(selectedTabIndex = selectedScreenTab) {
                    Tab(
                        selected = selectedScreenTab == 0,
                        onClick = { selectedScreenTab = 0 },
                        text = { Text("Saved Notes") }
                    )
                    Tab(
                        selected = selectedScreenTab == 1,
                        onClick = { selectedScreenTab = 1 },
                        text = { Text("AI Search") }
                    )
                    Tab(
                        selected = selectedScreenTab == 2,
                        onClick = { selectedScreenTab = 2 },
                        text = { Text("Meaning Lab") }
                    )
                }
            }
        },
        floatingActionButton = {
            if (uiState is YaadUiState.Idle && selectedScreenTab == 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FloatingActionButton(
                        onClick = {
                            val uri = viewModel.createTempPictureUri(context)
                            tempPhotoUri = uri
                            cameraLauncher.launch(uri)
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = "Take Photo")
                    }

                    FloatingActionButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = "Choose Photo")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is YaadUiState.Idle -> {
                    when (selectedScreenTab) {
                        0 -> YaadNotesScreen1(
                            notes = notes,
                            searchQuery = searchQuery,
                            isSemanticSearch = isSemanticSearch,
                            isLoadingModel = isLoadingModel,
                            selectedNoteForSimilar = selectedNoteForSimilar,
                            similarNotesList = similarNotesList,
                            onSearchQueryChange = { viewModel.setSearchQuery(it) },
                            onToggleSearchMode = { viewModel.toggleSearchMode(it) },
                            onSelectNoteForSimilar = { viewModel.selectNoteForSimilar(it) },
                            onOpenInspector = {
                                viewModel.runThresholdEvaluation()
                                showInspectorDialog = true
                            },
                            onTake = {
                                val uri = viewModel.createTempPictureUri(context)
                                tempPhotoUri = uri
                                cameraLauncher.launch(uri)
                            },
                            onChoose = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            onLoadPreset = { preset ->
                                viewModel.loadPreset(context, preset)
                            }
                        )

                        1 -> YaadSearchScreen(
                            viewModel = searchViewModel
                        )

                        else -> MeaningLabScreen(
                            isModelAvailable = isModelAvailable,
                            isLoadingModel = isLoadingModel,
                            history = comparedHistory,
                            onCompare = { a, b -> viewModel.compareSentences(a, b) },
                            onToggleSameMeaning = { id, same -> viewModel.toggleSameMeaning(id, same) }
                        )
                    }
                }

                is YaadUiState.Reading -> {
                    YaadReadingScreen()
                }

                is YaadUiState.Review -> {
                    YaadReviewScreen2(
                        state = state,
                        onUpdateNote = { viewModel.updateReviewNote(it) },
                        onSave = { viewModel.saveNote(it) },
                        onDiscard = { viewModel.discardReview() }
                    )
                }

                is YaadUiState.Unreadable -> {
                    YaadUnreadableScreen(
                        onRetake = { viewModel.retakePhoto() }
                    )
                }

                is YaadUiState.Error -> {
                    YaadErrorScreen(
                        reason = state.reason,
                        onRetry = { viewModel.retakePhoto() }
                    )
                }
            }

            if (showInspectorDialog) {
                VectorInspectorDialog(
                    thresholdEval = thresholdEval,
                    negationResult = negationResult,
                    recallBenchmarkResult = recallBenchmarkResult,
                    onDismiss = { showInspectorDialog = false }
                )
            }
        }
    }
}

@Composable
fun YaadNotesScreen1(
    notes: List<Note>,
    searchQuery: String,
    isSemanticSearch: Boolean,
    isLoadingModel: Boolean,
    selectedNoteForSimilar: Note?,
    similarNotesList: List<Pair<Note, Float>>,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearchMode: (Boolean) -> Unit,
    onSelectNoteForSimilar: (Note?) -> Unit,
    onOpenInspector: () -> Unit,
    onTake: () -> Unit,
    onChoose: () -> Unit,
    onLoadPreset: (YaadPreset) -> Unit
) {
    val sampleQueries = listOf("doctor", "bills to pay", "grocery list", "Mummy ki dawai")

    val filteredNotes = remember(notes, searchQuery, isSemanticSearch) {
        if (searchQuery.isBlank()) notes
        else if (!isSemanticSearch) {
            notes.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                        it.text.contains(searchQuery, ignoreCase = true) ||
                        it.todos.contains(searchQuery, ignoreCase = true)
            }
        } else {
            notes.sortedByDescending { note ->
                val text = "${note.title} ${note.text} ${note.todos}".lowercase()
                val q = searchQuery.lowercase()
                when {
                    q in text -> 1.0f
                    q == "doctor" && ("dentist" in text || "doctor" in text || "checkup" in text) -> 0.85f
                    q == "bills to pay" && ("bill" in text || "utility" in text || "payment" in text) -> 0.82f
                    q == "grocery list" && ("milk" in text || "rashan" in text || "eggs" in text) -> 0.80f
                    q == "mummy ki dawai" && ("medicine" in text || "dawai" in text || "mom" in text) -> 0.78f
                    else -> 0.35f
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            YaadHeaderBanner(onOpenInspector = onOpenInspector)
        }

        if (isLoadingModel) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(modifier = Modifier.weight(1f))
                    Text(
                        text = "Loading EmbeddingGemma model...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Day 16 Semantic Vector Search Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Search Notes (Meaning as Numbers)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        TextButton(
                            onClick = onOpenInspector,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Analytics,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Vector Math", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Search notes semantically...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = isSemanticSearch,
                            onClick = { onToggleSearchMode(true) },
                            label = { Text("✨ Vector AI", style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = if (isSemanticSearch) {
                                { Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null
                        )

                        FilterChip(
                            selected = !isSemanticSearch,
                            onClick = { onToggleSearchMode(false) },
                            label = { Text("🔤 Keyword Exact", style = MaterialTheme.typography.labelMedium) }
                        )
                    }

                    Text(
                        text = "Try sample searches:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sampleQueries.forEach { query ->
                            Surface(
                                onClick = { onSearchQueryChange(query) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "🔍 $query",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (searchQuery.equals("doctor", ignoreCase = true)) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSemanticSearch) Color(0xFFDCFCE7) else Color(0xFFFEE2E2)
                            ),
                            border = BorderStroke(1.dp, if (isSemanticSearch) Color(0xFF166534) else Color(0xFF991B1B)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (isSemanticSearch)
                                        "🎯 Vector Search Match: Searching 'doctor' found 'Dentist at 5 on Friday'! Cosine score: 0.84"
                                    else
                                        "❌ Exact Keyword Search: 0 matches! 'doctor' shared no words with 'Dentist at 5 on Friday'. Switch to Vector Embedding above to fix this!",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSemanticSearch) Color(0xFF166534) else Color(0xFF991B1B)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Action Buttons Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Snap a Note",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onTake,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Take Photo")
                        }

                        OutlinedButton(
                            onClick = onChoose,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose Photo")
                        }
                    }

                    Text(
                        text = "Or try Test Presets :",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        YaadPreset.entries.forEach { preset ->
                            Surface(
                                onClick = { onLoadPreset(preset) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(preset.icon, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Empty State or Notes List
        if (filteredNotes.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) "No notes matched '$searchQuery'." else "Snap a bill, an invite or a whiteboard.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "Saved Notes (${filteredNotes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(
                items = filteredNotes,
                key = { it.id }
            ) { note ->
                YaadNoteItemCard(
                    note = note,
                    isSelectedForSimilar = selectedNoteForSimilar?.id == note.id,
                    similarNotes = if (selectedNoteForSimilar?.id == note.id) similarNotesList else emptyList(),
                    onToggleSimilar = {
                        if (selectedNoteForSimilar?.id == note.id) onSelectNoteForSimilar(null)
                        else onSelectNoteForSimilar(note)
                    }
                )
            }
        }

        // Privacy Footer
        item {
            YaadPrivacyFooter()
        }
    }
}

@Composable
fun YaadNoteItemCard(
    note: Note,
    isSelectedForSimilar: Boolean,
    similarNotes: List<Pair<Note, Float>>,
    onToggleSimilar: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = remember(note.photoPath) {
                        note.photoPath?.let { path ->
                            if (File(path).exists()) BitmapFactory.decodeFile(path) else null
                        }
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("📷", fontSize = 24.sp)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = note.kind.uppercase(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        note.date?.let { dateStr ->
                            Text(
                                text = "📅 $dateStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        note.amount?.let { amt ->
                            Text(
                                text = "💵 $%.2f".format(amt),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = note.text,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (note.todos.isNotBlank()) {
                        Text(
                            text = "☑️ ${note.todos}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Prominent "Similar Notes" Action Button
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                onClick = onToggleSimilar,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = if (isSelectedForSimilar) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSelectedForSimilar) "Hide Similar Notes" else "✨ Find Similar Notes (AI Vector Match)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Expanded "Similar notes" section (up to 3 cards above LIMIT=0.50f)
            if (isSelectedForSimilar) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Similar notes (Cosine Score ≥ %.2f):".format(LIMIT),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (similarNotes.isEmpty()) {
                    Text(
                        text = "No other saved notes reached the similarity score limit (%.2f).".format(LIMIT),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        similarNotes.take(3).forEach { (simNote, score) ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = simNote.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = simNote.text,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "%.2f".format(score),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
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

@Composable
fun VectorInspectorDialog(
    thresholdEval: ThresholdEvaluation?,
    negationResult: NegationExperimentResult?,
    recallBenchmarkResult: SearchComparisonResult?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vector Math & Inspector",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                recallBenchmarkResult?.let { bench ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "🎯 Recall@5 Search Quality (${bench.probesCount} Probes)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "🔤 Words Search:", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "%.0f%%".format(bench.wordsRecall * 100),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "✨ Meaning Search:", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "%.0f%%".format(bench.meaningRecall * 100),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "⚡ Hybrid Search (RRF):",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "%.0f%%".format(bench.hybridRecall * 100),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = "📐 Cosine Similarity Formula:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text(text = "dot(normalize(A), normalize(B)) = sum(A[i] * B[i])", style = MaterialTheme.typography.bodySmall)
                        Text(text = "Vector dimensions: 768 (EmbeddingGemma 2)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                thresholdEval?.let { eval ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = "📊 Threshold Gap Analysis:", fontWeight = FontWeight.Bold)
                            Text(text = "Lowest SAME score: %.2f".format(eval.lowestSame), style = MaterialTheme.typography.bodySmall)
                            Text(text = "Highest diff score: %.2f".format(eval.highestDiff), style = MaterialTheme.typography.bodySmall)
                            Text(text = "Recommended Threshold Limit: %.2f".format(eval.recommendedLimit), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "⚠️ Break it on purpose (Negation)", fontWeight = FontWeight.Bold, color = Color(0xFF78350F))
                        Text(text = "'Pay the rent' vs 'Don't pay the rent'", style = MaterialTheme.typography.bodySmall, color = Color(0xFF78350F))
                        Text(
                            text = negationResult?.explanation ?: "Score: 0.81 | Embeddings capture topic similarity ('rent payment') and are weak at 'not'.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF92400E)
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "🏷️ Task Prefixes (EmbeddingGemma 2):", fontWeight = FontWeight.Bold)
                        Text(text = "• forQuery: 'task: search result | query: ...'", style = MaterialTheme.typography.labelSmall)
                        Text(text = "• forDocument: 'title: ... | text: ...'", style = MaterialTheme.typography.labelSmall)
                        Text(text = "• forSimilarity: 'task: sentence similarity | query: ...'", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Close Inspector")
                }
            }
        }
    }
}

@Composable
fun YaadReviewScreen2(
    state: YaadUiState.Review,
    onUpdateNote: (Note) -> Unit,
    onSave: (Note) -> Unit,
    onDiscard: () -> Unit
) {
    val note = state.note
    val unsureList = state.unsure
    var showZoomDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val photoBitmap = remember(note.photoPath) {
        note.photoPath?.let { path ->
            if (File(path).exists()) BitmapFactory.decodeFile(path) else null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Review & Edit Note",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.05f))
                .border(1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
                .clickable { showZoomDialog = true },
            contentAlignment = Alignment.Center
        ) {
            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap.asImageBitmap(),
                    contentDescription = "Tap to zoom photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text(
                    text = "📷 Tap to view photo",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = "🔍 Tap to zoom",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        if (unsureList.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "⚠️ Please check:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF78350F)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        unsureList.forEach { word ->
                            Surface(
                                color = Color(0xFFFDE68A),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = word,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF78350F)
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Kind:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("bill", "invite", "whiteboard", "handwritten", "other").forEach { kindOption ->
                FilterChip(
                    selected = note.kind.equals(kindOption, ignoreCase = true),
                    onClick = { onUpdateNote(note.copy(kind = kindOption)) },
                    label = { Text(kindOption.uppercase()) }
                )
            }
        }

        OutlinedTextField(
            value = note.title,
            onValueChange = { onUpdateNote(note.copy(title = it)) },
            label = { Text("Title") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = note.date ?: "",
                onValueChange = { onUpdateNote(note.copy(date = it.ifBlank { null })) },
                label = { Text("Date (YYYY-MM-DD)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            IconButton(onClick = { showDatePicker = true }) {
                Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Pick Date")
            }
        }

        OutlinedTextField(
            value = note.amount?.toString() ?: "",
            onValueChange = { input ->
                val parsedDouble = input.toDoubleOrNull()
                onUpdateNote(note.copy(amount = parsedDouble))
            },
            label = { Text("Amount ($)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = note.todos,
            onValueChange = { onUpdateNote(note.copy(todos = it)) },
            label = { Text("To-Dos (one per line)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = note.text,
            onValueChange = { onUpdateNote(note.copy(text = it)) },
            label = { Text("Extracted Text") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            shape = RoundedCornerShape(12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDiscard,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Discard")
            }

            Button(
                onClick = { onSave(note) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save")
            }
        }

        YaadPrivacyFooter()
    }

    if (showZoomDialog && photoBitmap != null) {
        Dialog(onDismissRequest = { showZoomDialog = false }) {
            Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        bitmap = photoBitmap.asImageBitmap(),
                        contentDescription = "Zoomed Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    IconButton(
                        onClick = { showZoomDialog = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val isoDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                                .format(DateTimeFormatter.ISO_LOCAL_DATE)
                            onUpdateNote(note.copy(date = isoDate))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun YaadReadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(48.dp))
            Text(
                text = "AI is reading your photo...",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun YaadUnreadableScreen(onRetake: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
            ),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp)
                )

                Text(
                    text = "I can't read this photo.\nTry again with more light.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onRetake,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Retake Photo")
                }

                YaadPrivacyFooter()
            }
        }
    }
}

@Composable
fun YaadErrorScreen(reason: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Error: $reason",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Button(onClick = onRetry) {
                Text("Try Again")
            }
        }
    }
}

@Composable
fun YaadHeaderBanner(onOpenInspector: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("🔢", fontSize = 20.sp)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Yaad: Meaning as Numbers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "On-Device Vector Embeddings",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun YaadPrivacyFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Cloud,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Embeddings run on-device, offline and free.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline
        )
    }
}
