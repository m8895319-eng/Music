package com.nextmusic.app.data.remote

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SpotifyCatalogDataSourceTest {

    @Test
    fun mapsSpotifyMetadataAndPreview() {
        val api = object : SpotifyApi {
            override suspend fun search(
                authorization: String,
                query: String,
                type: String,
                limit: Int,
            ): SpotifySearchResponse {
                assertEquals("Bearer test-token", authorization)
                assertEquals("test query", query)
                return SpotifySearchResponse(
                    tracks = SpotifyTrackPage(
                        items = listOf(
                            SpotifyTrack(
                                id = "track1",
                                name = "Test track",
                                durationMs = 180_000,
                                previewUrl = "https://p.scdn.co/preview.mp3",
                                artists = listOf(SpotifyArtist("artist1", "Test artist")),
                                album = SpotifyAlbum(
                                    id = "album1",
                                    name = "Test album",
                                    artists = listOf(SpotifyArtist("artist1", "Test artist")),
                                    releaseDate = "2024-05-01",
                                ),
                                externalUrls = SpotifyExternalUrls(
                                    spotify = "https://open.spotify.com/track/track1",
                                ),
                            ),
                        ),
                    ),
                )
            }
        }

        runBlocking {
            val seed = SpotifyCatalogDataSource(api).search("test query", "test-token")
            val track = seed.tracks.single()
            assertEquals("spotify_track1", track.id)
            assertEquals("https://p.scdn.co/preview.mp3", track.streamUrl)
            assertEquals("https://p.scdn.co/preview.mp3", track.sourceUrl)
            assertEquals("https://open.spotify.com/track/track1", track.externalUrl)
            assertEquals("spotify", track.source)
            assertEquals("spotify_artist1", seed.artists.single().id)
            assertEquals("spotify_album1", seed.albums.single().id)
            assertEquals(2024, seed.albums.single().year)
        }
    }
}
