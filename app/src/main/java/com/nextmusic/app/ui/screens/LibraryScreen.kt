package com.nextmusic.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.Playlist
import com.nextmusic.app.domain.model.Track
import com.nextmusic.app.ui.components.*
import com.nextmusic.app.ui.viewmodel.LibraryViewModel
import com.nextmusic.app.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    nav: androidx.navigation.NavController,
    vm: LibraryViewModel,
    playerVm: PlayerViewModel,
) {
    val liked by vm.likedTracks.collectAsState()
    val playlists by vm.userPlaylists.collectAsState()
    val savedAlbums by vm.savedAlbums.collectAsState()
    val favoriteArtists by vm.favoriteArtists.collectAsState()
    val recent by vm.recentTracks.collectAsState()
    val downloads by vm.downloadedTracks.collectAsState()
    val history by vm.history.collectAsState()
    val stats by vm.stats.collectAsState()
    val queue by playerVm.queue.collectAsState()
    val currentIndex by playerVm.currentIndex.collectAsState()
    val currentTrack = queue.getOrNull(currentIndex)
    val scope = rememberCoroutineScope()

    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Playlist?>(null) }
    var deleting by remember { mutableStateOf<Playlist?>(null) }
    var addTrack by remember { mutableStateOf<Track?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    fun openEditor(playlist: Playlist? = null) {
        editing = playlist
        name = playlist?.name ?: ""
        description = playlist?.description ?: ""
        showCreate = true
    }
    fun play(tracks: List<Track>, index: Int = 0) {
        if (tracks.isEmpty()) return
        playerVm.playTracks(tracks, index)
        nav.navigate("player")
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Моя музыка", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text("${stats.first} прослушиваний · ${stats.second} мин", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { openEditor() }) {
                    Icon(Icons.Filled.Add, contentDescription = "Создать плейлист", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item { SectionHeader("Любимые треки", action = "Слушать", onAction = { play(liked) }) }
        item {
            if (liked.isEmpty()) EmptyState("Пока нет любимых", "Отметьте трек сердечком в плеере")
            else TrackRows(
                liked, currentTrack?.id, liked.map { it.id }.toSet(),
                onTrackClick = { list, index -> play(list, index) },
                onLike = { track -> scope.launch { vm.toggleLike(track.id) } },
                onMore = { track -> addTrack = track },
            )
        }

        item { SectionHeader("Мои плейлисты", action = "Создать", onAction = { openEditor() }) }
        item {
            if (playlists.isEmpty()) EmptyState("Создайте первый плейлист", "Соберите свою коллекцию")
            else HorizontalCarousel {
                playlists.forEach { playlist ->
                    item {
                        Column {
                            PlaylistCard(playlist, onClick = { nav.navigate("playlist/${playlist.id}") })
                            Row(Modifier.width(160.dp), horizontalArrangement = Arrangement.Center) {
                                TextButton(onClick = { openEditor(playlist) }) { Text("Изменить", style = MaterialTheme.typography.labelSmall) }
                                TextButton(onClick = { deleting = playlist }) { Text("Удалить", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader("Сохранённые альбомы") }
        item {
            if (savedAlbums.isEmpty()) EmptyState("Нет сохранённых альбомов", "Откройте альбом и нажмите сохранить")
            else HorizontalCarousel {
                savedAlbums.forEach { album -> item { AlbumCard(album, onClick = { nav.navigate("album/${album.id}") }) } }
            }
        }

        item { SectionHeader("Любимые исполнители") }
        item {
            if (favoriteArtists.isEmpty()) EmptyState("Добавьте исполнителя в избранное", "Кнопка доступна на странице исполнителя")
            else HorizontalCarousel {
                favoriteArtists.forEach { artist -> item { ArtistCard(artist, onClick = { nav.navigate("artist/${artist.id}") }) } }
            }
        }

        item { SectionHeader("Недавно прослушанное", action = "Очистить", onAction = { scope.launch { vm.clearRecent() } }) }
        item {
            if (recent.isEmpty()) EmptyState("История пуста")
            else TrackRows(recent, currentTrack?.id, onTrackClick = { list, index -> play(list, index) })
        }

        item { SectionHeader("Загруженная музыка") }
        item {
            if (downloads.isEmpty()) EmptyState("Нет загруженных треков", "Откройте трек и включите офлайн-доступ")
            else TrackRows(
                downloads, currentTrack?.id, onTrackClick = { list, index -> play(list, index) },
                onMore = { track -> scope.launch { vm.toggleDownload(track) } },
            )
        }

        item { SectionHeader("История прослушиваний", action = "Очистить", onAction = { scope.launch { vm.clearHistory() } }) }
        item {
            if (history.isEmpty()) EmptyState("Пока нет истории")
            else Column(Modifier.padding(horizontal = 16.dp)) {
                history.take(12).forEach { (entry, track) ->
                    if (track != null) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${entry.playedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${entry.durationMs / 1000} с", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(if (editing == null) "Новый плейлист" else "Изменить плейлист") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Описание") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isBlank()) return@TextButton
                    scope.launch {
                        if (editing == null) vm.createPlaylist(name.trim(), description.trim())
                        else editing?.let { vm.renamePlaylist(it.id, name.trim(), description.trim()) }
                        showCreate = false
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Отмена") } },
        )
    }

    deleting?.let { playlist ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Удалить плейлист?") },
            text = { Text("«${playlist.name}» будет удалён. Треки останутся в каталоге.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { vm.deletePlaylist(playlist.id); deleting = null }
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Отмена") } },
        )
    }

    addTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { addTrack = null },
            title = { Text("Добавить в плейлист") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(12.dp))
                    if (playlists.isEmpty()) Text("Сначала создайте плейлист", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    playlists.forEach { playlist ->
                        TextButton(onClick = {
                            scope.launch { vm.addToPlaylist(playlist.id, track.id); addTrack = null }
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(playlist.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(Icons.Filled.Add, contentDescription = null)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { addTrack = null }) { Text("Закрыть") } },
        )
    }
}
