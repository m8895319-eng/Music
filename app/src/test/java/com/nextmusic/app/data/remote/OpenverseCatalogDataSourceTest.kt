package com.nextmusic.app.data.remote

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenverseCatalogDataSourceTest {

    @Test
    fun mapsOnlyPlayableOpenlyLicensedMusic() {
        val api = object : OpenverseApi {
            override suspend fun search(
                query: String,
                category: String,
                license: String,
                pageSize: Int,
            ): OpenverseSearchResponse {
                assertEquals("music", query)
                assertEquals("music", category)
                assertEquals(OpenverseCatalogDataSource.OPEN_LICENSES, license)
                return OpenverseSearchResponse(
                    results = listOf(
                        OpenverseAudio(
                            id = "real-1",
                            title = "Real song",
                            creator = "Real artist",
                            foreignLandingUrl = "https://example.com/track/real-1",
                            url = "https://example.com/audio/real-1.mp3",
                            license = "by",
                            licenseVersion = "4.0",
                            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
                            category = "music",
                            genres = listOf("electronic"),
                            // Openverse API durations are already milliseconds.
                            duration = 46_000,
                            thumbnail = "https://example.com/art/real-1.jpg",
                            audioSet = OpenverseAudioSet("Real album", "https://example.com/album/real", "Real artist"),
                        ),
                        OpenverseAudio(
                            id = "not-open",
                            title = "Restricted",
                            creator = "Somebody",
                            url = "https://example.com/audio/restricted.mp3",
                            license = "by-nc-nd",
                            category = "music",
                        ),
                        OpenverseAudio(
                            id = "not-http",
                            title = "Unsupported audio URI",
                            creator = "Somebody",
                            url = "file:///protected/audio.mp3",
                            license = "by",
                            category = "music",
                        ),
                    ),
                )
            }
        }

        runBlocking {
            val seed = OpenverseCatalogDataSource(api).search("music")
            assertEquals(1, seed.tracks.size)
            val track = seed.tracks.single()
            assertEquals("openverse_real-1", track.id)
            assertEquals("openverse", track.source)
            assertEquals("https://example.com/audio/real-1.mp3", track.streamUrl)
            assertEquals("https://example.com/audio/real-1.mp3", track.sourceUrl)
            assertEquals("https://example.com/track/real-1", track.externalUrl)
            assertEquals("BY 4.0", track.license)
            assertEquals("https://example.com/art/real-1.jpg", track.coverUrl)
            assertEquals(46_000, track.durationMs)
            assertEquals(1, seed.artists.size)
            assertEquals(1, seed.albums.size)
        }
    }

    @Test
    fun bundledSeedContainsRealPlayableEntries() {
        val seed = OpenverseCatalogDataSource.seed()
        assertEquals(20, seed.tracks.size)
        assertEquals(20, seed.tracks.map { it.id }.distinct().size)
        assertTrue(seed.tracks.all { it.source == "openverse" && it.streamUrl.isNotBlank() })
        assertEquals(46_000, seed.tracks.single { it.id == "openverse_2d2669fa-2a8f-46e2-813d-033f27916f0c" }.durationMs)
        assertTrue(seed.tracks.all { it.attribution.isNotBlank() && it.license.isNotBlank() })
        assertTrue(seed.playlists.any { it.id == "pl_open_mix" })
    }
}
