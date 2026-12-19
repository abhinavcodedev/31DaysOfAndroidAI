package com.android.androidai.ui.yaad

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.androidai.Hit
import com.android.androidai.SearchProbe
import com.android.androidai.Yaad
import com.android.androidai.data.db.Note
import com.android.androidai.defaultBenchmarkProbes
import com.android.androidai.recallAt5
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.system.measureTimeMillis

enum class SearchFilterMode {
    WORDS,
    MEANING,
    BOTH
}

data class SearchResultItem(
    val note: Note,
    val bestChunkText: String,
    val cosine: Float,
    val wordCount: Int
)

data class BenchmarkStrategyResult(
    val recallAt5: Float,
    val latencyMs: Long
)

data class FailedProbeInfo(
    val question: String,
    val expectedNoteTitle: String,
    val topHitsTitles: List<String>
)

data class SearchBenchmarkReport(
    val wordsResult: BenchmarkStrategyResult,
    val meaningResult: BenchmarkStrategyResult,
    val bothResult: BenchmarkStrategyResult,
    val failedQuestions: List<FailedProbeInfo>
)

class YaadSearchViewModel : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filterMode = MutableStateFlow(SearchFilterMode.BOTH)
    val filterMode: StateFlow<SearchFilterMode> = _filterMode.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SearchResultItem>>(emptyList())
    val searchResults: StateFlow<List<SearchResultItem>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _isIndexing = MutableStateFlow(false)
    val isIndexing: StateFlow<Boolean> = _isIndexing.asStateFlow()

    private val _allNotes = MutableStateFlow<List<Note>>(emptyList())
    val allNotes: StateFlow<List<Note>> = _allNotes.asStateFlow()

    // Test Probes State
    private val _testProbes = MutableStateFlow<List<SearchProbe>>(defaultBenchmarkProbes)
    val testProbes: StateFlow<List<SearchProbe>> = _testProbes.asStateFlow()

    private val _benchmarkReport = MutableStateFlow<SearchBenchmarkReport?>(null)
    val benchmarkReport: StateFlow<SearchBenchmarkReport?> = _benchmarkReport.asStateFlow()

    private val _isRunningBenchmark = MutableStateFlow(false)
    val isRunningBenchmark: StateFlow<Boolean> = _isRunningBenchmark.asStateFlow()

    private var searchJob: Job? = null

    init {
        loadNotes()
    }

    fun loadNotes() {
        viewModelScope.launch(Dispatchers.IO) {
            val notesList = Yaad.notes.list()
            _allNotes.value = notesList
            try {
                _isIndexing.value = true
                Yaad.index.catchUp()
            } catch (_: Throwable) {
            } finally {
                _isIndexing.value = false
            }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        triggerDebouncedSearch()
    }

    fun onFilterModeChanged(newMode: SearchFilterMode) {
        _filterMode.value = newMode
        triggerDebouncedSearch(immediate = true)
    }

    private fun triggerDebouncedSearch(immediate: Boolean = false) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch(Dispatchers.Default) {
            if (!immediate) {
                delay(300) // 300 ms debouncing
            }
            val currentQuery = _query.value.trim()
            if (currentQuery.isEmpty()) {
                _searchResults.value = emptyList()
                _isSearching.value = false
                return@launch
            }

            _isSearching.value = true
            try {
                if (_allNotes.value.isEmpty()) {
                    val notesList = Yaad.notes.list()
                    _allNotes.value = notesList
                }
                Yaad.index.catchUp()

                val mode = _filterMode.value
                val rawHits: List<Hit> = when (mode) {
                    SearchFilterMode.WORDS -> Yaad.index.byWords(currentQuery, k = 20)
                    SearchFilterMode.MEANING -> Yaad.index.byMeaning(currentQuery, k = 20)
                    SearchFilterMode.BOTH -> Yaad.index.search(currentQuery, k = 20)
                }

                // Deduplicate: if a note matches with several chunks, show only its best one
                val bestHitsPerNote = rawHits.groupBy { it.noteId }
                    .map { (_, hits) -> hits.maxByOrNull { it.cosine + (it.words * 0.1f) }!! }
                    .sortedByDescending { it.cosine + (it.words * 0.1f) }

                val items = bestHitsPerNote.mapNotNull { hit ->
                    val note = Yaad.notes.byId(hit.noteId) ?: _allNotes.value.find { it.id == hit.noteId }
                    note?.let {
                        SearchResultItem(
                            note = it,
                            bestChunkText = hit.text,
                            cosine = hit.cosine,
                            wordCount = hit.words
                        )
                    }
                }
                _searchResults.value = items
            } catch (_: Throwable) {
                _searchResults.value = emptyList()
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun addTestProbe(question: String, noteId: Long) {
        if (question.isNotBlank()) {
            _testProbes.value = _testProbes.value + SearchProbe(question, noteId)
        }
    }

    fun runBenchmark() {
        viewModelScope.launch(Dispatchers.Default) {
            _isRunningBenchmark.value = true
            try {
                Yaad.index.catchUp()
            } catch (_: Throwable) {}
            val probes = _testProbes.value

            var wordsRecall = 0f
            val wordsMs = measureTimeMillis {
                wordsRecall = recallAt5(probes) { Yaad.index.byWords(it) }
            }

            var meaningRecall = 0f
            val meaningMs = measureTimeMillis {
                meaningRecall = recallAt5(probes) { Yaad.index.byMeaning(it) }
            }

            var bothRecall = 0f
            val bothMs = measureTimeMillis {
                bothRecall = recallAt5(probes) { Yaad.index.search(it) }
            }

            // Identify failed questions for the default/BOTH search mode
            val failed = mutableListOf<FailedProbeInfo>()
            probes.forEach { p ->
                val topHits = Yaad.index.search(p.question, k = 5)
                val foundInTop5 = topHits.any { it.noteId == p.noteId }
                if (!foundInTop5) {
                    val expectedNote = Yaad.notes.byId(p.noteId) ?: _allNotes.value.find { it.id == p.noteId }
                    val topHitNotes = topHits.mapNotNull { hit ->
                        Yaad.notes.byId(hit.noteId)?.title ?: _allNotes.value.find { it.id == hit.noteId }?.title
                    }
                    failed.add(
                        FailedProbeInfo(
                            question = p.question,
                            expectedNoteTitle = expectedNote?.title ?: "Note #${p.noteId}",
                            topHitsTitles = topHitNotes
                        )
                    )
                }
            }

            _benchmarkReport.value = SearchBenchmarkReport(
                wordsResult = BenchmarkStrategyResult(wordsRecall, wordsMs),
                meaningResult = BenchmarkStrategyResult(meaningRecall, meaningMs),
                bothResult = BenchmarkStrategyResult(bothRecall, bothMs),
                failedQuestions = failed
            )
            _isRunningBenchmark.value = false
        }
    }
}
