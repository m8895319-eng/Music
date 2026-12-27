package com.nextmusic.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.nextmusic.app.data.local.AppDatabase
import com.nextmusic.app.data.local.entity.*
import com.nextmusic.app.data.remote.DemoCatalog
import com.nextmusic.app.data.remote.OpenverseCatalogDataSource
import com.nextmusic.app.data.remote.SpotifyCatalogDataSource
import com.nextmusic.app.data.store.SettingsStore
import com.nextmusic.app.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.util.UUID

class MusicRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val engine: RecommendationEngine = RecommendationEngine(),
) {
    private val _catalogError = MutableStateFlow<String?>(null)
    val catalogError: StateFlow<String?> = _catalogError.asStateFlow()

    private val _operationError = MutableStateFlow<String?>(null)
    val operationError: StateFlow<String?> = _operationError.asStateFlow()

    private val spotifyCatalogDataSource by lazy { SpotifyCatalogDataSource.create() }
    private val openverseCatalogDataSource by lazy { OpenverseCatalogDataSource.create() }

    fun reportCatalogError(error: Throwable) {
        _catalogError.value = error.message ?: "Не удалось загрузить каталог"
    }

    fun clearOperationError() {
        _operationError.value = null
    }

    fun reportOperationError(error: Throwable) {
        _operationError.value = error.message ?: "Операция не выполнена"
    }

    private val tracksFlow: Flow<List<Track>> =
        db.trackDao().observeAll().map { list -> list.map { it.toDomain() } }

    private val likedIds: Flow<Set<String>> =
        db.ratingDao().observeLiked().map { it.map { r -> r.trackId }.toSet() }
    private val dislikedIds: Flow<Set<String>> =
        db.ratingDao().observeDisliked().map { it.map { r -> r.trackId }.toSet() }
    private val favArtistIds: Flow<Set<String>> =
        db.artistDao().observeFavorites().map { it.map { a -> a.id }.toSet() }
    private val recentIds: Flow<List<String>> =
        db.recentDao().observeRecent(30).map { it.map { r -> r.trackId } }

    // ---------- Seeding ----------
    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        if (db.trackDao().getById("t01") == null) {
            val seed = DemoCatalog.all()
            db.trackDao().insertAll(seed.tracks)
            db.artistDao().insertAll(seed.artists)
            db.albumDao().insertAll(seed.albums)
            db.playlistDao().insertAll(seed.playlists)
        }
        // Real, openly licensed entries are separate from the generated demo audio.
        // Add newly bundled records on upgrade without replacing the user's library.
        val openverseSeed = OpenverseCatalogDataSource.seed()
        val existingIds = db.trackDao().getBySource("openverse").mapTo(mutableSetOf()) { it.id }
        if (openverseSeed.tracks.any { it.id !in existingIds }) {
            saveSeed(openverseSeed, includePlaylists = true)
        }
        _catalogError.value = null
    }

    /** Refreshes the public catalog without removing the user's library. */
    suspend fun refreshOpenverseCatalog(query: String = "music", force: Boolean = false) {
        val lastSync = settings.openverseSyncAt.first()
        if (!force && System.currentTimeMillis() - lastSync < 24L * 60L * 60L * 1000L) return
        try {
            val seed = openverseCatalogDataSource.search(query)
            saveSeed(seed, includePlaylists = true)
            settings.setOpenverseSyncAt(System.currentTimeMillis())
            _catalogError.value = null
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            reportCatalogError(t)
        }
    }

    /** Searches Openverse and stores only playable, openly licensed results. */
    suspend fun searchOpenverse(query: String): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val seed = openverseCatalogDataSource.search(query)
        saveSeed(seed)
        _catalogError.value = null
        seed.tracks.map { it.toDomain() }
    }

    private suspend fun saveSeed(seed: DemoCatalog.Seed, includePlaylists: Boolean = false) = withContext(Dispatchers.IO) {
        val oldTracks = db.trackDao().observeAll().first().associateBy { it.id }
        val downloaded = db.downloadDao().getDownloadedIds().toSet()
        val tracks = seed.tracks.map { fresh ->
            val old = oldTracks[fresh.id]
            when {
                old == null -> fresh
                fresh.id in downloaded -> fresh.copy(streamUrl = old.streamUrl)
                else -> fresh.copy(playCount = maxOf(fresh.playCount, old.playCount))
            }
        }
        val oldArtists = db.artistDao().observeAll().first().associateBy { it.id }
        val artists = seed.artists.map { fresh ->
            oldArtists[fresh.id]?.let { fresh.copy(isFavorite = it.isFavorite) } ?: fresh
        }
        val oldAlbums = db.albumDao().observeAll().first().associateBy { it.id }
        val albums = seed.albums.map { fresh ->
            oldAlbums[fresh.id]?.let { fresh.copy(isSaved = it.isSaved) } ?: fresh
        }
        db.trackDao().insertAll(tracks)
        db.artistDao().insertAll(artists)
        db.albumDao().insertAll(albums)
        if (includePlaylists && seed.playlists.isNotEmpty()) db.playlistDao().insertAll(seed.playlists)
    }

    /**
     * Adds Spotify search results without removing the local demo catalog.
     * The caller must obtain the OAuth token from a trusted backend; it is not
     * persisted by the repository or written into the application bundle.
     */
    suspend fun loadSpotifyCatalog(query: String, accessToken: String) = withContext(Dispatchers.IO) {
        if (query.isBlank()) {
            _catalogError.value = "Введите поисковый запрос для Spotify"
            return@withContext
        }
        if (accessToken.isBlank()) {
            _catalogError.value = "Для Spotify нужен OAuth access token от trusted backend"
            return@withContext
        }
        try {
            val seed = spotifyCatalogDataSource.search(query, accessToken)
            saveSeed(seed)
            _catalogError.value = null
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            reportCatalogError(t)
            throw t
        }
    }

    /** Copies a user-selected local audio file into app-private persistent storage. */
    suspend fun importLocalAudio(uri: Uri): Track = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = resolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
            } else null
        } ?: "local-audio"
        val input = resolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Не удалось открыть выбранный файл")
        val rawExtension = displayName.substringAfterLast('.', "")
        val extension = rawExtension.takeIf {
            it.length in 1..5 && it.all { char -> char.isLetterOrDigit() }
        }?.let { ".$it" }.orEmpty()
        val id = "local_${UUID.randomUUID()}"
        val file = File(context.filesDir, "local_music/$id$extension")
        file.parentFile?.mkdirs()
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
        val audioUrl = Uri.fromFile(file).toString()
        val title = displayName.substringBeforeLast('.').ifBlank { "Локальная запись" }
        val entity = TrackEntity(
            id = id,
            title = title,
            artist = "Локальная музыка",
            artistId = "local_artist",
            album = "Устройство",
            albumId = "local_album",
            genre = "Local",
            mood = "neutral",
            durationMs = 0L,
            streamUrl = audioUrl,
            audioAsset = "",
            lyrics = "",
            isExplicit = false,
            releaseDate = "",
            colorStart = 0xFFB8F2E6,
            colorEnd = 0xFF314B5C,
            sourceUrl = audioUrl,
            source = "local",
            attribution = "Локальный audio-файл пользователя",
        )
        db.trackDao().insertAll(listOf(entity))
        entity.toDomain()
    }

    /** Creates a playlist from metadata only; unmatched songs are reported, never fabricated. */
    suspend fun importPlaylist(batch: ImportBatch, favoriteMatches: Boolean = false): ImportReport =
        withContext(Dispatchers.IO) {
            val catalog = db.trackDao().observeAll().first()
                .map { it.toDomain() }
                .filter { it.source != "demo" && it.isPlayable }
            val report = PlaylistImporter().match(batch, catalog)
            val playlistId = "pl_import_${UUID.randomUUID().toString().take(8)}"
            val trackIds = report.matches.mapNotNull { it.track?.id }
            val firstCover = report.matches.firstNotNullOfOrNull { it.track?.coverUrl }.orEmpty()
            db.playlistDao().insert(
                PlaylistEntity(
                    id = playlistId,
                    name = batch.name.ifBlank { "Импортированный плейлист" },
                    description = "Импортировано · ${batch.source} · найдено ${trackIds.size} из ${batch.songs.size}",
                    trackIds = trackIds,
                    isSystem = false,
                    colorStart = 0xFFB8F2E6,
                    colorEnd = 0xFF314B5C,
                    updatedAt = System.currentTimeMillis(),
                    coverUrl = firstCover,
                ),
            )
            if (favoriteMatches) {
                trackIds.distinct().forEach { trackId ->
                    db.ratingDao().upsert(
                        RatingEntity(trackId, isLiked = true, updatedAt = System.currentTimeMillis()),
                    )
                }
            }
            report.copy(playlistId = playlistId)
        }

    // ---------- Catalog flows ----------
    fun observeTracks(): Flow<List<Track>> = tracksFlow
    fun observeTracksBySource(source: String): Flow<List<Track>> =
        tracksFlow.map { tracks -> tracks.filter { it.source == source } }
    fun observeOpenverseTracks(): Flow<List<Track>> = observeTracksBySource("openverse")
    fun observeDemoTracks(): Flow<List<Track>> = observeTracksBySource("demo")
    fun observeLocalTracks(): Flow<List<Track>> = observeTracksBySource("local")
    private val catalogTracksFlow: Flow<List<Track>> =
        tracksFlow.map { tracks -> tracks.filter { it.source != "demo" } }
    fun observeCatalogTracks(): Flow<List<Track>> = catalogTracksFlow

    fun observeArtists(): Flow<List<Artist>> =
        db.artistDao().observeAll().map { it.map { e -> e.toDomain() } }
    fun observeAlbums(): Flow<List<Album>> =
        db.albumDao().observeAll().map { it.map { e -> e.toDomain() } }
    fun observeCatalogArtists(): Flow<List<Artist>> =
        observeArtists().map { artists -> artists.filter { it.id.startsWith("openverse_") || it.id.startsWith("spotify_") } }
    fun observeCatalogAlbums(): Flow<List<Album>> =
        observeAlbums().map { albums -> albums.filter { it.id.startsWith("openverse_") || it.id.startsWith("spotify_") } }
    fun observeSavedAlbums(): Flow<List<Album>> =
        db.albumDao().observeSaved().map { it.map { e -> e.toDomain() } }
    fun observePlaylists(): Flow<List<Playlist>> =
        db.playlistDao().observeAll().map { it.map { e -> e.toDomain() } }
    fun observeUserPlaylists(): Flow<List<Playlist>> =
        db.playlistDao().observeUserPlaylists().map { it.map { e -> e.toDomain() } }

    fun observeTrack(id: String): Flow<Track?> =
        db.trackDao().observeById(id).map { it?.toDomain() }

    fun observePlaylist(id: String): Flow<Playlist?> =
        observePlaylists().map { it.firstOrNull { p -> p.id == id } }

    fun observeAlbum(id: String): Flow<Album?> =
        observeAlbums().map { it.firstOrNull { a -> a.id == id } }

    fun observeArtist(id: String): Flow<Artist?> =
        observeArtists().map { it.firstOrNull { a -> a.id == id } }

    fun observePlaylistTracks(id: String): Flow<List<Track>> =
        observePlaylist(id).combine(tracksFlow) { playlist, all ->
            playlist?.trackIds?.mapNotNull { trackId -> all.firstOrNull { it.id == trackId } } ?: emptyList()
        }

    fun observeAlbumTracks(id: String): Flow<List<Track>> =
        observeAlbum(id).combine(tracksFlow) { album, all ->
            album?.trackIds?.mapNotNull { trackId -> all.firstOrNull { it.id == trackId } } ?: emptyList()
        }

    fun observeArtistTracks(id: String): Flow<List<Track>> =
        observeTracks().map { tracks -> tracks.filter { it.artistId == id } }

    fun observeTracksByIds(ids: List<String>): Flow<List<Track>> =
        tracksFlow.map { all -> ids.mapNotNull { id -> all.firstOrNull { t -> t.id == id } } }

    fun observeRecentTracks(limit: Int = 12): Flow<List<Track>> =
        db.recentDao().observeRecent(limit).combine(tracksFlow) { recents, all ->
            recents.mapNotNull { r -> all.firstOrNull { it.id == r.trackId } }
        }

    fun observeLikedTracks(): Flow<List<Track>> =
        db.ratingDao().observeLiked().combine(tracksFlow) { ratings, all ->
            ratings.mapNotNull { r -> all.firstOrNull { it.id == r.trackId } }
        }

    fun observeFavoriteArtists(): Flow<List<Artist>> =
        db.artistDao().observeFavorites().map { it.map { e -> e.toDomain() } }

    fun observeDownloadedTracks(): Flow<List<Track>> =
        db.downloadDao().observeAll().combine(tracksFlow) { dl, all ->
            val ids = dl.map { it.trackId }.toSet()
            all.filter { it.id in ids }
        }

    fun observeHistory(): Flow<List<Pair<PlayHistoryEntity, Track?>>> =
        db.historyDao().observeHistory(100).combine(tracksFlow) { hist, all ->
            hist.map { h -> h to all.firstOrNull { it.id == h.trackId } }
        }

    fun observeStats(): Flow<Pair<Int, Int>> = // (plays, minutes)
        db.historyDao().observeCount().combine(db.historyDao().observeTotalMs()) { c, ms ->
            (c ?: 0) to ((ms ?: 0L) / 60000).toInt()
        }

    fun search(query: String): Flow<SearchResult> = flow {
        val q = query.trim()
        if (q.isBlank()) {
            emit(SearchResult())
            return@flow
        }
        val trackEntities = db.trackDao().search(q)
        val artistEntities = withContext(Dispatchers.IO) {
            db.artistDao().observeAll().first().filter {
                it.name.contains(q, true) || it.genre.contains(q, true)
            }
        }
        val albumEntities = withContext(Dispatchers.IO) {
            db.albumDao().observeAll().first().filter {
                it.title.contains(q, true) || it.artist.contains(q, true)
            }
        }
        val playlistEntities = withContext(Dispatchers.IO) {
            db.playlistDao().observeAll().first().filter {
                it.name.contains(q, true) || it.description.contains(q, true)
            }
        }
        emit(
            SearchResult(
                tracks = trackEntities.map { it.toDomain() },
                artists = artistEntities.map { it.toDomain() },
                albums = albumEntities.map { it.toDomain() },
                playlists = playlistEntities.map { it.toDomain() },
            )
        )
    }.flowOn(Dispatchers.IO)

    // ---------- Signals & recommendations ----------
    private val signalsFlow: Flow<RecommendationEngine.Signals> =
        combine(catalogTracksFlow, likedIds, dislikedIds, recentIds, favArtistIds) { tracks, liked, disliked, recent, favArt ->
            val likedTracks = tracks.filter { it.id in liked }
            val recentTracks = tracks.filter { it.id in recent }
            val genreScore = mutableMapOf<String, Int>()
            val moodScore = mutableMapOf<String, Int>()
            (likedTracks + recentTracks).forEach {
                genreScore[it.genre] = (genreScore[it.genre] ?: 0) + 2
                moodScore[it.mood] = (moodScore[it.mood] ?: 0) + 2
            }
            recentTracks.forEach {
                genreScore[it.genre] = (genreScore[it.genre] ?: 0) + 1
                moodScore[it.mood] = (moodScore[it.mood] ?: 0) + 1
            }
            val topGenres = genreScore.entries.sortedByDescending { it.value }.take(4).map { it.key }.toSet()
            val topMoods = moodScore.entries.sortedByDescending { it.value }.take(3).map { it.key }.toSet()
            RecommendationEngine.Signals(
                likedIds = liked, dislikedIds = disliked, recentTrackIds = recent,
                favoriteArtistIds = favArt, topGenres = topGenres, topMoods = topMoods,
            )
        }

    fun forYou(): Flow<List<Track>> =
        signalsFlow.combine(catalogTracksFlow) { sig, tracks -> engine.recommend(tracks, sig) }

    fun dailyMix(): Flow<List<Track>> =
        signalsFlow.combine(catalogTracksFlow) { sig, tracks -> engine.dailyMix(tracks, sig) }

    fun recommended(): Flow<List<Track>> =
        signalsFlow.combine(catalogTracksFlow) { sig, tracks -> engine.similarToLiked(tracks, sig) }

    fun newReleases(): Flow<List<Track>> =
        catalogTracksFlow.map { it.sortedWith(compareByDescending<Track> { t -> t.releaseDate.isNotBlank() }.thenByDescending { it.releaseDate }).take(12) }

    fun popularNow(): Flow<List<Track>> =
        catalogTracksFlow.map { it.sortedByDescending { t -> t.playCount }.take(12) }

    fun byMood(mood: String): Flow<List<Track>> =
        catalogTracksFlow.map { it.filter { t -> t.mood == mood } }

    fun byGenre(genre: String): Flow<List<Track>> =
        catalogTracksFlow.map { it.filter { t -> t.genre.equals(genre, ignoreCase = true) || t.genre.contains(genre, ignoreCase = true) } }

    // ---------- Playback-side operations ----------
    suspend fun recordPlay(trackId: String) = withContext(Dispatchers.IO) {
        db.recentDao().insert(RecentPlayEntity(trackId, System.currentTimeMillis()))
        db.trackDao().incrementPlayCount(trackId)
    }

    suspend fun recordHistory(trackId: String, durationMs: Long) = withContext(Dispatchers.IO) {
        db.historyDao().insert(PlayHistoryEntity(trackId = trackId, playedAt = System.currentTimeMillis(), durationMs = durationMs))
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) { db.historyDao().clear() }
    suspend fun clearRecent() = withContext(Dispatchers.IO) { db.recentDao().clear() }

    // ---------- Ratings ----------
    suspend fun isLiked(trackId: String): Boolean =
        db.ratingDao().getForTrack(trackId)?.isLiked ?: false

    suspend fun toggleLike(trackId: String) = withContext(Dispatchers.IO) {
        val cur = db.ratingDao().getForTrack(trackId)
        val liked = !(cur?.isLiked ?: false)
        db.ratingDao().upsert(
            RatingEntity(trackId, isLiked = liked, isDisliked = false, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun toggleDislike(trackId: String) = withContext(Dispatchers.IO) {
        val cur = db.ratingDao().getForTrack(trackId)
        val disliked = !(cur?.isDisliked ?: false)
        db.ratingDao().upsert(
            RatingEntity(trackId, isLiked = false, isDisliked = disliked, updatedAt = System.currentTimeMillis())
        )
    }

    fun observeLiked(trackId: String): Flow<Boolean> =
        db.ratingDao().observeLiked().map { it.any { r -> r.trackId == trackId } }

    fun observeDisliked(trackId: String): Flow<Boolean> =
        db.ratingDao().observeDisliked().map { it.any { r -> r.trackId == trackId } }

    suspend fun applyCloudLiked(trackIds: Set<String>) = withContext(Dispatchers.IO) {
        val current = db.ratingDao().getLikedIds().toSet()
        (current - trackIds).forEach { if (isLiked(it)) toggleLike(it) }
        (trackIds - current).forEach { if (!isLiked(it)) toggleLike(it) }
    }

    // ---------- Artists ----------
    suspend fun setArtistFavorite(artistId: String, value: Boolean) = withContext(Dispatchers.IO) {
        db.artistDao().setFavorite(artistId, value)
    }

    suspend fun setAlbumSaved(albumId: String, value: Boolean) = withContext(Dispatchers.IO) {
        db.albumDao().setSaved(albumId, value)
    }

    fun observeAlbumSaved(albumId: String): Flow<Boolean> =
        observeSavedAlbums().map { albums -> albums.any { it.id == albumId } }

    fun observeArtistFavorite(artistId: String): Flow<Boolean> =
        db.artistDao().observeFavorites().map { it.any { a -> a.id == artistId } }

    // ---------- Playlists (CRUD) ----------
    suspend fun createPlaylist(name: String, description: String = ""): String = withContext(Dispatchers.IO) {
        val id = "pl_user_${UUID.randomUUID().toString().take(8)}"
        db.playlistDao().insert(
            PlaylistEntity(
                id = id, name = name, description = description, trackIds = emptyList(),
                isSystem = false, colorStart = 0xFF8B5CF6, colorEnd = 0xFF22D3EE,
                updatedAt = System.currentTimeMillis(),
            )
        )
        id
    }

    suspend fun updatePlaylistMeta(id: String, name: String, description: String) = withContext(Dispatchers.IO) {
        val cur = db.playlistDao().getById(id) ?: return@withContext
        db.playlistDao().update(cur.copy(name = name, description = description, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deletePlaylist(id: String) = withContext(Dispatchers.IO) {
        db.playlistDao().getById(id)?.let { db.playlistDao().delete(it) }
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        val cur = db.playlistDao().getById(playlistId) ?: return@withContext
        if (trackId in cur.trackIds) return@withContext
        db.playlistDao().update(cur.copy(trackIds = cur.trackIds + trackId, updatedAt = System.currentTimeMillis()))
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        val cur = db.playlistDao().getById(playlistId) ?: return@withContext
        db.playlistDao().update(cur.copy(trackIds = cur.trackIds - trackId, updatedAt = System.currentTimeMillis()))
    }

    suspend fun reorderPlaylist(playlistId: String, trackIds: List<String>) = withContext(Dispatchers.IO) {
        val cur = db.playlistDao().getById(playlistId) ?: return@withContext
        db.playlistDao().update(cur.copy(trackIds = trackIds, updatedAt = System.currentTimeMillis()))
    }

    // ---------- Downloads (offline) ----------
    private fun downloadFile(trackId: String): File = File(context.filesDir, "downloads/${trackId}.audio")

    private fun originalUrl(track: TrackEntity): String = track.sourceUrl.ifBlank {
        if (track.audioAsset.isNotBlank()) "asset:///audio/${track.audioAsset}" else track.streamUrl
    }

    private suspend fun setDownloadedInternal(trackId: String, downloaded: Boolean) = withContext(Dispatchers.IO) {
        val track = db.trackDao().getById(trackId) ?: return@withContext
        if (downloaded && track.source !in setOf("demo", "local")) {
            throw IllegalStateException("Для этого онлайн-источника офлайн-копия отключена. Откройте оригинал на сайте правообладателя.")
        }
        val file = downloadFile(trackId)
        if (downloaded) {
            if (!file.exists() || file.length() == 0L) {
                val sourceUrl = originalUrl(track)
                val input = when {
                    sourceUrl.startsWith("asset:///") -> context.assets.open(sourceUrl.removePrefix("asset:///"))
                    sourceUrl.startsWith("file:") -> File(java.net.URI(sourceUrl)).inputStream()
                    else -> URL(sourceUrl).openStream()
                }
                file.parentFile?.mkdirs()
                input.use { source -> file.outputStream().use { source.copyTo(it) } }
            }
            val localUrl = "file://${file.absolutePath}"
            if (track.streamUrl != localUrl) {
                db.trackDao().update(track.copy(streamUrl = localUrl))
            }
            db.downloadDao().insert(DownloadEntity(trackId, System.currentTimeMillis()))
        } else {
            file.delete()
            if (track.streamUrl != originalUrl(track)) {
                db.trackDao().update(track.copy(streamUrl = originalUrl(track)))
            }
            db.downloadDao().delete(DownloadEntity(trackId, 0L))
        }
    }

    suspend fun setDownloaded(trackId: String, downloaded: Boolean) {
        clearOperationError()
        try {
            setDownloadedInternal(trackId, downloaded)
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            reportOperationError(t)
        }
    }

    suspend fun isDownloaded(trackId: String): Boolean =
        db.downloadDao().getDownloadedIds().contains(trackId)

    fun observeDownloaded(trackId: String): Flow<Boolean> =
        observeDownloadedTracks().map { it.any { t -> t.id == trackId } }

    // ---------- Settings passthrough ----------
    val settingsStore: SettingsStore get() = settings
}
