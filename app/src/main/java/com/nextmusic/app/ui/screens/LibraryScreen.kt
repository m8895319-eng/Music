package com.nextmusic.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.Playlist
import com.nextmusic.app.domain.model.Track
import com.nextmusic.app.ui.components.*
import com.nextmusic.app.ui.viewmodel.LibraryViewModel
import com.nextmusic.app.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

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
    val localTracks by vm.localTracks.collectAsState()
    val demoTracks by vm.demoTracks.collectAsState()
    val history by vm.history.collectAsState()
    val stats by vm.stats.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Playlist?>(null) }
    var deleting by remember { mutableStateOf<Playlist?>(null) }
    var addTrack by remember { mutableStateOf<Track?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var sortByName by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    vm.importLocalAudio(uri)
                    notice = "Audio-файл добавлен в библиотеку"
                    importError = null
                } catch (t: Throwable) {
                    importError = t.message ?: "Не удалось добавить файл"
                }
            }
        }
    }

    fun openEditor(playlist: Playlist? = null) {
        editing = playlist
        name = playlist?.name ?: ""
        description = playlist?.description ?: ""
        showCreate = true
    }

    fun play(tracks: List<Track>, index: Int = 0) {
        val playable = tracks.filter { it.isPlayable }
        if (playable.isEmpty()) return
        val selected = tracks.getOrNull(index)
        val playableIndex = selected?.let { playable.indexOfFirst { track -> track.id == it.id } } ?: 0
        playerVm.playTracks(playable, playableIndex.coerceAtLeast(0))
        nav.navigate("player")
    }

    val sortedPlaylists = if (sortByName) playlists.sortedBy { it.name.lowercase() } else playlists

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Библиотека", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text("${stats.first} прослушиваний · ${stats.second} мин", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { nav.navigate("import") }) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Перенести музыку", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { openEditor() }) {
                    Icon(Icons.Filled.Add, contentDescription = "Создать плейлист", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { audioPicker.launch(arrayOf("*/*")) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("С устройства")
                }
                OutlinedButton(onClick = { nav.navigate("import") }) { Text("Перенести музыку") }
            }
        }
        if (notice != null) item { Text(notice ?: "", Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
        if (importError != null) item { Text(importError ?: "", Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        item { SectionHeader("Любимые треки", action = "Слушать", onAction = { play(liked) }) }
        item {
            if (liked.isEmpty()) EmptyState("Пока нет любимых", "Отметьте трек сердечком в плеере")
            else TrackRows(
                liked, onTrackClick = { list, index -> play(list, index) },
                onLike = { track -> scope.launch { vm.toggleLike(track.id) } },
                onMore = { track -> addTrack = track },
            )
        }

        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Мои плейлисты", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { sortByName = !sortByName }) {
                    Icon(Icons.Filled.SortByAlpha, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (sortByName) "По названию" else "Сначала новые", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            if (playlists.isEmpty()) EmptyState("Создайте первый плейлист", "Соберите свою коллекцию или импортируйте экспорт")
            else HorizontalCarousel {
                sortedPlaylists.forEach { playlist ->
                    item {
                        Column {
                            PlaylistCard(playlist, onClick = { nav.navigate("playlist/${playlist.id}") })
                            Row(Modifier.width(148.dp), horizontalArrangement = Arrangement.Center) {
                                TextButton(onClick = { openEditor(playlist) }) { Text("Изменить", style = MaterialTheme.typography.labelSmall) }
                                TextButton(onClick = { deleting = playlist }) { Text("Удалить", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader("Локальная музыка", action = "Добавить", onAction = { audioPicker.launch(arrayOf("*/*")) }) }
        item {
            if (localTracks.isEmpty()) EmptyState("Здесь появятся ваши файлы", "Выберите audio с устройства — файл останется на этом телефоне")
            else TrackRows(localTracks, onTrackClick = { list, index -> play(list, index) })
        }

        if (savedAlbums.isNotEmpty()) {
            item { SectionHeader("Сохранённые альбомы") }
            item {
                HorizontalCarousel {
                    savedAlbums.forEach { album -> item { AlbumCard(album, onClick = { nav.navigate("album/${album.id}") }) } }
                }
            }
        }

        if (favoriteArtists.isNotEmpty()) {
            item { SectionHeader("Любимые исполнители") }
            item {
                HorizontalCarousel {
                    favoriteArtists.forEach { artist -> item { ArtistCard(artist, onClick = { nav.navigate("artist/${artist.id}") }) } }
                }
            }
        }

        item { SectionHeader("Недавно прослушанное", action = "Очистить", onAction = { scope.launch { vm.clearRecent() } }) }
        item {
            if (recent.isEmpty()) EmptyState("История пуста")
            else TrackRows(recent, onTrackClick = { list, index -> play(list, index) })
        }

        if (downloads.isNotEmpty()) {
            item { SectionHeader("Загруженная музыка") }
            item {
                TrackRows(
                    downloads,
                    onTrackClick = { list, index -> play(list, index) },
                    onMore = { track -> scope.launch { vm.toggleDownload(track) } },
                )
            }
        }

        item { SectionHeader("Демо-audio · тестовые сигналы") }
        item {
            if (demoTracks.isEmpty()) EmptyState("Демо-аудио не найдено")
            else TrackRows(demoTracks.take(6), onTrackClick = { list, index -> play(list, index) })
        }

        item { SectionHeader("История прослушиваний", action = "Очистить", onAction = { scope.launch { vm.clearHistory() } }) }
        item {
            if (history.isEmpty()) EmptyState("Пока нет истории")
            else Column(Modifier.padding(horizontal = 20.dp)) {
                history.take(12).forEach { (entry, track) ->
                    if (track != null) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    DateFormat.getDateTimeInstance().format(Date(entry.playedAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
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
                TextButton(onClick = { scope.launch { vm.deletePlaylist(playlist.id); deleting = null } }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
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
