package com.nextmusic.app.data

import android.app.Application
import androidx.room.Room
import com.nextmusic.app.data.local.AppDatabase
import com.nextmusic.app.data.playback.NextMusicPlaybackService
import com.nextmusic.app.data.playback.PlaybackConnection
import com.nextmusic.app.data.store.SettingsStore

/** Manual dependency-injection container (no Hilt) shared across the app. */
class AppContainer(private val app: Application) {

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(app, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .build()
    }

    val settingsStore: SettingsStore by lazy { SettingsStore(app) }

    val repository: MusicRepository by lazy {
        MusicRepository(app, database, settingsStore)
    }

    val playback: PlaybackConnection by lazy {
        PlaybackConnection(app, repository)
    }

    val factory: NmViewModelFactory by lazy { NmViewModelFactory(app, this) }
}
