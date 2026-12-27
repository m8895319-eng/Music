package com.nextmusic.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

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

    val allTracks = repository.observeCatalogTracks()
    val demoTracks = repository.observeDemoTracks()
    val catalogError = repository.catalogError
    val forYou = repository.forYou()
    val dailyMix = repository.dailyMix()
    val recentlyPlayed = repository.observeRecentTracks(15)
    val recommended = repository.recommended()
    val newReleases = repository.newReleases()
    val popularNow = repository.popularNow()
    val artists = repository.observeCatalogArtists()
    val albums = repository.observeCatalogAlbums()
    val playlists = repository.observePlaylists()

    val moods = flowOf(listOf("relax", "happy", "energetic", "neutral"))
    val genres = repository.observeCatalogTracks().map { tracks ->
        tracks.map { it.genre }.distinct().sorted().take(8)
    }

    fun refreshCatalog() {
        viewModelScope.launch(Dispatchers.IO) { repository.refreshOpenverseCatalog(force = true) }
    }

    fun tracksByMood(mood: String) = repository.byMood(mood)
    fun tracksByGenre(genre: String) = repository.byGenre(genre)

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) = playback.playTracks(tracks, startIndex)
    fun playTrack(track: Track) = playback.playTracks(listOf(track), 0)

    suspend fun toggleLike(trackId: String) = repository.toggleLike(trackId)
    suspend fun toggleDislike(trackId: String) = repository.toggleDislike(trackId)
}
