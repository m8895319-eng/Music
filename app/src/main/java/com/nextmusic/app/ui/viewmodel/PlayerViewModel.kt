package com.nextmusic.app.ui.viewmodel

import android.app.Application
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.domain.model.Track

/** Thin wrapper exposing the shared [PlaybackConnection] to the UI. */
class PlayerViewModel(application: Application, container: AppContainer) :
    NmViewModel(application, container) {

    val player = playback.player
    val error = playback.error
    val operationError = repository.operationError
    fun clearError() = playback.clearError()
    fun clearOperationError() = repository.clearOperationError()
    val queue = playback.queue
    val isPlaying = playback.isPlaying
    val currentIndex = playback.currentIndex
    val shuffle = playback.shuffle
    val repeat = playback.repeat
    val sleepMinutes = playback.sleepMinutes
    val showLyrics = settings.showLyrics

    fun currentTrack(): Track? = playback.currentTrack()

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) = playback.playTracks(tracks, startIndex)
    fun togglePlayPause() = playback.togglePlayPause()
    fun next() = playback.next()
    fun previous() = playback.previous()
    fun seekTo(ms: Long) = playback.seekTo(ms)
    fun seekToIndex(index: Int) = playback.seekToIndex(index)
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeat() = playback.cycleRepeat()
    fun setVolume(v: Float) = playback.setVolume(v)
    fun setSleepTimer(minutes: Int?) = playback.setSleepTimer(minutes)
    fun removeQueueItem(index: Int) = playback.removeQueueItem(index)
    fun moveQueueItem(from: Int, to: Int) = playback.moveQueueItem(from, to)

    // ----- Ratings (feed the recommendation engine) -----
    suspend fun toggleLike(trackId: String) = repository.toggleLike(trackId)
    suspend fun toggleDislike(trackId: String) = repository.toggleDislike(trackId)
    fun observeLiked(trackId: String) = repository.observeLiked(trackId)
    fun observeDisliked(trackId: String) = repository.observeDisliked(trackId)
    fun observeDownloaded(trackId: String) = repository.observeDownloaded(trackId)
    suspend fun toggleDownload(track: Track) {
        repository.setDownloaded(track.id, !repository.isDownloaded(track.id))
    }
}
