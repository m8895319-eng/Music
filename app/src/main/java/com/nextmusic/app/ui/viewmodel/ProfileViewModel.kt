package com.nextmusic.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.data.remote.FirebaseSync
import com.nextmusic.app.domain.model.AudioQuality
import com.nextmusic.app.domain.model.ThemeMode
import com.nextmusic.app.domain.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application, container: AppContainer) :
    NmViewModel(application, container) {

    private val firebaseSync = FirebaseSync()

    val displayName = settings.userName.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val nickName = settings.userNick.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val theme = settings.theme.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.DARK)
    val quality = settings.quality.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AudioQuality.NORMAL)
    val volume = settings.volume.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1f)
    val showLyrics = settings.showLyrics.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val stats = repository.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to 0)

    val favoriteArtists = repository.observeFavoriteArtists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedTracks = repository.observeLikedTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedCount: StateFlow<Int> = likedTracks.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val userPlaylists = repository.observeUserPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistsCount: StateFlow<Int> = userPlaylists.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val favoriteGenres: StateFlow<List<String>> = likedTracks.map { tracks ->
        tracks.groupingBy { it.genre }.eachCount().toList()
            .sortedByDescending { it.second }.take(4).map { it.first }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setTheme(mode: ThemeMode) = io { settings.setTheme(mode) }
    fun setQuality(q: AudioQuality) = io { settings.setQuality(q) }
    fun setVolume(v: Float) = io { settings.setVolume(v) }
    fun setShowLyrics(v: Boolean) = io { settings.setShowLyrics(v) }
    fun setDisplayName(name: String) = io { settings.setUserName(name) }
    fun setNickName(nick: String) = io { settings.setUserNick(nick) }

    fun signIn(email: String, password: String, onResult: (Boolean, String) -> Unit) =
        firebaseSync.signIn(email, password, onResult)

    fun register(email: String, password: String, onResult: (Boolean, String) -> Unit) =
        firebaseSync.register(email, password, onResult)

    fun syncLibrary(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val liked = repository.observeLikedTracks().first().map { it.id }
            firebaseSync.syncLibrary(currentProfile(), liked, onResult)
        }
    }

    fun restoreLibrary(onResult: (Boolean, String) -> Unit) {
        firebaseSync.fetchLikedTrackIds { ok, message, ids ->
            if (!ok) {
                onResult(false, message)
            } else {
                viewModelScope.launch {
                    repository.applyCloudLiked(ids.toSet())
                    onResult(true, "Библиотека восстановлена")
                }
            }
        }
    }

    /** Resets the local guest profile and signs out of an optional Firebase account. */
    fun signOut() {
        firebaseSync.signOut()
        io {
            settings.setUserName("")
            settings.setUserNick("")
        }
    }

    private suspend fun currentProfile(): UserProfile {
        val name = settings.userName.first().ifBlank { "Гость" }
        val nick = settings.userNick.first().ifBlank { "@guest" }
        val statsValue = repository.observeStats().first()
        val genres = favoriteGenres.first()
        return UserProfile(
            displayName = name,
            nickname = nick,
            favoriteGenres = genres,
            totalPlays = statsValue.first,
            totalMinutes = statsValue.second,
        )
    }

    private fun io(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { block() }
    }
}
