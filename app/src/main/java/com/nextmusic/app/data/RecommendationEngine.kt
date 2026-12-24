package com.nextmusic.app.data

import com.nextmusic.app.domain.model.Track

/**
 * Lightweight, fully on-device recommendation engine.
 *
 * It scores catalog tracks against the user's signals: liked tracks, disliked
 * tracks, recently played tracks, play counts, and favorite artists. The more
 * the user listens and rates, the more accurate the suggestions become.
 */
class RecommendationEngine {

    data class Signals(
        val likedIds: Set<String> = emptySet(),
        val dislikedIds: Set<String> = emptySet(),
        val recentTrackIds: List<String> = emptyList(),
        val favoriteArtistIds: Set<String> = emptySet(),
        val topGenres: Set<String> = emptySet(),
        val topMoods: Set<String> = emptySet(),
    )

    /** Score [track] in [0..1] using the gathered signals. */
    private fun score(track: Track, signals: Signals): Double {
        if (track.id in signals.dislikedIds) return 0.0
        var s = 0.10 // base
        if (track.artistId in signals.favoriteArtistIds) s += 0.35
        if (track.genre in signals.topGenres) s += 0.25
        if (track.mood in signals.topMoods) s += 0.15
        // Boost tracks by same artist / genre as recently played.
        val recent = signals.recentTrackIds.take(12)
        // genres of recent
        // (artist/genre matches handled above via top sets; add small recency nudge)
        if (track.id in recent) s -= 0.05 // avoid immediate repeat
        return s.coerceIn(0.0, 1.0)
    }

    /** Recommend N tracks from the full catalog for "For you". */
    fun recommend(catalog: List<Track>, signals: Signals, limit: Int = 12): List<Track> {
        return catalog
            .filter { it.id !in signals.dislikedIds }
            .map { it to score(it, signals) }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    /** A daily mix: favor favorite artists + top genres, capped and shuffled-ish. */
    fun dailyMix(catalog: List<Track>, signals: Signals, limit: Int = 10): List<Track> {
        val picked = catalog
            .filter { it.id !in signals.dislikedIds }
            .filter { it.artistId in signals.favoriteArtistIds || it.genre in signals.topGenres }
        val rest = catalog
            .filter { it.id !in signals.dislikedIds && it !in picked }
            .sortedByDescending { score(it, signals) }
        return (picked + rest).take(limit)
    }

    /** "Recommended": tracks similar to liked ones (same artist/genre). */
    fun similarToLiked(catalog: List<Track>, signals: Signals, limit: Int = 12): List<Track> {
        if (signals.likedIds.isEmpty()) {
            return catalog.filter { it.id !in signals.dislikedIds }
                .sortedByDescending { it.playCount }.take(limit)
        }
        val liked = catalog.filter { it.id in signals.likedIds }
        val likedArtists = liked.map { it.artistId }.toSet()
        val likedGenres = liked.map { it.genre }.toSet()
        return catalog
            .filter { it.id !in signals.likedIds && it.id !in signals.dislikedIds }
            .map { t ->
                val s = (if (t.artistId in likedArtists) 0.6 else 0.0) +
                    (if (t.genre in likedGenres) 0.4 else 0.0)
                t to s
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}
