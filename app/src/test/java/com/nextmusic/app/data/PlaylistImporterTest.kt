package com.nextmusic.app.data

import com.nextmusic.app.domain.model.ImportedSong
import com.nextmusic.app.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistImporterTest {
    private val importer = PlaylistImporter()

    private fun track(id: String, title: String, artist: String) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        genre = "Pop",
        durationMs = 100_000,
        streamUrl = "https://example.com/$id.mp3",
        source = "openverse",
    )

    @Test
    fun parsesCsvAndPreservesOrder() {
        val batch = importer.parse(
            "title,artist,album\n\"Song, One\",Artist A,Album A\nSong Two,Artist B,Album B\n",
            source = "spotify",
            name = "My export",
        )
        assertEquals("My export", batch.name)
        assertEquals(listOf("Song, One", "Song Two"), batch.songs.map { it.title })
        assertEquals("Artist A", batch.songs.first().artist)
    }

    @Test
    fun parsesJsonAndText() {
        val json = importer.parse("""[{"title":"One","artist":"A"},{"name":"Two","artists":[{"name":"B"}]}]""")
        assertEquals(2, json.songs.size)
        assertEquals("B", json.songs[1].artist)

        val text = importer.parse("1. First — Artist One\n2. Second - Artist Two")
        assertEquals("First", text.songs[0].title)
        assertEquals("Artist One", text.songs[0].artist)
        assertEquals("Second", text.songs[1].title)
    }

    @Test
    fun reportsUnmatchedInsteadOfInventingTracks() {
        val batch = importer.parse("Known - Artist\nMissing - Nobody", source = "manual")
        val report = importer.match(batch, listOf(track("one", "Known", "Artist")))
        assertEquals(1, report.importedCount)
        assertEquals(listOf("Missing"), report.unmatched.map { it.title })
        assertNull(report.matches[1].track)
    }

    @Test
    fun matchesFeaturingAndAlbumMetadataWithoutFuzzyFalsePositive() {
        val batch = importer.parse("Song (Live) - Artist feat. Guest")
        val report = importer.match(batch, listOf(track("one", "Song", "Artist")))
        assertEquals(1, report.importedCount)

        val wrongArtist = importer.match(
            importer.parse("Song - somebody-else"),
            listOf(track("one", "Song", "Artist")),
        )
        assertTrue(wrongArtist.unmatched.size == 1)
    }
}
