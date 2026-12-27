package com.nextmusic.app.data.remote

import com.google.gson.annotations.SerializedName
import com.nextmusic.app.data.local.entity.AlbumEntity
import com.nextmusic.app.data.local.entity.ArtistEntity
import com.nextmusic.app.data.local.entity.TrackEntity
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/**
 * Spotify Web API catalog source.
 *
 * The access token is supplied by the caller and is never stored in this class or
 * embedded in the APK. Spotify Web API does not provide full-length audio to a
 * third-party player: [TrackEntity.streamUrl] can contain only a short preview
 * URL when Spotify returns one. Full playback requires the official Spotify
 * Android SDK and an eligible Premium account.
 */
class SpotifyCatalogDataSource(
    private val api: SpotifyApi,
) {

    suspend fun search(query: String, accessToken: String): DemoCatalog.Seed {
        require(query.isNotBlank()) { "Spotify search query must not be blank" }
        require(accessToken.isNotBlank()) { "Spotify OAuth access token is required" }

        val response = api.search(
            authorization = "Bearer $accessToken",
            query = query.trim(),
            type = "track",
            limit = 20,
        )
        val items = response.tracks.items.filter { it.id.isNotBlank() }
        val tracks = items.map { it.toTrackEntity() }
        val artists = items
            .flatMap { track -> track.artists.map { it.toEntity() } }
            .distinctBy { it.id }
        val albums = items
            .filter { it.album.id.isNotBlank() }
            .groupBy { it.album.id }
            .map { (albumId, albumTracks) ->
                val album = albumTracks.first().album
                AlbumEntity(
                    id = spotifyId(albumId),
                    title = album.name,
                    artist = album.artists.joinToString(", ") { it.name },
                    year = album.releaseDate.take(4).toIntOrNull() ?: 0,
                    trackIds = albumTracks.map { spotifyId(it.id) },
                    colorStart = 0xFF1DB954,
                    colorEnd = 0xFF121212,
                    coverUrl = album.images.firstOrNull()?.url.orEmpty(),
                )
            }

        return DemoCatalog.Seed(
            tracks = tracks,
            artists = artists,
            albums = albums,
            playlists = emptyList(),
        )
    }

    private fun SpotifyTrack.toTrackEntity(): TrackEntity {
        val primaryArtist = artists.firstOrNull()
        return TrackEntity(
            id = spotifyId(id),
            title = name,
            artist = artists.joinToString(", ") { it.name }.ifBlank { "Spotify artist" },
            artistId = spotifyId(primaryArtist?.id ?: id),
            album = album.name,
            albumId = spotifyId(album.id.ifBlank { id }),
            genre = "Spotify",
            mood = "neutral",
            durationMs = durationMs,
            // A null preview means that this track cannot be played by ExoPlayer.
            streamUrl = previewUrl.orEmpty(),
            audioAsset = "",
            lyrics = "",
            isExplicit = explicit,
            releaseDate = album.releaseDate.take(4),
            colorStart = 0xFF1DB954,
            colorEnd = 0xFF121212,
            sourceUrl = previewUrl.orEmpty(),
            source = "spotify",
            coverUrl = album.images.firstOrNull()?.url.orEmpty(),
            externalUrl = externalUrls.spotify,
            attribution = "Метаданные Spotify · воспроизведение доступно только через официальный SDK или preview",
        )
    }

    private fun SpotifyArtist.toEntity(): ArtistEntity = ArtistEntity(
        id = spotifyId(id),
        name = name,
        genre = "Spotify",
        monthlyListeners = "",
        colorStart = 0xFF1DB954,
        colorEnd = 0xFF121212,
    )

    companion object {
        private fun spotifyId(id: String): String = "spotify_$id"

        fun create(): SpotifyCatalogDataSource {
            val retrofit = Retrofit.Builder()
                .baseUrl("https://api.spotify.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            return SpotifyCatalogDataSource(retrofit.create(SpotifyApi::class.java))
        }
    }
}

interface SpotifyApi {
    @GET("v1/search")
    suspend fun search(
        @Header("Authorization") authorization: String,
        @Query("q") query: String,
        @Query("type") type: String,
        @Query("limit") limit: Int,
    ): SpotifySearchResponse
}

data class SpotifySearchResponse(
    @SerializedName("tracks") val tracks: SpotifyTrackPage = SpotifyTrackPage(),
)

data class SpotifyTrackPage(
    @SerializedName("items") val items: List<SpotifyTrack> = emptyList(),
)

data class SpotifyTrack(
    val id: String = "",
    val name: String = "",
    @SerializedName("duration_ms") val durationMs: Long = 0L,
    val explicit: Boolean = false,
    @SerializedName("preview_url") val previewUrl: String? = null,
    val artists: List<SpotifyArtist> = emptyList(),
    val album: SpotifyAlbum = SpotifyAlbum(),
    @SerializedName("external_urls") val externalUrls: SpotifyExternalUrls = SpotifyExternalUrls(),
)

data class SpotifyArtist(
    val id: String = "",
    val name: String = "",
)

data class SpotifyAlbum(
    val id: String = "",
    val name: String = "",
    val artists: List<SpotifyArtist> = emptyList(),
    @SerializedName("release_date") val releaseDate: String = "",
    val images: List<SpotifyImage> = emptyList(),
)

data class SpotifyImage(
    val url: String = "",
)

data class SpotifyExternalUrls(
    @SerializedName("spotify") val spotify: String = "",
)
