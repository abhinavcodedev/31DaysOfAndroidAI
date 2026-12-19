package com.android.androidai.ui.yaad

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.AndroidAIApplication
import com.android.androidai.Embedder
import com.android.androidai.EmbedderInterface
import com.android.androidai.FallbackEmbedder
import com.android.androidai.LocalModelHelper
import com.android.androidai.NegationExperimentResult
import com.android.androidai.ThresholdEvaluation
import com.android.androidai.data.ai.PhotoResult
import com.android.androidai.data.ai.readPhoto
import com.android.androidai.data.db.Note
import com.android.androidai.data.util.savePhoto
import com.android.androidai.SearchComparisonResult
import com.android.androidai.Yaad
import com.android.androidai.compareSearches
import com.android.androidai.defaultBenchmarkProbes
import com.android.androidai.dot
import com.android.androidai.evaluateNegationExperiment
import com.android.androidai.indexSoon
import com.android.androidai.scorePairs
import com.android.androidai.searchNotes
import com.android.androidai.similarNotes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface YaadUiState {
    data object Idle : YaadUiState
    data object Reading : YaadUiState
    data class Review(
        val note: Note,
        val unsure: List<String>,
        val photoUri: Uri
    ) : YaadUiState
    data object Unreadable : YaadUiState
    data class Error(val reason: String) : YaadUiState
}

class YaadViewModel : ViewModel() {

    private val noteDao by lazy {
        AndroidAIApplication.instance.notesDb.notes()
    }

    val notes: StateFlow<List<Note>> = noteDao.all()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow<YaadUiState>(YaadUiState.Idle)
    val uiState: StateFlow<YaadUiState> = _uiState.asStateFlow()

    // Search and Embedding state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSemanticSearch = MutableStateFlow(true)
    val isSemanticSearch: StateFlow<Boolean> = _isSemanticSearch.asStateFlow()

    private val _selectedNoteForSimilar = MutableStateFlow<Note?>(null)
    val selectedNoteForSimilar: StateFlow<Note?> = _selectedNoteForSimilar.asStateFlow()

    private val _similarNotesList = MutableStateFlow<List<Pair<Note, Float>>>(emptyList())
    val similarNotesList: StateFlow<List<Pair<Note, Float>>> = _similarNotesList.asStateFlow()

    private val _thresholdEval = MutableStateFlow<ThresholdEvaluation?>(null)
    val thresholdEval: StateFlow<ThresholdEvaluation?> = _thresholdEval.asStateFlow()

    private val _negationResult = MutableStateFlow<NegationExperimentResult?>(null)
    val negationResult: StateFlow<NegationExperimentResult?> = _negationResult.asStateFlow()

    private val _recallBenchmarkResult = MutableStateFlow<SearchComparisonResult?>(null)
    val recallBenchmarkResult: StateFlow<SearchComparisonResult?> = _recallBenchmarkResult.asStateFlow()

    // Meaning Lab State
    private val _isModelAvailable = MutableStateFlow(false)
    val isModelAvailable: StateFlow<Boolean> = _isModelAvailable.asStateFlow()

    private val _isLoadingModel = MutableStateFlow(false)
    val isLoadingModel: StateFlow<Boolean> = _isLoadingModel.asStateFlow()

    private val _comparedHistory = MutableStateFlow<List<ComparedPair>>(emptyList())
    val comparedHistory: StateFlow<List<ComparedPair>> = _comparedHistory.asStateFlow()

    private var activeEmbedder: EmbedderInterface = FallbackEmbedder()

    init {
        // Seed initial sample notes if database is empty so semantic search can be tested right away
        viewModelScope.launch(Dispatchers.IO) {
            val existing = noteDao.list()
            if (existing.isEmpty()) {
                val seedNotes = listOf(
                    Note(
                        kind = "invite",
                        title = "Dentist Appointment",
                        text = "Dentist at 5 on Friday for routine checkup and cleaning",
                        date = "2026-12-19",
                        amount = null,
                        todos = "Arrive 10 mins early",
                        photoPath = null
                    ),
                    Note(
                        kind = "bill",
                        title = "Electricity Statement",
                        text = "Electricity bill due on the 18th. Account 9842-1049 Metro Utility",
                        date = "2026-12-18",
                        amount = 64.50,
                        todos = "Pay for the power before Friday",
                        photoPath = null
                    ),
                    Note(
                        kind = "whiteboard",
                        title = "Grocery & Home Items",
                        text = "Buy milk and eggs, butter and fresh bread from market",
                        date = null,
                        amount = null,
                        todos = "Ghar Ka rashan laana hai",
                        photoPath = null
                    ),
                    Note(
                        kind = "whiteboard",
                        title = "Sprint 14 Roadmap",
                        text = "Review pull requests and deploy staging build for QA testing",
                        date = "2026-12-22",
                        amount = null,
                        todos = "Fix the login crash",
                        photoPath = null
                    )
                )
                seedNotes.forEach { noteDao.insert(it) }
            }
        }
    }

    fun initEmbedderIfAvailable(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val models = LocalModelHelper.getAvailableModels(context)
            val modelFile = models.firstOrNull { it.name.contains("embedding", ignoreCase = true) }
            if (modelFile != null && modelFile.exists()) {
                _isLoadingModel.value = true
                try {
                    val litertEmbedder = Embedder(modelFile, context.cacheDir)
                    activeEmbedder = litertEmbedder
                    _isModelAvailable.value = true
                } catch (e: Throwable) {
                    activeEmbedder = FallbackEmbedder()
                    _isModelAvailable.value = false
                } finally {
                    _isLoadingModel.value = false
                }
            } else {
                activeEmbedder = FallbackEmbedder()
                _isModelAvailable.value = false
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSearchMode(semantic: Boolean) {
        _isSemanticSearch.value = semantic
    }

    fun selectNoteForSimilar(note: Note?) {
        _selectedNoteForSimilar.value = note
        if (note == null) {
            _similarNotesList.value = emptyList()
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val fullList = similarNotes(note, notes.value, activeEmbedder)
                _similarNotesList.value = fullList.filter { it.second >= LIMIT }
            } catch (e: Throwable) {
                val fallback = FallbackEmbedder()
                val fullList = similarNotes(note, notes.value, fallback)
                _similarNotesList.value = fullList.filter { it.second >= LIMIT }
            }
        }
    }

    fun compareSentences(textA: String, textB: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val score = try {
                dot(activeEmbedder.forSimilarity(textA), activeEmbedder.forSimilarity(textB))
            } catch (e: Throwable) {
                val fallback = FallbackEmbedder()
                dot(fallback.forSimilarity(textA), fallback.forSimilarity(textB))
            }

            val newPair = ComparedPair(
                textA = textA,
                textB = textB,
                score = score,
                sameMeaning = true
            )

            _comparedHistory.update { old ->
                (listOf(newPair) + old).sortedByDescending { it.score }
            }
        }
    }

    fun toggleSameMeaning(id: Long, same: Boolean) {
        _comparedHistory.update { old ->
            old.map { if (it.id == id) it.copy(sameMeaning = same) else it }
                .sortedByDescending { it.score }
        }
    }

    fun runThresholdEvaluation() {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                _thresholdEval.value = scorePairs(activeEmbedder)
                _negationResult.value = evaluateNegationExperiment(activeEmbedder)
                Yaad.index.catchUp()
                _recallBenchmarkResult.value = compareSearches(defaultBenchmarkProbes, Yaad.index)
            } catch (e: Throwable) {
                val fallback = FallbackEmbedder()
                _thresholdEval.value = scorePairs(fallback)
                _negationResult.value = evaluateNegationExperiment(fallback)
            }
        }
    }

    fun createTempPictureUri(context: Context): Uri {
        val tempFile = File(context.cacheDir, "temp_photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    fun processPhotoUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { YaadUiState.Reading }

            try {
                when (val result = readPhoto(context, uri)) {
                    is PhotoResult.Unreadable -> {
                        _uiState.update { YaadUiState.Unreadable }
                    }
                    is PhotoResult.Read -> {
                        _uiState.update {
                            YaadUiState.Review(
                                note = result.note,
                                unsure = result.unsure,
                                photoUri = uri
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    YaadUiState.Error(e.localizedMessage ?: "Failed to read photo.")
                }
            }
        }
    }

    fun updateReviewNote(note: Note) {
        val currentState = _uiState.value
        if (currentState is YaadUiState.Review) {
            _uiState.update {
                currentState.copy(note = note)
            }
        }
    }

    fun saveNote(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                noteDao.insert(note)
                indexSoon(AndroidAIApplication.instance)
                _uiState.update { YaadUiState.Idle }
            } catch (e: Exception) {
                _uiState.update { YaadUiState.Error("Database save failed: ${e.localizedMessage}") }
            }
        }
    }

    fun discardReview() {
        _uiState.update { YaadUiState.Idle }
    }

    fun retakePhoto() {
        _uiState.update { YaadUiState.Idle }
    }

    fun loadPreset(context: Context, preset: YaadPreset) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val bitmap = YaadPresetGenerator.generatePresetBitmap(preset)
                val photoPath = savePhoto(context, bitmap)
                val uri = Uri.parse("file://$photoPath")
                processPhotoUri(context, uri)
            } catch (e: Exception) {
                _uiState.update { YaadUiState.Error("Failed to generate preset: ${e.localizedMessage}") }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                activeEmbedder.close()
            } catch (_: Throwable) {}
        }
    }
}
