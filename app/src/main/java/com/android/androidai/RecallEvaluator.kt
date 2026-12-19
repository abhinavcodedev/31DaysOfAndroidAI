package com.android.androidai

data class SearchProbe(val question: String, val noteId: Long)

data class SearchComparisonResult(
    val wordsRecall: Float,
    val meaningRecall: Float,
    val hybridRecall: Float,
    val probesCount: Int,
    val probeDetails: List<ProbeResultDetail> = emptyList()
)

data class ProbeResultDetail(
    val question: String,
    val expectedNoteId: Long,
    val foundByWords: Boolean,
    val foundByMeaning: Boolean,
    val foundByHybrid: Boolean
)

/** How many questions had the right note in the top 5? */
suspend fun recallAt5(
    probes: List<SearchProbe>,
    search: suspend (String) -> List<Hit>
): Float {
    if (probes.isEmpty()) return 0f
    val found = probes.count { p ->
        search(p.question).take(5).any { it.noteId == p.noteId }
    }
    return found.toFloat() / probes.size
}

suspend fun compareSearches(
    probes: List<SearchProbe>,
    index: NoteIndex = Yaad.index
): SearchComparisonResult {
    val details = probes.map { p ->
        val wordsHits = index.byWords(p.question).take(5).map { it.noteId }
        val meaningHits = index.byMeaning(p.question).take(5).map { it.noteId }
        val hybridHits = index.search(p.question).take(5).map { it.noteId }
        ProbeResultDetail(
            question = p.question,
            expectedNoteId = p.noteId,
            foundByWords = p.noteId in wordsHits,
            foundByMeaning = p.noteId in meaningHits,
            foundByHybrid = p.noteId in hybridHits
        )
    }

    val wordsRecall = recallAt5(probes) { index.byWords(it) }
    val meaningRecall = recallAt5(probes) { index.byMeaning(it) }
    val hybridRecall = recallAt5(probes) { index.search(it) }

    println("words:   %.2f".format(wordsRecall))
    println("meaning: %.2f".format(meaningRecall))
    println("hybrid:  %.2f".format(hybridRecall))

    return SearchComparisonResult(
        wordsRecall = wordsRecall,
        meaningRecall = meaningRecall,
        hybridRecall = hybridRecall,
        probesCount = probes.size,
        probeDetails = details
    )
}

val defaultBenchmarkProbes = listOf(
    SearchProbe("When is my doctor checkup?", 1L),
    SearchProbe("How much is the power bill?", 2L),
    SearchProbe("Need to buy milk and bread", 3L),
    SearchProbe("What bug needs to be fixed for QA?", 4L),
    SearchProbe("When is teeth cleaning scheduled?", 1L),
    SearchProbe("Utility account statement due date", 2L),
    SearchProbe("Ghar ka rashan list", 3L),
    SearchProbe("Deploy staging build date", 4L),
    SearchProbe("Friday appointment details", 1L),
    SearchProbe("Metro Utility payment deadline", 2L)
)
