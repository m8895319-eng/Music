package com.nextmusic.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.Track
import com.nextmusic.app.ui.components.*
import com.nextmusic.app.ui.viewmodel.HomeViewModel
import com.nextmusic.app.ui.viewmodel.PlayerViewModel

@Composable
fun HomeScreen(
    nav: androidx.navigation.NavController,
    vm: HomeViewModel,
    playerVm: PlayerViewModel,
) {
    val allTracks by vm.allTracks.collectAsState(initial = emptyList())
    val catalogError by vm.catalogError.collectAsState(initial = null)
    val forYou by vm.forYou.collectAsState(initial = emptyList())
    val dailyMix by vm.dailyMix.collectAsState(initial = emptyList())
    val recent by vm.recentlyPlayed.collectAsState(initial = emptyList())
    val recommended by vm.recommended.collectAsState(initial = emptyList())
    val newReleases by vm.newReleases.collectAsState(initial = emptyList())
    val popular by vm.popularNow.collectAsState(initial = emptyList())
    val artists by vm.artists.collectAsState(initial = emptyList())
    val albums by vm.albums.collectAsState(initial = emptyList())
    val playlists by vm.playlists.collectAsState(initial = emptyList())
    val moods by vm.moods.collectAsState(initial = emptyList())
    val genres by vm.genres.collectAsState(initial = emptyList())
    val queue by playerVm.queue.collectAsState()
    val currentIndex by playerVm.currentIndex.collectAsState()
    val currentTrack = queue.getOrNull(currentIndex)

    fun openPlayer() = nav.navigate("player")
    fun play(tracks: List<Track>, index: Int = 0) {
        if (tracks.isEmpty()) return
        playerVm.playTracks(tracks, index)
        openPlayer()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        if (catalogError != null) {
            item {
                Text(
                    "Не удалось загрузить каталог: $catalogError",
                    Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else if (allTracks.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text("Загрузка каталога…", style = MaterialTheme.typography.bodyMedium)
                    LoadingRow(Modifier.fillMaxWidth())
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(vm.greeting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("NEXT MUSIC", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF22D3EE))))
                        .clickable { nav.navigate("profile") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Person, contentDescription = "Профиль", tint = Color.White)
                }
            }
        }

        item {
            HeroMix(
                tracks = dailyMix,
                onPlay = { play(dailyMix.take(8)) },
                onOpen = { nav.navigate("playlist/pl_dailymix") },
            )
        }

        item { SectionHeader("Для тебя", action = "Слушать", onAction = { play(forYou) }) }
        item {
            TrackCarousel(forYou, onTrackClick = { track -> play(forYou, forYou.indexOf(track).coerceAtLeast(0)) })
        }
        item { SectionHeader("Готовые подборки") }
        item {
            HorizontalCarousel {
                playlists.filter { it.isSystem }.take(5).forEach { playlist ->
                    item { PlaylistCard(playlist, onClick = { nav.navigate("playlist/${playlist.id}") }) }
                }
            }
        }

        item { SectionHeader("Твой микс", action = "Слушать", onAction = { play(dailyMix.take(8)) }) }
        item { TrackCarousel(dailyMix.take(10), onTrackClick = { track -> play(dailyMix, dailyMix.indexOf(track).coerceAtLeast(0)) }) }

        item { SectionHeader("Недавно прослушанное", action = "История", onAction = { nav.navigate("library") }) }
        item {
            if (recent.isEmpty()) EmptyState("Пока тихо", "Нажмите play — история появится здесь")
            else TrackCarousel(recent, onTrackClick = { track -> play(recent, recent.indexOf(track).coerceAtLeast(0)) })
        }

        item { SectionHeader("Рекомендуем тебе") }
        item { TrackCarousel(recommended, onTrackClick = { track -> play(recommended, recommended.indexOf(track).coerceAtLeast(0)) }) }

        item { SectionHeader("Новые релизы", action = "Все", onAction = { nav.navigate("playlist/pl_new") }) }
        item {
            TrackCarousel(newReleases, onTrackClick = { track -> play(newReleases, newReleases.indexOf(track).coerceAtLeast(0)) })
        }
        item { SectionHeader("Альбомы") }
        item {
            HorizontalCarousel {
                albums.sortedByDescending { it.year }.forEach { album ->
                    item { AlbumCard(album, onClick = { nav.navigate("album/${album.id}") }) }
                }
            }
        }

        item { SectionHeader("Популярное сейчас", action = "Все", onAction = { nav.navigate("playlist/pl_popular") }) }
        item { TrackCarousel(popular, onTrackClick = { track -> play(popular, popular.indexOf(track).coerceAtLeast(0)) }) }

        item { SectionHeader("Исполнители") }
        item {
            HorizontalCarousel {
                artists.forEach { artist ->
                    item { ArtistCard(artist, onClick = { nav.navigate("artist/${artist.id}") }) }
                }
            }
        }

        item { SectionHeader("Твоя музыка", action = "Открыть", onAction = { nav.navigate("library") }) }
        item {
            HorizontalCarousel {
                playlists.filter { !it.isSystem }.forEach { playlist ->
                    item { PlaylistCard(playlist, onClick = { nav.navigate("playlist/${playlist.id}") }) }
                }
                item {
                    PlaylistCard(
                        com.nextmusic.app.domain.model.Playlist(
                            id = "new_playlist", name = "+ Новый плейлист",
                            description = "Создай свою подборку", colorStart = 0xFF8B5CF6, colorEnd = 0xFFEC4899,
                        ),
                        onClick = { nav.navigate("library") },
                    )
                }
            }
        }

        item { SectionHeader("По настроению") }
        item {
            LazyMoodRow(moods) { mood -> nav.navigate("mood/${Uri.encode(mood)}") }
        }
        item { SectionHeader("По жанрам") }
        item {
            LazyMoodRow(genres) { genre -> nav.navigate("genre/${Uri.encode(genre)}") }
        }

        item {
            if (currentTrack != null) {
                Text(
                    "Сейчас: ${currentTrack.title}",
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun HeroMix(tracks: List<Track>, onPlay: () -> Unit, onOpen: () -> Unit) {
    Box(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(190.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFF111827))))
            .clickable { onOpen() }
            .padding(22.dp),
    ) {
        Column(Modifier.align(Alignment.CenterStart)) {
            Text("ТВОЙ МИКС #1", color = Color(0xFFC4B5FD), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Text("Музыка\nпод твоё настроение", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF4C1D95)),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Слушать", style = MaterialTheme.typography.labelLarge)
            }
        }
        Icon(
            Icons.Filled.GraphicEq, contentDescription = null,
            tint = Color(0xFF22D3EE), modifier = Modifier.size(100.dp).align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun LazyMoodRow(values: List<String>, onClick: (String) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(values) { value ->
            Chip(text = value.replaceFirstChar { it.uppercase() }, onClick = { onClick(value) })
        }
    }
}
