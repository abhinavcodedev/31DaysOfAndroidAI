package com.android.androidai

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.android.androidai.data.db.IndexDb
import com.android.androidai.data.db.openNotesDb
import java.io.File

object Yaad {
    private lateinit var app: Application

    fun init(context: Context) {
        app = context.applicationContext as Application
    }

    val notes by lazy { openNotesDb(app).notes() }

    val embedder: EmbedderInterface by lazy {
        val modelFile = File(app.getExternalFilesDir(null), "embeddinggemma-2-text-270m.litertlm")
        if (modelFile.exists()) {
            try {
                Embedder(modelFile, app.cacheDir)
            } catch (_: Throwable) {
                FallbackEmbedder()
            }
        } else {
            FallbackEmbedder()
        }
    }

    val index by lazy {
        val db = Room.databaseBuilder(app, IndexDb::class.java, "index.db").build()
        NoteIndex(notes, db.chunks(), embedder)
    }
}

class IndexWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Yaad.init(applicationContext) // the worker can run when no screen is open
        Yaad.index.catchUp()
        return Result.success()
    }
}

fun indexSoon(context: Context) {
    WorkManager.getInstance(context).enqueueUniqueWork(
        "index",
        ExistingWorkPolicy.APPEND_OR_REPLACE,
        OneTimeWorkRequestBuilder<IndexWorker>().build()
    )
}
