package com.nextmusic.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.Track

@Composable
fun TrackList(
    tracks: List<Track>,
    currentTrackId: String? = null,
    likedIds: Set<String> = emptySet(),
    onTrackClick: (List<Track>, Int) -> Unit,
    onLike: ((Track) -> Unit)? = null,
    onMore: ((Track) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.lazy.LazyColumn(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
        itemsIndexed(tracks) { index, track ->
            TrackRow(
                track = track,
                index = index + 1,
                isPlaying = currentTrackId == track.id,
                onClick = { onTrackClick(tracks, index) },
                onLike = onLike?.let { callback -> { callback(track) } },
                liked = track.id in likedIds,
                onMore = onMore?.let { callback -> { callback(track) } },
            )
        }
    }
}

@Composable
fun TrackRows(
    tracks: List<Track>,
    currentTrackId: String? = null,
    likedIds: Set<String> = emptySet(),
    onTrackClick: (List<Track>, Int) -> Unit,
    onLike: ((Track) -> Unit)? = null,
    onMore: ((Track) -> Unit)? = null,
    onMoveUp: ((Track, Int) -> Unit)? = null,
    onMoveDown: ((Track, Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        tracks.forEachIndexed { index, track ->
            TrackRow(
                track = track,
                index = index + 1,
                isPlaying = currentTrackId == track.id,
                liked = track.id in likedIds,
                onClick = { onTrackClick(tracks, index) },
                onLike = onLike?.let { callback -> { callback(track) } },
                onMore = onMore?.let { callback -> { callback(track) } },
                trailing = if (onMoveUp != null || onMoveDown != null) {
                    {
                        Row {
                            IconButton(
                                enabled = index > 0,
                                onClick = { onMoveUp?.invoke(track, index) },
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Переместить выше", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                enabled = index < tracks.lastIndex,
                                onClick = { onMoveDown?.invoke(track, index) },
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Переместить ниже", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                } else null,
            )
        }
    }
}

@Composable
fun TrackCarousel(
    tracks: List<Track>,
    onTrackClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(tracks) { _, track ->
            Column(
                modifier = Modifier
                    .width(142.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onTrackClick(track) },
            ) {
                TrackArtwork(
                    track = track,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(track.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        !track.isPlayable -> "${track.artist} · audio недоступен"
                        track.source == "demo" -> "${track.artist} · демо"
                        track.source == "openverse" -> "${track.artist} · CC"
                        track.source == "spotify" -> "${track.artist} · Spotify preview"
                        track.source == "local" -> "${track.artist} · устройство"
                        else -> track.artist
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun EmptyState(title: String, subtitle: String = "", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        if (subtitle.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
