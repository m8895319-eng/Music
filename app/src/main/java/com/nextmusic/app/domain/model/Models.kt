package com.nextmusic.app.domain.model

/** Core domain models for NEXT MUSIC. Pure Kotlin, no Android dependencies. */

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String = artist,
    val album: String,
    val albumId: String = album,
    val genre: String,
    val mood: String = "neutral",
    val durationMs: Long,
    /** Original playable audio URI. This is also used when creating an offline copy. */
    val streamUrl: String,
    val coverUrl: String = "",
    val coverAsset: String = "",
    val audioAsset: String = "",
    val lyrics: String = "",
    val playCount: Int = 0,
    val isExplicit: Boolean = false,
    val releaseDate: String = "",
    val colorStart: Long = 0xFF8B5CF6,
    val colorEnd: Long = 0xFF22D3EE,
    /** Original audio URL, not the public landing page. */
    val sourceUrl: String = "",
    /** demo, spotify, openverse or local. Used to keep sources honest in the UI. */
    val source: String = "demo",
    /** Public page for the original recording, when available. */
    val externalUrl: String = "",
    val attribution: String = "",
    val license: String = "",
    val licenseUrl: String = "",
) {
    val isPlayable: Boolean get() = streamUrl.isNotBlank()
    val isDemo: Boolean get() = source == "demo"
}

data class Artist(
    val id: String,
    val name: String,
    val genre: String,
    val monthlyListeners: String = "",
    val imageUrl: String = "",
    val colorStart: Long = 0xFF8B5CF6,
    val colorEnd: Long = 0xFFEC4899,
)

data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val year: Int,
    val trackIds: List<String>,
    val coverUrl: String = "",
    val colorStart: Long = 0xFF8B5CF6,
    val colorEnd: Long = 0xFF22D3EE,
    val isSaved: Boolean = false,
)

data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val trackIds: List<String> = emptyList(),
    val coverUrl: String = "",
    val isSystem: Boolean = false,
    val colorStart: Long = 0xFF8B5CF6,
    val colorEnd: Long = 0xFF22D3EE,
)

data class UserProfile(
    val uid: String = "guest",
    val displayName: String = "Гость",
    val nickname: String = "@guest",
    val email: String = "",
    val avatarUrl: String = "",
    val favoriteGenres: List<String> = emptyList(),
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val favoriteArtists: List<String> = emptyList(),
)

enum class RepeatMode { OFF, ALL, ONE }

enum class ThemeMode { DARK, LIGHT, SYSTEM }

enum class AudioQuality { LOW, NORMAL, HIGH }

data class PlaybackState(
    val track: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val volume: Float = 1f,
    val queue: List<Track> = emptyList(),
    val queueIndex: Int = 0,
)

data class Recommendation(
    val id: String,
    val title: String,
    val subtitle: String,
    val tracks: List<Track>,
    val kind: String = "mix",
)

data class SearchResult(
    val tracks: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val albums: List<Album> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
)

/** A song read from a user-exported playlist. No audio is copied by the importer. */
data class ImportedSong(
    val title: String,
    val artist: String = "",
    val album: String = "",
)

data class ImportBatch(
    val name: String,
    val source: String = "manual",
    val songs: List<ImportedSong>,
)

data class ImportMatch(
    val song: ImportedSong,
    val track: Track?,
)

data class ImportReport(
    val playlistId: String = "",
    val matches: List<ImportMatch> = emptyList(),
    val unmatched: List<ImportedSong> = emptyList(),
) {
    val importedCount: Int get() = matches.count { it.track != null }
}
