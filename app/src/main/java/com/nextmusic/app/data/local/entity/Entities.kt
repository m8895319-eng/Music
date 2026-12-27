package com.nextmusic.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.nextmusic.app.data.local.Converters

@Entity(tableName = "tracks")
@TypeConverters(Converters::class)
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistId: String,
    val album: String,
    val albumId: String,
    val genre: String,
    val mood: String,
    val durationMs: Long,
    val streamUrl: String,
    val audioAsset: String,
    val lyrics: String,
    val isExplicit: Boolean,
    val releaseDate: String,
    val colorStart: Long,
    val colorEnd: Long,
    val playCount: Int = 0,
    val sourceUrl: String = "",
    val source: String = "demo",
    val coverUrl: String = "",
    val externalUrl: String = "",
    val attribution: String = "",
    val license: String = "",
    val licenseUrl: String = "",
)

@Entity(tableName = "artists")
@TypeConverters(Converters::class)
data class ArtistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val genre: String,
    val monthlyListeners: String,
    val colorStart: Long,
    val colorEnd: Long,
    val isFavorite: Boolean = false,
    val imageUrl: String = "",
)

@Entity(tableName = "albums")
@TypeConverters(Converters::class)
data class AlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val year: Int,
    val trackIds: List<String>,
    val colorStart: Long,
    val colorEnd: Long,
    val isSaved: Boolean = false,
    val coverUrl: String = "",
)

@Entity(tableName = "playlists")
@TypeConverters(Converters::class)
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val trackIds: List<String>,
    val isSystem: Boolean,
    val colorStart: Long,
    val colorEnd: Long,
    val updatedAt: Long = 0L,
    val coverUrl: String = "",
)

@Entity(tableName = "recent_plays", primaryKeys = ["trackId"])
data class RecentPlayEntity(
    val trackId: String,
    val playedAt: Long,
)

@Entity(tableName = "ratings", primaryKeys = ["trackId"])
data class RatingEntity(
    val trackId: String,
    val isLiked: Boolean = false,
    val isDisliked: Boolean = false,
    val updatedAt: Long = 0L,
)

@Entity(tableName = "favorite_artists", primaryKeys = ["artistId"])
data class FavoriteArtistEntity(
    val artistId: String,
    val addedAt: Long = 0L,
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val playedAt: Long,
    val durationMs: Long,
)

@Entity(tableName = "downloads", primaryKeys = ["trackId"])
data class DownloadEntity(
    val trackId: String,
    val downloadedAt: Long,
)
