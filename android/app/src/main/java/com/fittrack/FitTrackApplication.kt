package com.fittrack

import android.app.Application
import androidx.room.Room
import com.fittrack.data.local.FitTrackDatabase
import com.fittrack.NotificationHelper
import com.fittrack.data.ai.AiAdvisor
import com.fittrack.data.remote.SettingsManager
import com.fittrack.data.repository.TrainingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FitTrackApplication : Application() {
    lateinit var database: FitTrackDatabase
    lateinit var repository: TrainingRepository
    lateinit var settingsManager: SettingsManager
    val aiAdvisor by lazy { AiAdvisor(repository) }

    override fun onCreate() {
        super.onCreate()
        settingsManager = SettingsManager(this)
        database = Room.databaseBuilder(applicationContext, FitTrackDatabase::class.java, "fittrack.db")
            .fallbackToDestructiveMigration().build()
        repository = TrainingRepository(database)

        NotificationHelper.createChannels(this)

        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        appScope.launch {
            repository.seedDefaultExercises()
            repository.seedDefaultTemplatesIfEmpty()
        }
    }
}
