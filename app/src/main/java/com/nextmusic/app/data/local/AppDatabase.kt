package com.nextmusic.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nextmusic.app.data.local.dao.*
import com.nextmusic.app.data.local.entity.*

@Database(
    entities = [
        TrackEntity::class,
        ArtistEntity::class,
        AlbumEntity::class,
        PlaylistEntity::class,
        RecentPlayEntity::class,
        RatingEntity::class,
        FavoriteArtistEntity::class,
        PlayHistoryEntity::class,
        DownloadEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun artistDao(): ArtistDao
    abstract fun albumDao(): AlbumDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun recentDao(): RecentDao
    abstract fun ratingDao(): RatingDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        const val NAME = "next_music.db"

        /** Adds the original stream URL without discarding a user's library. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE tracks ADD COLUMN sourceUrl TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        /** Adds source metadata and artwork while preserving all user data. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE tracks ADD COLUMN source TEXT NOT NULL DEFAULT 'demo'")
                database.execSQL("UPDATE tracks SET source = 'spotify' WHERE id LIKE 'spotify_%'")
                database.execSQL("UPDATE tracks SET source = 'openverse' WHERE id LIKE 'openverse_%'")
                database.execSQL("ALTER TABLE tracks ADD COLUMN coverUrl TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE tracks ADD COLUMN externalUrl TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE tracks ADD COLUMN attribution TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE tracks ADD COLUMN license TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE tracks ADD COLUMN licenseUrl TEXT NOT NULL DEFAULT ''")
                database.execSQL(
                    "UPDATE tracks SET externalUrl = sourceUrl, sourceUrl = streamUrl " +
                        "WHERE source = 'spotify' AND sourceUrl LIKE 'https://open.spotify.com/%'"
                )
                database.execSQL("ALTER TABLE artists ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE albums ADD COLUMN coverUrl TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE playlists ADD COLUMN coverUrl TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
