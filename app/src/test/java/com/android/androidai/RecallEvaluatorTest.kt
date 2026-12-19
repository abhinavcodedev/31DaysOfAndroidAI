package com.android.androidai

import com.android.androidai.data.db.Chunk
import com.android.androidai.data.db.ChunkDao
import com.android.androidai.data.db.Note
import com.android.androidai.data.db.NoteDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecallEvaluatorTest {

    private class FakeNoteDao(private val notes: MutableList<Note> = mutableListOf()) : NoteDao {
        override suspend fun insert(note: Note): Long {
            notes.add(note)
            return note.id
        }

        override fun all(): Flow<List<Note>> = flowOf(notes)
        override suspend fun list(): List<Note> = notes
        override suspend fun byId(id: Long): Note? = notes.find { it.id == id }
    }

    private class FakeChunkDao : ChunkDao {
        val storedChunks = mutableListOf<Chunk>()

        override suspend fun insert(chunks: List<Chunk>) {
            storedChunks.addAll(chunks)
        }

        override suspend fun deleteNote(noteId: Long) {
            storedChunks.removeAll { it.noteId == noteId }
        }

        override suspend fun deleteOtherModels(modelId: String) {
            storedChunks.removeAll { it.modelId != modelId }
        }

        override suspend fun indexedNotes(): List<Long> {
            return storedChunks.map { it.noteId }.distinct()
        }

        override suspend fun all(): List<Chunk> {
            return storedChunks
        }
    }

    @Test
    fun testRecallAt5Evaluation() = runBlocking {
        val note1 = Note(id = 1, kind = "bill", title = "BESCOM Power", text = "Electricity bill due on 18th", date = null, amount = 64.5, todos = "", photoPath = null)
        val note2 = Note(id = 2, kind = "invite", title = "Doctor Visit", text = "Dentist at 5 on Friday", date = null, amount = null, todos = "", photoPath = null)

        val noteDao = FakeNoteDao(mutableListOf(note1, note2))
        val chunkDao = FakeChunkDao()
        val embedder = FallbackEmbedder()

        val index = NoteIndex(noteDao, chunkDao, embedder)
        index.catchUp()

        val probes = listOf(
            SearchProbe("When is my doctor checkup?", 2L),
            SearchProbe("Electricity bill due date", 1L)
        )

        val comparison = compareSearches(probes, index)

        assertTrue(comparison.probesCount == 2)
        assertTrue(comparison.hybridRecall > 0f)
        assertEquals(2, comparison.probeDetails.size)
    }
}
