package com.nextmusic.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.SearchResult
import com.nextmusic.app.domain.model.Track
import com.nextmusic.app.ui.components.*
import com.nextmusic.app.ui.viewmodel.PlayerViewModel
import com.nextmusic.app.ui.viewmodel.SearchViewModel

@Composable
fun SearchScreen(
    nav: androidx.navigation.NavController,
    vm: SearchViewModel,
    playerVm: PlayerViewModel,
) {
    val query by vm.query.collectAsState()
    val recent by vm.recentSearches.collectAsState()
    val popular by vm.popularSearches.collectAsState(initial = emptyList())
    val result by vm.results.collectAsState()
    val searching by vm.searching.collectAsState()
    val searchError by vm.searchError.collectAsState()

    fun submit(value: String) = vm.submitSearch(value)
    fun play(tracks: List<Track>, index: Int = 0) {
        val playable = tracks.filter { it.isPlayable }
        if (playable.isEmpty()) return
        val selected = tracks.getOrNull(index)
        val playableIndex = selected?.let { playable.indexOfFirst { track -> track.id == it.id } } ?: 0
        playerVm.playTracks(playable, playableIndex.coerceAtLeast(0))
        nav.navigate("player")
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Text("Поиск", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Библиотека и открытый CC-каталог", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            TextField(
                value = query,
                onValueChange = { vm.setQuery(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                placeholder = { Text("Песня, исполнитель или жанр") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.clearQuery() }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit(query) }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }

        if (searching) {
            item {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Ищем в библиотеке и Openverse…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (searchError != null) {
            item {
                Text(
                    searchError ?: "Ошибка поиска",
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        if (query.isBlank()) {
            item { SectionHeader("История поиска") }
            item {
                if (recent.isEmpty()) EmptyState("История пуста", "Начните вводить название или исполнителя")
                else SearchChips(recent, onClick = { submit(it) }, onRemove = { vm.removeRecent(it) })
            }
            item { SectionHeader("Популярные запросы") }
            item { SearchChips(popular, onClick = { submit(it) }) }
            item { SectionHeader("Обзор жанров") }
            item {
                val genres = listOf("Electronic", "Pop", "Jazz", "Ambient", "Rock", "Reggae")
                SearchChips(genres, onClick = { nav.navigate("genre/${Uri.encode(it)}") })
            }
            item {
                Text(
                    "Openverse возвращает только записи с указанной открытой лицензией.",
                    Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val data: SearchResult = result
            item {
                Text(
                    "Найдено: ${data.tracks.size + data.artists.size + data.albums.size + data.playlists.size}",
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (data.tracks.isNotEmpty()) {
                item { SectionHeader("Треки") }
                item {
                    TrackRows(
                        data.tracks,
                        onTrackClick = { list, index -> play(list, index) },
                    )
                }
            }
            if (data.artists.isNotEmpty()) {
                item { SectionHeader("Исполнители") }
                item {
                    HorizontalCarousel {
                        data.artists.forEach { artist -> item { ArtistCard(artist, onClick = { nav.navigate("artist/${artist.id}") }) } }
                    }
                }
            }
            if (data.albums.isNotEmpty()) {
                item { SectionHeader("Альбомы") }
                item {
                    HorizontalCarousel {
                        data.albums.forEach { album -> item { AlbumCard(album, onClick = { nav.navigate("album/${album.id}") }) } }
                    }
                }
            }
            if (data.playlists.isNotEmpty()) {
                item { SectionHeader("Плейлисты") }
                item {
                    HorizontalCarousel {
                        data.playlists.forEach { playlist -> item { PlaylistCard(playlist, onClick = { nav.navigate("playlist/${playlist.id}") }) } }
                    }
                }
            }
            if (searchError == null && !searching && data.tracks.isEmpty() && data.artists.isEmpty() && data.albums.isEmpty() && data.playlists.isEmpty()) {
                item { EmptyState("Ничего не найдено", "Попробуйте другое название или жанр") }
            }
        }
    }
}

@Composable
private fun SearchChips(
    values: List<String>,
    onClick: (String) -> Unit,
    onRemove: ((String) -> Unit)? = null,
) {
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(values) { value ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Chip(value, onClick = { onClick(value) })
                if (onRemove != null) {
                    IconButton(onClick = { onRemove(value) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Clear, contentDescription = "Удалить", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
