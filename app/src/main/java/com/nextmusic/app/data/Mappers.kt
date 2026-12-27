package com.nextmusic.app.data

import com.nextmusic.app.data.local.entity.*
import com.nextmusic.app.domain.model.*

fun TrackEntity.toDomain(): Track = Track(
    id = id, title = title, artist = artist, artistId = artistId,
    album = album, albumId = albumId, genre = genre, mood = mood,
    durationMs = durationMs, streamUrl = streamUrl, coverAsset = "",
    audioAsset = audioAsset, lyrics = lyrics, playCount = playCount,
    isExplicit = isExplicit, releaseDate = releaseDate,
    colorStart = colorStart, colorEnd = colorEnd,
    sourceUrl = sourceUrl,
)

fun ArtistEntity.toDomain(): Artist = Artist(
    id = id, name = name, genre = genre, monthlyListeners = monthlyListeners,
    colorStart = colorStart, colorEnd = colorEnd,
)

fun AlbumEntity.toDomain(): Album = Album(
    id = id, title = title, artist = artist, year = year,
    trackIds = trackIds, coverUrl = "", colorStart = colorStart, colorEnd = colorEnd,
    isSaved = isSaved,
)

fun PlaylistEntity.toDomain(): Playlist = Playlist(
    id = id, name = name, description = description, trackIds = trackIds,
    coverUrl = "", isSystem = isSystem, colorStart = colorStart, colorEnd = colorEnd,
)
