package com.nextmusic.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.domain.model.Album
import com.nextmusic.app.domain.model.Artist
import com.nextmusic.app.domain.model.Playlist
import com.nextmusic.app.domain.model.Track
import android.net.Uri
import kotlinx.coroutines.flow.*

class LibraryViewModel(application: Application, container: AppContainer) :
    NmViewModel(application, container) {

    val likedTracks: StateFlow<List<Track>> = repository.observeLikedTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPlaylists: StateFlow<List<Playlist>> = repository.observeUserPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedAlbums: StateFlow<List<Album>> = repository.observeSavedAlbums()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteArtists: StateFlow<List<Artist>> = repository.observeFavoriteArtists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentTracks: StateFlow<List<Track>> = repository.observeRecentTracks(20)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedTracks: StateFlow<List<Track>> = repository.observeDownloadedTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localTracks: StateFlow<List<Track>> = repository.observeLocalTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val demoTracks: StateFlow<List<Track>> = repository.observeDemoTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openverseTracks: StateFlow<List<Track>> = repository.observeOpenverseTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<Pair<com.nextmusic.app.data.local.entity.PlayHistoryEntity, Track?>>> =
        repository.observeHistory()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<Pair<Int, Int>> = repository.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to 0)

    fun tracksForPlaylist(playlist: Playlist): Flow<List<Track>> =
        repository.observeTracksByIds(playlist.trackIds)

    fun playlist(id: String) = repository.observePlaylist(id)
    fun playlistTracks(id: String) = repository.observePlaylistTracks(id)
    fun album(id: String) = repository.observeAlbum(id)
    fun albumTracks(id: String) = repository.observeAlbumTracks(id)
    fun artist(id: String) = repository.observeArtist(id)
    fun artistTracks(id: String) = repository.observeArtistTracks(id)
    fun albumSaved(id: String) = repository.observeAlbumSaved(id)
    fun artistFavorite(id: String) = repository.observeArtistFavorite(id)
    fun tracksByGenre(genre: String) = repository.byGenre(genre)
    fun tracksByMood(mood: String) = repository.byMood(mood)

    suspend fun setAlbumSaved(id: String, value: Boolean) = repository.setAlbumSaved(id, value)
    suspend fun setArtistFavorite(id: String, value: Boolean) = repository.setArtistFavorite(id, value)
    suspend fun clearHistory() = repository.clearHistory()
    suspend fun clearRecent() = repository.clearRecent()

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) = playback.playTracks(tracks, startIndex)

    suspend fun createPlaylist(name: String, description: String = ""): String =
        repository.createPlaylist(name, description)

    suspend fun deletePlaylist(id: String) = repository.deletePlaylist(id)
    suspend fun renamePlaylist(id: String, name: String, description: String) =
        repository.updatePlaylistMeta(id, name, description)

    suspend fun addToPlaylist(playlistId: String, trackId: String) =
        repository.addTrackToPlaylist(playlistId, trackId)

    suspend fun removeFromPlaylist(playlistId: String, trackId: String) =
        repository.removeTrackFromPlaylist(playlistId, trackId)

    suspend fun reorderPlaylist(playlistId: String, trackIds: List<String>) =
        repository.reorderPlaylist(playlistId, trackIds)

    suspend fun toggleDownload(track: Track) {
        val isDl = repository.isDownloaded(track.id)
        repository.setDownloaded(track.id, !isDl)
    }

    suspend fun toggleLike(trackId: String) = repository.toggleLike(trackId)

    suspend fun importLocalAudio(uri: Uri): Track = repository.importLocalAudio(uri)
}
