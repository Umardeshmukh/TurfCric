package com.scoree.app

import android.app.Application
import com.scoree.app.data.local.PreferencesManager
import com.scoree.app.data.local.ScoreeDatabase
import com.scoree.app.data.repository.ScoreeRepository

/**
 * Simple manual dependency container owned by the Application lifecycle.
 */
class AppContainer(application: Application) {
    private val database: ScoreeDatabase by lazy { ScoreeDatabase.getInstance(application) }
    val repository: ScoreeRepository by lazy { ScoreeRepository(database.scoreeDao()) }
    val preferences: PreferencesManager by lazy { PreferencesManager(application) }
}

/**
 * Scoree Android application entry point.
 */
class ScoreeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
