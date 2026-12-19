package com.android.androidai

import com.android.androidai.data.db.Chunk
import com.android.androidai.data.db.ChunkDao
import com.android.androidai.data.db.Note
import com.android.androidai.data.db.NoteDao
import com.android.androidai.data.db.toFloats
import com.android.androidai.data.db.toBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Hit(val noteId: Long, val text: String, val cosine: Float, val words: Int)

class NoteIndex(
    private val notes: NoteDao,
    private val chunks: ChunkDao,
    private val embedder: EmbedderInterface
) {
    private val smallWords = ("the and for are was what when where which who how does did can you your " +
            "have has this that with from about there").split(" ").toSet()

    suspend fun add(note: Note) {
        val textToChunk = "${note.title}\n${note.text}\n${note.todos}"
        val rows = chunkText(textToChunk).map { piece ->
            Chunk(
                noteId = note.id,
                text = piece,
                vector = embedder.forDocument(note.title, piece).toBytes(),
                modelId = embedder.modelId,
            )
        }
        chunks.replace(note.id, rows)
    }

    /** Index every note that isn't indexed yet. Safe to run again and again. */
    suspend fun catchUp() {
        chunks.deleteOtherModels(embedder.modelId) // a new model means new vectors
        val done = chunks.indexedNotes().toSet()
        notes.list().filter { it.id !in done }.forEach { add(it) }
    }

    private suspend fun score(query: String): List<Hit> = withContext(Dispatchers.Default) {
        val q = embedder.forQuery(query)
        val words = query.lowercase().split(Regex("[^\\p{L}\\p{M}\\p{N}]+"))
            .filter { it.length > 2 && it !in smallWords }.toSet()
        chunks.all().map { c ->
            val text = c.text.lowercase()
            Hit(c.noteId, c.text, dot(q, c.vector.toFloats()), words.count { it in text })
        }
    }

    suspend fun byMeaning(query: String, k: Int = 5): List<Hit> =
        score(query).sortedByDescending { it.cosine }.take(k)

    suspend fun byWords(query: String, k: Int = 5): List<Hit> =
        score(query).filter { it.words > 0 }.sortedByDescending { it.words }.take(k)

    suspend fun search(query: String, k: Int = 5): List<Hit> {
        val hits = score(query)
        val meaning = hits.sortedByDescending { it.cosine }.take(20)
        val words = hits.filter { it.words > 0 }.sortedByDescending { it.words }.take(20)
        // Reciprocal rank fusion: a high place on either list counts, on both lists counts more.
        val points = HashMap<Hit, Double>()
        for (list in listOf(meaning, words)) {
            list.forEachIndexed { place, hit ->
                points.merge(hit, 1.0 / (60 + place + 1), Double::plus)
            }
        }
        return points.entries.sortedByDescending { it.value }.take(k).map { it.key }
    }
}
