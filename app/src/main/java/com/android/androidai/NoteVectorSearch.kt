package com.android.androidai

import com.android.androidai.data.db.Note

suspend fun similarNotes(
    note: Note,
    all: List<Note>,
    embedder: EmbedderInterface
): List<Pair<Note, Float>> {
    fun Note.short() = "$title. $text".take(1000)
    val target = embedder.forSimilarity(note.short())
    return all.filter { it.id != note.id }
        .map { it to dot(target, embedder.forSimilarity(it.short())) }
        .sortedByDescending { it.second }
        .take(3)
}

suspend fun searchNotes(
    query: String,
    notes: List<Note>,
    embedder: EmbedderInterface
): List<Pair<Note, Float>> {
    if (query.isBlank() || notes.isEmpty()) return emptyList()
    val queryVector = embedder.forQuery(query)
    return notes.map { note ->
        val docVector = embedder.forDocument(note.title, note.text)
        note to dot(queryVector, docVector)
    }.sortedByDescending { it.second }
}
