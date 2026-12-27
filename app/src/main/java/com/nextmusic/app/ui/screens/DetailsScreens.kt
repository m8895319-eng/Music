package com.nextmusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.Track
import com.nextmusic.app.ui.components.*
import com.nextmusic.app.ui.viewmodel.LibraryViewModel
import com.nextmusic.app.ui.viewmodel.PlayerViewModel
import com.nextmusic.app.ui.viewmodel.RadioViewModel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailLayout(
    nav: androidx.navigation.NavController,
    title: String,
    content: LazyListScope.() -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { ScreenTopBar(nav = nav, title = title) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            content = content,
        )
    }
}

@Composable
private fun DetailHero(
    title: String,
    subtitle: String,
    colorStart: Long,
    colorEnd: Long,
    onPlay: () -> Unit,
    action: @Composable (() -> Unit)? = null,
    coverUrl: String = "",
) {
    Box(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(184.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(colorOf(colorStart).copy(alpha = 0.72f), Color(0xFF111316))))
            .padding(18.dp),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.headlineSmall, maxLines = 2)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, color = Color.White.copy(alpha = 0.76f), style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC7F464), contentColor = Color(0xFF11150A)),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Слушать")
                    }
                    if (action != null) {
                        Spacer(Modifier.width(8.dp))
                        action()
                    }
                }
            }
            Artwork(
                url = coverUrl,
                modifier = Modifier.size(112.dp),
                shape = RoundedCornerShape(16.dp),
                colorStart = colorStart,
                colorEnd = colorEnd,
                contentDescription = "Обложка: $title",
            )
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    nav: androidx.navigation.NavController,
    id: String,
    vm: LibraryViewModel,
    playerVm: PlayerViewModel,
) {
    val playlist by vm.playlist(id).collectAsState(initial = null)
    val tracks by vm.playlistTracks(id).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val title = playlist?.name ?: "Плейлист"
    fun moveTrack(index: Int, direction: Int) {
        if (playlist?.isSystem != false || index !in tracks.indices) return
        val destination = index + direction
        if (destination !in tracks.indices) return
        val ids = tracks.map { it.id }.toMutableList()
        ids.add(destination, ids.removeAt(index))
        scope.launch { vm.reorderPlaylist(id, ids) }
    }
    DetailLayout(nav, title) {
        item {
            if (playlist == null) EmptyState("Плейлист не найден")
            else DetailHero(
                title = playlist!!.name,
                subtitle = playlist!!.description.ifBlank { "${tracks.size} треков" },
                colorStart = playlist!!.colorStart,
                colorEnd = playlist!!.colorEnd,
                coverUrl = tracks.firstOrNull()?.coverUrl.orEmpty(),
                onPlay = {
                    if (tracks.isNotEmpty()) {
                        playerVm.playTracks(tracks)
                        nav.navigate("player")
                    }
                },
            )
        }
        if (tracks.isEmpty() && playlist != null) item { EmptyState("В плейлисте пока нет треков", "Добавьте их из раздела любимых") }
        if (tracks.isNotEmpty()) {
            item {
                TrackRows(
                    tracks = tracks,
                    onTrackClick = { list, index ->
                        playerVm.playTracks(list, index)
                        nav.navigate("player")
                    },
                    onMore = if (playlist!!.isSystem) null else {
                        { track -> scope.launch { vm.removeFromPlaylist(id, track.id) } }
                    },
                    onMoveUp = if (playlist!!.isSystem) null else {
                        { _, index -> moveTrack(index, -1) }
                    },
                    onMoveDown = if (playlist!!.isSystem) null else {
                        { _, index -> moveTrack(index, 1) }
                    },
                )
            }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    nav: androidx.navigation.NavController,
    id: String,
    vm: LibraryViewModel,
    playerVm: PlayerViewModel,
) {
    val album by vm.album(id).collectAsState(initial = null)
    val tracks by vm.albumTracks(id).collectAsState(initial = emptyList())
    val saved by vm.albumSaved(id).collectAsState(initial = false)
    val scope = rememberCoroutineScope()
    DetailLayout(nav, album?.title ?: "Альбом") {
        item {
            if (album == null) EmptyState("Альбом не найден")
            else DetailHero(
                title = album!!.title,
                subtitle = "${album!!.artist} · ${if (album!!.year > 0) album!!.year.toString() else "Openverse · CC"}",
                colorStart = album!!.colorStart,
                colorEnd = album!!.colorEnd,
                coverUrl = album!!.coverUrl,
                onPlay = {
                    if (tracks.isNotEmpty()) {
                        playerVm.playTracks(tracks)
                        nav.navigate("player")
                    }
                },
                action = {
                    IconButton(onClick = { scope.launch { vm.setAlbumSaved(id, !saved) } }) {
                        Icon(
                            if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Сохранить альбом",
                            tint = Color.White,
                        )
                    }
                },
            )
        }
        if (tracks.isNotEmpty()) item {
            TrackRows(tracks, onTrackClick = { list, index ->
                playerVm.playTracks(list, index)
                nav.navigate("player")
            })
        }
    }
}

@Composable
fun ArtistDetailScreen(
    nav: androidx.navigation.NavController,
    id: String,
    vm: LibraryViewModel,
    playerVm: PlayerViewModel,
) {
    val artist by vm.artist(id).collectAsState(initial = null)
    val tracks by vm.artistTracks(id).collectAsState(initial = emptyList())
    val favorite by vm.artistFavorite(id).collectAsState(initial = false)
    val scope = rememberCoroutineScope()
    DetailLayout(nav, artist?.name ?: "Исполнитель") {
        item {
            if (artist == null) EmptyState("Исполнитель не найден")
            else DetailHero(
                title = artist!!.name,
                subtitle = artist!!.genre + if (artist!!.monthlyListeners.isBlank()) "" else " · ${artist!!.monthlyListeners} слушателей",
                colorStart = artist!!.colorStart,
                colorEnd = artist!!.colorEnd,
                coverUrl = artist!!.imageUrl,
                onPlay = {
                    if (tracks.isNotEmpty()) {
                        playerVm.playTracks(tracks)
                        nav.navigate("player")
                    }
                },
                action = {
                    IconButton(onClick = { scope.launch { vm.setArtistFavorite(id, !favorite) } }) {
                        Icon(
                            if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Любимый исполнитель",
                            tint = Color.White,
                        )
                    }
                },
            )
        }
        if (tracks.isNotEmpty()) item {
            TrackRows(tracks, onTrackClick = { list, index ->
                playerVm.playTracks(list, index)
                nav.navigate("player")
            })
        }
    }
}

@Composable
fun GenreMoodScreen(
    nav: androidx.navigation.NavController,
    title: String,
    isGenre: Boolean,
    key: String,
    vm: LibraryViewModel,
    playerVm: PlayerViewModel,
) {
    val flow = remember(key, isGenre) { if (isGenre) vm.tracksByGenre(key) else vm.tracksByMood(key) }
    val tracks by flow.collectAsState(initial = emptyList())
    DetailLayout(nav, title) {
        item {
            DetailHero(
                title = title,
                subtitle = if (isGenre) "Треки в жанре $title" else "Подборка по настроению",
                colorStart = 0xFF6D28D9,
                colorEnd = 0xFF0F172A,
                onPlay = {
                    if (tracks.isNotEmpty()) {
                        playerVm.playTracks(tracks)
                        nav.navigate("player")
                    }
                },
            )
        }
        if (tracks.isEmpty()) item { EmptyState("Здесь пока нет треков") }
        if (tracks.isNotEmpty()) item {
            TrackRows(tracks, onTrackClick = { list, index ->
                playerVm.playTracks(list, index)
                nav.navigate("player")
            })
        }
    }
}

@Composable
fun RadioStationScreen(
    nav: androidx.navigation.NavController,
    id: String,
    vm: RadioViewModel,
    playerVm: PlayerViewModel,
) {
    val artistStations by vm.artistStations.collectAsState(initial = emptyList())
    val station = remember(id, artistStations) { (vm.stations + artistStations).firstOrNull { it.id == id } }
    val flow = remember(station) { station?.let { vm.tracksFor(it) } ?: flowOf(emptyList<Track>()) }
    val tracks by flow.collectAsState(initial = emptyList())
    DetailLayout(nav, station?.title ?: "Станция") {
        item {
            if (station == null) EmptyState("Станция не найдена")
            else DetailHero(
                title = station!!.title,
                subtitle = station!!.subtitle,
                colorStart = station!!.colorStart,
                colorEnd = station!!.colorEnd,
                onPlay = {
                    if (tracks.isNotEmpty()) {
                        playerVm.playTracks(tracks)
                        nav.navigate("player")
                    }
                },
            )
        }
        if (tracks.isEmpty() && station != null) item { EmptyState("Станция пока пуста") }
        if (tracks.isNotEmpty()) item {
            TrackRows(tracks, onTrackClick = { list, index ->
                playerVm.playTracks(list, index)
                nav.navigate("player")
            })
        }
    }
}
