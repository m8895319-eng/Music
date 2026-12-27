package com.nextmusic.app.data.local.dao

import androidx.room.*
import com.nextmusic.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tracks: List<TrackEntity>)

    @Update
    suspend fun update(track: TrackEntity)

    @Query("SELECT * FROM tracks")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getById(id: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE source = :source")
    suspend fun getBySource(source: String): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :id")
    fun observeById(id: String): Flow<TrackEntity?>

    @Query("SELECT * FROM tracks WHERE genre = :genre")
    suspend fun getByGenre(genre: String): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE mood = :mood")
    suspend fun getByMood(mood: String): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE title LIKE '%' || :q || '%' OR artist LIKE '%' || :q || '%' OR album LIKE '%' || :q || '%' OR genre LIKE '%' || :q || '%' OR mood LIKE '%' || :q || '%'")
    suspend fun search(q: String): List<TrackEntity>

    @Query("UPDATE tracks SET playCount = playCount + 1 WHERE id = :id")
    suspend fun incrementPlayCount(id: String)

    @Query("SELECT DISTINCT genre FROM tracks")
    suspend fun getGenres(): List<String>
}

@Dao
interface ArtistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(artists: List<ArtistEntity>)

    @Query("SELECT * FROM artists")
    fun observeAll(): Flow<List<ArtistEntity>>

    @Query("SELECT * FROM artists WHERE id = :id")
    suspend fun getById(id: String): ArtistEntity?

    @Query("UPDATE artists SET isFavorite = :value WHERE id = :id")
    suspend fun setFavorite(id: String, value: Boolean)

    @Query("SELECT * FROM artists WHERE isFavorite = 1")
    fun observeFavorites(): Flow<List<ArtistEntity>>
}

@Dao
interface AlbumDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(albums: List<AlbumEntity>)

    @Query("SELECT * FROM albums")
    fun observeAll(): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM albums WHERE id = :id")
    suspend fun getById(id: String): AlbumEntity?

    @Query("UPDATE albums SET isSaved = :value WHERE id = :id")
    suspend fun setSaved(id: String, value: Boolean)

    @Query("SELECT * FROM albums WHERE isSaved = 1")
    fun observeSaved(): Flow<List<AlbumEntity>>
}

@Dao
interface PlaylistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(playlists: List<PlaylistEntity>)

    @Update
    suspend fun update(playlist: PlaylistEntity)

    @Delete
    suspend fun delete(playlist: PlaylistEntity)

    @Query("SELECT * FROM playlists")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getById(id: String): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE isSystem = 0 ORDER BY updatedAt DESC")
    fun observeUserPlaylists(): Flow<List<PlaylistEntity>>
}

@Dao
interface RecentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recent: RecentPlayEntity)

    @Query("SELECT * FROM recent_plays ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<RecentPlayEntity>>

    @Query("DELETE FROM recent_plays")
    suspend fun clear()
}

@Dao
interface RatingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rating: RatingEntity)

    @Query("SELECT * FROM ratings WHERE isLiked = 1")
    fun observeLiked(): Flow<List<RatingEntity>>

    @Query("SELECT * FROM ratings WHERE isDisliked = 1")
    fun observeDisliked(): Flow<List<RatingEntity>>

    @Query("SELECT trackId FROM ratings WHERE isLiked = 1")
    suspend fun getLikedIds(): List<String>

    @Query("SELECT trackId FROM ratings WHERE isDisliked = 1")
    suspend fun getDislikedIds(): List<String>

    @Query("SELECT * FROM ratings WHERE trackId = :id")
    suspend fun getForTrack(id: String): RatingEntity?
}

@Dao
interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: PlayHistoryEntity)

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT :limit")
    fun observeHistory(limit: Int): Flow<List<PlayHistoryEntity>>

    @Query("SELECT COUNT(*) FROM play_history")
    fun observeCount(): Flow<Int>

    @Query("SELECT SUM(durationMs) FROM play_history")
    fun observeTotalMs(): Flow<Long?>

    @Query("DELETE FROM play_history")
    suspend fun clear()
}

@Dao
interface DownloadDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(download: DownloadEntity)

    @Delete
    suspend fun delete(download: DownloadEntity)

    @Query("SELECT trackId FROM downloads")
    suspend fun getDownloadedIds(): List<String>

    @Query("SELECT * FROM downloads")
    fun observeAll(): Flow<List<DownloadEntity>>
}
