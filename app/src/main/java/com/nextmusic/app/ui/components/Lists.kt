package com.nextmusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.Album
import com.nextmusic.app.domain.model.Artist
import com.nextmusic.app.domain.model.Playlist
import com.nextmusic.app.domain.model.Track

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "—"
    val total = (ms / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

private fun Track.subtitle(): String = if (!isPlayable) {
    "$artist · audio недоступен"
} else when (source) {
    "demo" -> "$artist · демо-audio"
    "openverse" -> "$artist · Openverse CC"
    "spotify" -> "$artist · Spotify preview"
    "local" -> "$artist · устройство"
    else -> artist
}

@Composable
fun HorizontalCarousel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    content: LazyListScope.() -> Unit,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

@Composable
fun TrackRow(
    track: Track,
    index: Int? = null,
    isPlaying: Boolean = false,
    liked: Boolean = false,
    onClick: () -> Unit,
    onLike: (() -> Unit)? = null,
    onMore: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .testTag("track_${track.id}")
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.09f) else Color.Transparent,
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            TrackArtwork(track, Modifier.fillMaxSize(), RoundedCornerShape(12.dp))
            if (isPlaying) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = Color.White)
                }
            } else if (index != null) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Text("%02d".format(index), color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title, style = MaterialTheme.typography.bodyLarge,
                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                track.subtitle(), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (onLike != null) {
            IconButton(onClick = onLike) {
                Icon(
                    if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "like",
                    tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            trailing.invoke()
        } else {
            Text(
                if (track.isPlayable) formatDuration(track.durationMs) else "—",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        if (onMore != null) {
            IconButton(onClick = onMore) { Icon(Icons.Filled.MoreVert, contentDescription = "more", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
fun PlaylistCard(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NmCard(modifier = modifier, colorStart = playlist.colorStart, colorEnd = playlist.colorEnd, onClick = onClick) {
        Artwork(
            url = playlist.coverUrl,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            shape = RoundedCornerShape(12.dp),
            colorStart = playlist.colorStart,
            colorEnd = playlist.colorEnd,
            contentDescription = "Обложка плейлиста ${playlist.name}",
        )
        Spacer(Modifier.height(9.dp))
        Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(playlist.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ArtistCard(
    artist: Artist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.width(124.dp).clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Artwork(
            url = artist.imageUrl,
            modifier = Modifier.size(112.dp),
            shape = RoundedCornerShape(56.dp),
            colorStart = artist.colorStart,
            colorEnd = artist.colorEnd,
            contentDescription = "Исполнитель ${artist.name}",
        )
        Spacer(Modifier.height(8.dp))
        Text(artist.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val subtitle = artist.monthlyListeners.ifBlank { artist.genre }
        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
fun AlbumCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NmCard(modifier = modifier, colorStart = album.colorStart, colorEnd = album.colorEnd, onClick = onClick) {
        Artwork(
            url = album.coverUrl,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            shape = RoundedCornerShape(12.dp),
            colorStart = album.colorStart,
            colorEnd = album.colorEnd,
            contentDescription = "Обложка альбома ${album.title}",
        )
        Spacer(Modifier.height(9.dp))
        Text(album.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(album.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SquareTile(
    title: String,
    subtitle: String = "",
    colorStart: Long,
    colorEnd: Long,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(148.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(10.dp),
    ) {
        GradientCover(colorStart, colorEnd, modifier = Modifier.fillMaxWidth().aspectRatio(1.6f), shape = RoundedCornerShape(12.dp)) {
            icon?.let { Icon(it, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp)) }
        }
        Spacer(Modifier.height(9.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
