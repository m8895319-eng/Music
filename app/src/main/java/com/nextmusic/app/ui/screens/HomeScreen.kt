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
    val demoTracks by vm.demoTracks.collectAsState(initial = emptyList())
    val catalogError by vm.catalogError.collectAsState(initial = null)
    val forYou by vm.forYou.collectAsState(initial = emptyList())
    val dailyMix by vm.dailyMix.collectAsState(initial = emptyList())
    val recommended by vm.recommended.collectAsState(initial = emptyList())
    val newReleases by vm.newReleases.collectAsState(initial = emptyList())
    val popular by vm.popularNow.collectAsState(initial = emptyList())
    val artists by vm.artists.collectAsState(initial = emptyList())
    val albums by vm.albums.collectAsState(initial = emptyList())
    val playlists by vm.playlists.collectAsState(initial = emptyList())
    val moods by vm.moods.collectAsState(initial = emptyList())
    val genres by vm.genres.collectAsState(initial = emptyList())
    val openPlaylists = playlists.filter { it.id.startsWith("pl_open_") }

    fun play(tracks: List<Track>, index: Int = 0) {
        if (playerVm.playTracks(tracks, index)) nav.navigate("player")
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandMark(size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("NEXT MUSIC", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(5.dp))
                    Text(vm.greeting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Твоя музыка,\nбез лишнего шума.", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = { nav.navigate("import") }) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Перенести музыку", tint = MaterialTheme.colorScheme.primary)
                }
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { nav.navigate("profile") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Person, contentDescription = "Профиль", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        if (catalogError != null) {
            item {
                Surface(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Openverse временно недоступен. Сохранённый каталог и демо-audio работают.",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        TextButton(onClick = { vm.refreshCatalog() }) { Text("Повторить") }
                    }
                }
            }
        } else if (allTracks.isEmpty()) {
            item { EmptyState("Каталог загружается", "Покажем реальные CC-записи и обложки") }
        }

        item {
            HeroMix(
                tracks = dailyMix.ifEmpty { newReleases.ifEmpty { allTracks } },
                onPlay = { play(dailyMix.ifEmpty { newReleases.ifEmpty { allTracks } }) },
                onOpen = { nav.navigate("playlist/pl_open_mix") },
            )
        }

        if (forYou.isNotEmpty()) {
            item { SectionHeader("Для тебя", action = "Слушать", onAction = { play(forYou) }) }
            item { TrackCarousel(forYou, onTrackClick = { track -> play(forYou, forYou.indexOf(track).coerceAtLeast(0)) }) }
        }

        item { SectionHeader("Новые в каталоге", action = "Все", onAction = { nav.navigate("playlist/pl_open_new") }) }
        item { TrackCarousel(newReleases.ifEmpty { allTracks }, onTrackClick = { track ->
            val values = newReleases.ifEmpty { allTracks }
            play(values, values.indexOf(track).coerceAtLeast(0))
        }) }

        if (openPlaylists.isNotEmpty()) {
            item { SectionHeader("Подборки Openverse") }
            item {
                HorizontalCarousel {
                    openPlaylists.forEach { playlist ->
                        item { PlaylistCard(playlist, onClick = { nav.navigate("playlist/${playlist.id}") }) }
                    }
                }
            }
        }

        if (recommended.isNotEmpty()) {
            item { SectionHeader("Рекомендуем тебе") }
            item { TrackCarousel(recommended, onTrackClick = { track -> play(recommended, recommended.indexOf(track).coerceAtLeast(0)) }) }
        }

        item { SectionHeader("Популярное в NEXT MUSIC") }
        item { TrackCarousel(popular.ifEmpty { allTracks }, onTrackClick = { track ->
            val values = popular.ifEmpty { allTracks }
            play(values, values.indexOf(track).coerceAtLeast(0))
        }) }

        if (albums.isNotEmpty()) {
            item { SectionHeader("Альбомы") }
            item {
                HorizontalCarousel {
                    albums.forEach { album -> item { AlbumCard(album, onClick = { nav.navigate("album/${album.id}") }) } }
                }
            }
        }

        if (artists.isNotEmpty()) {
            item { SectionHeader("Исполнители") }
            item {
                HorizontalCarousel {
                    artists.forEach { artist -> item { ArtistCard(artist, onClick = { nav.navigate("artist/${artist.id}") }) } }
                }
            }
        }

        item { SectionHeader("По настроению") }
        item { LazyMoodRow(moods) { mood -> nav.navigate("mood/${Uri.encode(mood)}") } }
        item { SectionHeader("По жанрам") }
        item { LazyMoodRow(genres) { genre -> nav.navigate("genre/${Uri.encode(genre)}") } }

        item {
            SectionHeader(
                "Демо-audio · отдельно",
                action = "Библиотека",
                onAction = { nav.navigate("library") },
            )
        }
        item {
            if (demoTracks.isEmpty()) {
                EmptyState("Демо-аудио не найдено", "Оно хранится отдельно от реального каталога")
            } else {
                TrackCarousel(demoTracks.take(4), onTrackClick = { track -> play(demoTracks, demoTracks.indexOf(track).coerceAtLeast(0)) })
            }
        }
        item {
            Text(
                "Openverse API · CC0 / Public Domain / CC BY.\nMade with Openverse · Openverse не endorses и не certifies этот сервис.",
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeroMix(tracks: List<Track>, onPlay: () -> Unit, onOpen: () -> Unit) {
    val heroTrack = tracks.firstOrNull()
    val heroGradient = heroTrack?.let {
        listOf(
            colorOf(it.colorStart).copy(alpha = 0.58f),
            colorOf(it.colorEnd).copy(alpha = 0.32f),
            Color(0xFF111316),
        )
    } ?: listOf(Color(0xFF24352F), Color(0xFF111316))
    Box(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(164.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(heroGradient))
            .clickable { onOpen() }
            .padding(20.dp),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ТВОЙ МИКС", color = Color(0xFF9DE7E0), style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(7.dp))
                Text("Музыка под\nтвоё настроение", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC7F464),
                        contentColor = Color(0xFF11150A),
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Слушать", style = MaterialTheme.typography.labelLarge)
                }
            }
            if (heroTrack != null) {
                TrackArtwork(
                    track = heroTrack,
                    modifier = Modifier.size(106.dp),
                    shape = RoundedCornerShape(18.dp),
                )
            }
        }
    }
}

@Composable
private fun LazyMoodRow(values: List<String>, onClick: (String) -> Unit) {
    val labels = mapOf(
        "relax" to "Спокойствие",
        "happy" to "Хорошее настроение",
        "energetic" to "Энергия",
        "neutral" to "Для фона",
    )
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(values) { value ->
            Chip(text = labels[value] ?: value.replaceFirstChar { it.uppercase() }, onClick = { onClick(value) })
        }
    }
}
