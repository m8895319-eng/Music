package com.nextmusic.app.ui.viewmodel

import android.app.Application
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.domain.model.Track
import kotlinx.coroutines.flow.*

class HomeViewModel(application: Application, container: AppContainer) :
    NmViewModel(application, container) {

    val greeting: String
        get() {
            val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            return when {
                h < 6 -> "Доброй ночи"
                h < 12 -> "Доброе утро"
                h < 18 -> "Добрый день"
                else -> "Добрый вечер"
            }
        }

    val allTracks = repository.observeTracks()
    val catalogError = repository.catalogError
    val forYou = repository.forYou()
    val dailyMix = repository.dailyMix()
    val recentlyPlayed = repository.observeRecentTracks(15)
    val recommended = repository.recommended()
    val newReleases = repository.newReleases()
    val popularNow = repository.popularNow()
    val artists = repository.observeArtists()
    val albums = repository.observeAlbums()
    val playlists = repository.observePlaylists()

    val moods = flowOf(listOf("energetic", "chill", "happy", "relax", "focus", "sad"))
    val genres = flowOf(listOf("Electronic", "Synthwave", "Lo-fi", "Pop", "Hip-Hop", "Ambient", "Rock", "Jazz"))

    fun tracksByMood(mood: String) = repository.byMood(mood)
    fun tracksByGenre(genre: String) = repository.byGenre(genre)

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) = playback.playTracks(tracks, startIndex)
    fun playTrack(track: Track) = playback.playTracks(listOf(track), 0)

    suspend fun toggleLike(trackId: String) = repository.toggleLike(trackId)
    suspend fun toggleDislike(trackId: String) = repository.toggleDislike(trackId)
}
