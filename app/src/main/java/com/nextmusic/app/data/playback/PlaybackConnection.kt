package com.nextmusic.app.data.playback

import android.app.Application
import android.content.ComponentName
import android.graphics.drawable.BitmapDrawable
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.nextmusic.app.core.createGradientBitmap
import com.nextmusic.app.core.toPngBytes
import com.nextmusic.app.data.MusicRepository
import com.nextmusic.app.domain.model.RepeatMode
import com.nextmusic.app.domain.model.Track
import coil.ImageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Connects the UI to the shared Media3 [NextMusicPlaybackService]. */
@OptIn(UnstableApi::class)
class PlaybackConnection(
    private val app: Application,
    private val repository: MusicRepository,
) {
    private data class PendingPlay(
        val tracks: List<Track>,
        val startIndex: Int,
        val startPositionMs: Long,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val artworkLoader by lazy { ImageLoader.Builder(app).build() }

    private val _player = MutableStateFlow<Player?>(null)
    val player: StateFlow<Player?> = _player.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    fun clearError() {
        _error.value = null
    }

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _shuffle = MutableStateFlow(false)
    val shuffle: StateFlow<Boolean> = _shuffle.asStateFlow()

    private val _repeat = MutableStateFlow(RepeatMode.OFF)
    val repeat: StateFlow<RepeatMode> = _repeat.asStateFlow()

    private val _sleepMinutes = MutableStateFlow<Int?>(null)
    val sleepMinutes: StateFlow<Int?> = _sleepMinutes.asStateFlow()

    private var controller: MediaController? = null
    private var sleepJob: Job? = null
    private var pendingPlay: PendingPlay? = null
    private var playRequestId: Long = 0L
    private var activeMediaId: String? = null
    private var activeStartedAt: Long = 0L
    private var activeAccumulatedMs: Long = 0L
    private var lastRecordedMediaId: String? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val now = System.currentTimeMillis()
            if (activeMediaId != null) {
                if (isPlaying && activeStartedAt == 0L) {
                    activeStartedAt = now
                } else if (!isPlaying && activeStartedAt != 0L) {
                    activeAccumulatedMs += (now - activeStartedAt).coerceAtLeast(0L)
                    activeStartedAt = 0L
                }
            }
            _isPlaying.value = isPlaying
        }

        override fun onPlayerError(error: PlaybackException) {
            onIsPlayingChanged(false)
            _error.value = error.message ?: "Ошибка воспроизведения"
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            finalizeActive()
            _currentIndex.value = player()?.currentMediaItemIndex ?: 0
            mediaItem?.mediaId?.let { startTrack(it) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _shuffle.value = shuffleModeEnabled
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeat.value = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                else -> RepeatMode.OFF
            }
        }
    }

    private fun player(): Player? = _player.value

    init {
        val token = SessionToken(app, ComponentName(app, NextMusicPlaybackService::class.java))
        val controllerFuture = MediaController.Builder(app, token).buildAsync()
        controllerFuture.addListener({
            try {
                val newController = controllerFuture.get()
                controller = newController
                _player.value = newController
                newController.addListener(listener)
                _shuffle.value = newController.shuffleModeEnabled
                _repeat.value = when (newController.repeatMode) {
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    else -> RepeatMode.OFF
                }
                _currentIndex.value = newController.currentMediaItemIndex
                _isPlaying.value = newController.isPlaying

                scope.launch {
                    try {
                        val ids = (0 until newController.mediaItemCount).map {
                            newController.getMediaItemAt(it).mediaId
                        }
                        // Do not overwrite a play request made while connecting.
                        if (pendingPlay == null && ids.isNotEmpty()) {
                            val all = repository.observeTracks().first()
                            _queue.value = ids.mapNotNull { id -> all.firstOrNull { it.id == id } }
                            _currentIndex.value = newController.currentMediaItemIndex
                        }
                        pendingPlay?.let { request ->
                            pendingPlay = null
                            playTracks(request.tracks, request.startIndex, request.startPositionMs)
                        } ?: newController.currentMediaItem?.mediaId?.let { startTrack(it) }
                    } catch (t: Throwable) {
                        _error.value = t.message ?: "Не удалось восстановить очередь"
                    }
                }
            } catch (t: Throwable) {
                _error.value = t.message ?: "Не удалось подключить плеер"
            }
        }, ContextCompat.getMainExecutor(app))
    }

    private fun startTrack(mediaId: String) {
        if (activeMediaId == mediaId) return
        finalizeActive()
        activeMediaId = mediaId
        activeAccumulatedMs = 0L
        activeStartedAt = if (_isPlaying.value) System.currentTimeMillis() else 0L
        if (mediaId != lastRecordedMediaId) {
            lastRecordedMediaId = mediaId
            scope.launch(Dispatchers.IO) {
                runCatching { repository.recordPlay(mediaId) }
                    .onFailure { _error.value = it.message ?: "Не удалось сохранить историю" }
            }
        }
    }

    private fun finalizeActive() {
        val id = activeMediaId ?: return
        val currentSegment = if (activeStartedAt != 0L) {
            (System.currentTimeMillis() - activeStartedAt).coerceAtLeast(0L)
        } else {
            0L
        }
        val elapsed = activeAccumulatedMs + currentSegment
        activeMediaId = null
        activeStartedAt = 0L
        activeAccumulatedMs = 0L
        scope.launch(Dispatchers.IO) {
            runCatching { repository.recordHistory(id, elapsed) }
                .onFailure { _error.value = it.message ?: "Не удалось сохранить историю" }
        }
    }

    private suspend fun Track.toMediaItem(): MediaItem {
        val artwork = loadArtwork()
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkData(artwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(streamUrl)
            .setMediaMetadata(metadata)
            .build()
    }

    private suspend fun Track.loadArtwork(): ByteArray = withContext(Dispatchers.IO) {
        if (coverUrl.isNotBlank()) {
            try {
                val result = artworkLoader.execute(
                    ImageRequest.Builder(app).data(coverUrl).build(),
                )
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null) return@withContext bitmap.toPngBytes()
            } catch (_: Exception) {
                // The gradient fallback keeps playback and lock-screen controls usable.
            }
        }
        val bitmap = createGradientBitmap(256, 256, colorStart, colorEnd)
        val bytes = bitmap.toPngBytes()
        bitmap.recycle()
        bytes
    }

    // ---------- Commands ----------
    /** Returns false when the requested track cannot be played, so the UI can stay put. */
    fun playTracks(tracks: List<Track>, startIndex: Int = 0, startPositionMs: Long = 0L): Boolean {
        if (tracks.isEmpty()) {
            _error.value = "В этом подборе нет треков"
            return false
        }
        val requestedIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val selectedTrack = tracks[requestedIndex]
        if (!selectedTrack.isPlayable) {
            _error.value = if (selectedTrack.source == "spotify") {
                "У этого Spotify-трека нет audio preview. Полное воспроизведение требует официального Spotify SDK и Premium."
            } else {
                "Аудио для этого трека недоступно"
            }
            return false
        }
        // Never put an empty URI into ExoPlayer. Metadata without audio stays
        // visible in search, but is skipped when constructing the queue.
        val playable = tracks.filter { it.isPlayable }
        val selectedIndex = playable.indexOfFirst { it.id == selectedTrack.id }.coerceAtLeast(0)
        val requestId = ++playRequestId
        _queue.value = playable
        _currentIndex.value = selectedIndex
        val p = player()
        if (p == null) {
            pendingPlay = PendingPlay(playable, selectedIndex, startPositionMs.coerceAtLeast(0L))
            return true
        }
        pendingPlay = null
        scope.launch {
            try {
                val items = playable.map { it.toMediaItem() }
                if (requestId != playRequestId) return@launch
                p.setMediaItems(items, selectedIndex, startPositionMs.coerceAtLeast(0L))
                p.prepare()
                p.play()
                startTrack(items[selectedIndex].mediaId)
                _error.value = null
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                _error.value = t.message ?: "Не удалось запустить трек"
            }
        }
        return true
    }

    /** Rebuilds the playlist while preserving the current track whenever possible. */
    private fun replaceQueue(tracks: List<Track>) {
        val p = player() ?: run {
            _queue.value = tracks.filter { it.isPlayable }
            return
        }
        if (tracks.isEmpty()) {
            finalizeActive()
            p.clearMediaItems()
            _queue.value = emptyList()
            _currentIndex.value = 0
            _isPlaying.value = false
            return
        }
        val playable = tracks.filter { it.isPlayable }
        if (playable.isEmpty()) {
            _error.value = "В очереди нет доступного audio"
            return
        }
        val oldId = p.currentMediaItem?.mediaId
        val oldPosition = p.currentPosition
        val wasPlaying = p.playWhenReady
        val newIndex = playable.indexOfFirst { it.id == oldId }.let { if (it < 0) 0 else it }
        val keepPosition = oldId != null && oldId in playable.map { it.id }
        val requestId = ++playRequestId
        _queue.value = playable
        _currentIndex.value = newIndex
        scope.launch {
            try {
                val items = playable.map { it.toMediaItem() }
                if (requestId != playRequestId) return@launch
                p.setMediaItems(items, newIndex, if (keepPosition) oldPosition else 0L)
                p.prepare()
                _currentIndex.value = newIndex
                if (wasPlaying) {
                    p.play()
                    startTrack(items[newIndex].mediaId)
                }
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                _error.value = t.message ?: "Не удалось обновить очередь"
            }
        }
    }

    fun removeQueueItem(index: Int) {
        val tracks = _queue.value.toMutableList()
        if (index !in tracks.indices) return
        tracks.removeAt(index)
        replaceQueue(tracks)
    }

    fun moveQueueItem(from: Int, to: Int) {
        val tracks = _queue.value.toMutableList()
        if (from !in tracks.indices || to !in tracks.indices || from == to) return
        tracks.add(to, tracks.removeAt(from))
        replaceQueue(tracks)
    }

    fun playFromPlaylist(tracks: List<Track>, startIndex: Int = 0) = playTracks(tracks, startIndex)
    fun play() = player()?.play()
    fun pause() = player()?.pause()
    fun togglePlayPause() {
        if (player()?.isPlaying == true) pause() else play()
    }

    fun next() = player()?.seekToNextMediaItem()

    fun previous() {
        val p = player() ?: return
        if (p.currentPosition > 3000) p.seekTo(0L) else p.seekToPreviousMediaItem()
    }

    fun seekTo(ms: Long) = player()?.seekTo(ms.coerceAtLeast(0L))

    fun seekToIndex(index: Int) {
        val p = player() ?: return
        if (index in 0 until p.mediaItemCount) {
            p.seekTo(index, 0L)
            p.play()
            _currentIndex.value = index
            startTrack(p.getMediaItemAt(index).mediaId)
        }
    }

    fun setShuffle(enabled: Boolean) {
        player()?.shuffleModeEnabled = enabled
    }

    fun toggleShuffle() {
        setShuffle(!(player()?.shuffleModeEnabled ?: false))
    }

    fun cycleRepeat() {
        val p = player() ?: return
        p.repeatMode = when (p.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setVolume(v: Float) {
        player()?.volume = v.coerceIn(0f, 1f)
    }

    fun currentTrack(): Track? {
        val mediaId = player()?.currentMediaItem?.mediaId
        return _queue.value.firstOrNull { it.id == mediaId }
            ?: _queue.value.getOrNull(_currentIndex.value)
    }

    // ---------- Sleep timer ----------
    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _sleepMinutes.value = null
            return
        }
        _sleepMinutes.value = minutes
        sleepJob = scope.launch {
            delay(minutes.toLong() * 60_000L)
            pause()
            _sleepMinutes.value = null
        }
    }

    fun cancelSleepTimer() = setSleepTimer(null)

    fun release() {
        playRequestId += 1
        finalizeActive()
        sleepJob?.cancel()
        pendingPlay = null
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        _player.value = null
        _isPlaying.value = false
    }
}
