package com.nextmusic.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    fun submit(value: String) {
        vm.submitSearch(value)
    }
    fun play(tracks: List<Track>, index: Int = 0) {
        if (tracks.isEmpty()) return
        playerVm.playTracks(tracks, index)
        nav.navigate("player")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            TextField(
                value = query,
                onValueChange = { vm.setQuery(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                placeholder = { Text("Песни, исполнители, альбомы, жанры") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.clearQuery() }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        }

        if (searching) {
            item {
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Ищем…", style = MaterialTheme.typography.bodyMedium)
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
                val genres = listOf("Electronic", "Synthwave", "Lo-fi", "Pop", "Hip-Hop", "Ambient", "Rock", "Jazz")
                SearchChips(genres, onClick = { nav.navigate("genre/${Uri.encode(it)}") })
            }
        } else {
            val data: SearchResult = result
            item {
                Text(
                    "Результаты: ${data.tracks.size + data.artists.size + data.albums.size + data.playlists.size}",
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (data.tracks.isNotEmpty()) {
                item { SectionHeader("Треки") }
                item { TrackCarousel(data.tracks, onTrackClick = { track -> play(data.tracks, data.tracks.indexOf(track).coerceAtLeast(0)) }) }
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
            if (searchError == null && data.tracks.isEmpty() && data.artists.isEmpty() && data.albums.isEmpty() && data.playlists.isEmpty()) {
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
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(values) { value ->
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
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
