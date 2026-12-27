package com.nextmusic.app

import android.app.Application
import com.nextmusic.app.data.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NextMusicApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Seed the demo catalog on first launch without crashing on a database error.
        appScope.launch(Dispatchers.IO) {
            runCatching { container.repository.seedIfNeeded() }
                .onFailure { container.repository.reportCatalogError(it) }
            // One throttled refresh per day; the bundled Openverse seed remains usable offline.
            container.repository.refreshOpenverseCatalog()
        }
    }
}
