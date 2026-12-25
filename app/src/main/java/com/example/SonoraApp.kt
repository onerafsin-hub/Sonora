package com.example

import android.app.Application
import android.content.Context
import com.example.audio.PlaybackController
import com.example.data.local.PreferencesManager
import com.example.data.local.SonoraDatabase
import com.example.data.repository.MusicRepository

class AppContainer(context: Context) {
    private val database = SonoraDatabase.getInstance(context)
    private val preferences = PreferencesManager(context)
    val repository = MusicRepository(context, database.sonoraDao(), preferences)
    val playbackController = PlaybackController(context, repository)
}

class SonoraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
