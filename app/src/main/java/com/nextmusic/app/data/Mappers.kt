package com.nextmusic.app.data

import com.nextmusic.app.data.local.entity.*
import com.nextmusic.app.domain.model.*

fun TrackEntity.toDomain(): Track = Track(
    id = id, title = title, artist = artist, artistId = artistId,
    album = album, albumId = albumId, genre = genre, mood = mood,
    durationMs = durationMs, streamUrl = streamUrl, coverUrl = coverUrl,
    coverAsset = "", audioAsset = audioAsset, lyrics = lyrics, playCount = playCount,
    isExplicit = isExplicit, releaseDate = releaseDate,
    colorStart = colorStart, colorEnd = colorEnd, sourceUrl = sourceUrl,
    source = source, externalUrl = externalUrl, attribution = attribution,
    license = license, licenseUrl = licenseUrl,
)

fun ArtistEntity.toDomain(): Artist = Artist(
    id = id, name = name, genre = genre, monthlyListeners = monthlyListeners,
    imageUrl = imageUrl, colorStart = colorStart, colorEnd = colorEnd,
)

fun AlbumEntity.toDomain(): Album = Album(
    id = id, title = title, artist = artist, year = year,
    trackIds = trackIds, coverUrl = coverUrl, colorStart = colorStart, colorEnd = colorEnd,
    isSaved = isSaved,
)

fun PlaylistEntity.toDomain(): Playlist = Playlist(
    id = id, name = name, description = description, trackIds = trackIds,
    coverUrl = coverUrl, isSystem = isSystem, colorStart = colorStart, colorEnd = colorEnd,
)
