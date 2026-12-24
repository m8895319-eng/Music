package com.nextmusic.app.data

import com.nextmusic.app.domain.model.Track
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {
    private fun track(id: String, artist: String = "a", genre: String = "Electronic", mood: String = "chill") =
        Track(
            id = id,
            title = id,
            artist = artist,
            artistId = artist,
            album = "album",
            genre = genre,
            mood = mood,
            durationMs = 12_000,
            streamUrl = "asset:///audio/$id.wav",
        )

    @Test
    fun dislikedTracksAreNeverRecommended() {
        val engine = RecommendationEngine()
        val catalog = listOf(track("one"), track("two"))
        val result = engine.recommend(catalog, RecommendationEngine.Signals(dislikedIds = setOf("one")))
        assertFalse(result.any { it.id == "one" })
        assertTrue(result.any { it.id == "two" })
    }

    @Test
    fun favoriteArtistRaisesRecommendationScore() {
        val engine = RecommendationEngine()
        val catalog = listOf(track("other", artist = "b"), track("preferred", artist = "a"))
        val result = engine.recommend(catalog, RecommendationEngine.Signals(favoriteArtistIds = setOf("a")))
        assertTrue(result.first().id == "preferred")
    }

    @Test
    fun similarToLikedExcludesAlreadyLikedTracks() {
        val engine = RecommendationEngine()
        val catalog = listOf(track("liked", artist = "a"), track("similar", artist = "a"), track("other", artist = "b"))
        val result = engine.similarToLiked(catalog, RecommendationEngine.Signals(likedIds = setOf("liked")))
        assertFalse(result.any { it.id == "liked" })
        assertTrue(result.first().id == "similar")
    }
}
