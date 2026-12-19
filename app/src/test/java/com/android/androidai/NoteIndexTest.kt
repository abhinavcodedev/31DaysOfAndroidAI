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

class NoteIndexTest {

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
    fun testAddIndexesNoteChunks() = runBlocking {
        val noteDao = FakeNoteDao()
        val chunkDao = FakeChunkDao()
        val embedder = FallbackEmbedder()

        val index = NoteIndex(noteDao, chunkDao, embedder)

        val note = Note(
            id = 1,
            kind = "invite",
            title = "Dentist Appointment",
            text = "Routine teeth cleaning at 5 PM on Friday",
            date = "2026-12-19",
            amount = null,
            todos = "Bring ID and insurance card",
            photoPath = null
        )

        index.add(note)

        val chunks = chunkDao.all()
        assertTrue(chunks.isNotEmpty())
        assertEquals(1L, chunks[0].noteId)
        assertEquals(embedder.modelId, chunks[0].modelId)
    }

    @Test
    fun testCatchUpIndexesUnindexedNotesOnly() = runBlocking {
        val note1 = Note(id = 1, kind = "bill", title = "Bill 1", text = "Electric bill", date = null, amount = 50.0, todos = "", photoPath = null)
        val note2 = Note(id = 2, kind = "invite", title = "Invite 2", text = "Party", date = null, amount = null, todos = "", photoPath = null)

        val noteDao = FakeNoteDao(mutableListOf(note1, note2))
        val chunkDao = FakeChunkDao()
        val embedder = FallbackEmbedder()

        val index = NoteIndex(noteDao, chunkDao, embedder)

        // Index note 1 only first
        index.add(note1)
        assertEquals(listOf(1L), chunkDao.indexedNotes())

        // Run catchUp -> should index note 2
        index.catchUp()
        assertEquals(setOf(1L, 2L), chunkDao.indexedNotes().toSet())
    }

    @Test
    fun testByMeaningAndByWords() = runBlocking {
        val note1 = Note(id = 1, kind = "bill", title = "BESCOM Power", text = "Electricity bill due on 18th", date = null, amount = 64.5, todos = "", photoPath = null)
        val note2 = Note(id = 2, kind = "invite", title = "Doctor Visit", text = "Dentist at 5 on Friday", date = null, amount = null, todos = "", photoPath = null)

        val noteDao = FakeNoteDao(mutableListOf(note1, note2))
        val chunkDao = FakeChunkDao()
        val embedder = FallbackEmbedder()

        val index = NoteIndex(noteDao, chunkDao, embedder)
        index.catchUp()

        val meaningHits = index.byMeaning("doctor", k = 2)
        assertTrue(meaningHits.isNotEmpty())

        val wordHits = index.byWords("BESCOM", k = 2)
        assertTrue(wordHits.isNotEmpty())
        assertEquals(1L, wordHits[0].noteId)
    }

    @Test
    fun testHybridSearchRrfMergesResults() = runBlocking {
        val note1 = Note(id = 1, kind = "bill", title = "BESCOM Power", text = "Electricity bill due on 18th", date = null, amount = 64.5, todos = "", photoPath = null)
        val note2 = Note(id = 2, kind = "invite", title = "Doctor Visit", text = "Dentist at 5 on Friday", date = null, amount = null, todos = "", photoPath = null)

        val noteDao = FakeNoteDao(mutableListOf(note1, note2))
        val chunkDao = FakeChunkDao()
        val embedder = FallbackEmbedder()

        val index = NoteIndex(noteDao, chunkDao, embedder)
        index.catchUp()

        val searchHits = index.search("BESCOM power bill", k = 2)
        assertTrue(searchHits.isNotEmpty())
        assertEquals(1L, searchHits[0].noteId)
    }
}
