package com.android.androidai

import android.app.Application
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.initialize
import com.android.androidai.data.db.IndexDb
import com.android.androidai.data.db.NotesDb
import com.android.androidai.data.db.openIndexDb
import com.android.androidai.data.db.openNotesDb

class AndroidAIApplication : Application() {
    val notesDb: NotesDb by lazy {
        openNotesDb(this)
    }

    val indexDb: IndexDb by lazy {
        openIndexDb(this)
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        Yaad.init(this)
        Firebase.initialize(this)
        Firebase.appCheck.installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) {
                DebugAppCheckProviderFactory.getInstance()
            } else {
                PlayIntegrityAppCheckProviderFactory.getInstance()
            },
        )
    }

    companion object {
        lateinit var instance: AndroidAIApplication
            private set
    }
}
