package com.nextmusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    LazyColumn(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
        itemsIndexed(tracks) { index, track ->
            val liked = track.id in likedIds
            val likeCallback = onLike
            val moreCallback = onMore
            val likeAction: (() -> Unit)? = likeCallback?.let { callback -> { callback(track) } }
            val moreAction: (() -> Unit)? = moreCallback?.let { callback -> { callback(track) } }
            TrackRow(
                track = track,
                index = index + 1,
                isPlaying = currentTrackId == track.id,
                onClick = { onTrackClick(tracks, index) },
                onLike = likeAction,
                liked = liked,
                onMore = moreAction,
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
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        tracks.forEachIndexed { index, track ->
            val likeCallback = onLike
            val moreCallback = onMore
            val likeAction: (() -> Unit)? = likeCallback?.let { callback -> { callback(track) } }
            val moreAction: (() -> Unit)? = moreCallback?.let { callback -> { callback(track) } }
            TrackRow(
                track = track,
                index = index + 1,
                isPlaying = currentTrackId == track.id,
                liked = track.id in likedIds,
                onClick = { onTrackClick(tracks, index) },
                onLike = likeAction,
                onMore = moreAction,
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
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(tracks) { _, track ->
            Column(
                modifier = Modifier
                    .width(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onTrackClick(track) },
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(colorOf(track.colorStart), colorOf(track.colorEnd)))),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(track.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun EmptyState(title: String, subtitle: String = "", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        if (subtitle.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
