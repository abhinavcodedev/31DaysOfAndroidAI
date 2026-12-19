package com.android.androidai.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import java.nio.ByteBuffer
import java.nio.ByteOrder

@Entity(tableName = "chunks", indices = [Index("noteId")])
data class Chunk(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val text: String,
    val vector: ByteArray,
    val modelId: String,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Chunk
        if (id != other.id) return false
        if (noteId != other.noteId) return false
        if (text != other.text) return false
        if (!vector.contentEquals(other.vector)) return false
        if (modelId != other.modelId) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + noteId.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + vector.contentHashCode()
        result = 31 * result + modelId.hashCode()
        return result
    }
}

@Dao
interface ChunkDao {
    @Insert suspend fun insert(chunks: List<Chunk>)
    @Query("DELETE FROM chunks WHERE noteId = :noteId")
    suspend fun deleteNote(noteId: Long)
    @Query("DELETE FROM chunks WHERE modelId != :modelId")
    suspend fun deleteOtherModels(modelId: String)
    @Query("SELECT DISTINCT noteId FROM chunks")
    suspend fun indexedNotes(): List<Long>
    @Query("SELECT * FROM chunks")
    suspend fun all(): List<Chunk>
    @Transaction
    suspend fun replace(noteId: Long, chunks: List<Chunk>) {
        deleteNote(noteId)
        insert(chunks)
    }
}

// Its own file: the index is a copy you can always rebuild from the notes.
@Database(entities = [Chunk::class], version = 1, exportSchema = false)
abstract class IndexDb : RoomDatabase() {
    abstract fun chunks(): ChunkDao
}

fun openIndexDb(context: Context): IndexDb =
    Room.databaseBuilder(context.applicationContext, IndexDb::class.java, "index.db").build()

fun FloatArray.toBytes(): ByteArray =
    ByteBuffer.allocate(size * 4).order(ByteOrder.LITTLE_ENDIAN)
        .also { it.asFloatBuffer().put(this) }.array()

fun ByteArray.toFloats(): FloatArray =
    FloatArray(size / 4).also {
        ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it)
    }
