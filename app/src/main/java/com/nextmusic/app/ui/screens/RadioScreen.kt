package com.nextmusic.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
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
import com.nextmusic.app.ui.viewmodel.PlayerViewModel
import com.nextmusic.app.ui.viewmodel.RadioViewModel

@Composable
fun RadioScreen(
    nav: androidx.navigation.NavController,
    vm: RadioViewModel,
    playerVm: PlayerViewModel,
) {
    val dailyMix by vm.dailyMix.collectAsState(initial = emptyList())
    val recommended by vm.recommended.collectAsState(initial = emptyList())
    val newReleases by vm.newReleases.collectAsState(initial = emptyList())
    val popular by vm.popularNow.collectAsState(initial = emptyList())
    val artistStations by vm.artistStations.collectAsState(initial = emptyList())

    fun play(tracks: List<Track>) {
        val playable = tracks.filter { it.isPlayable }
        if (playable.isEmpty()) return
        playerVm.playTracks(playable)
        nav.navigate("player")
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Открыть музыку", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text("Новое, популярное и под твоё настроение", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
            }
        }
        item {
            Box(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(154.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF24352F), Color(0xFF111316))))
                    .clickable { play(dailyMix) }
                    .padding(18.dp),
            ) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ЕЖЕДНЕВНЫЙ МИКС", color = Color(0xFF9DE7E0), style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(7.dp))
                        Text("Твой персональный\nрадиоэфир", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { play(dailyMix) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC7F464), contentColor = Color(0xFF11150A)),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Включить")
                        }
                    }
                    if (dailyMix.isNotEmpty()) TrackArtwork(dailyMix.first(), Modifier.size(100.dp), RoundedCornerShape(16.dp))
                }
            }
        }

        item { SectionHeader("Новые в каталоге") }
        item { TrackCarousel(newReleases.ifEmpty { dailyMix }, onTrackClick = { track -> play(listOf(track)) }) }
        item { SectionHeader("Популярные треки") }
        item { TrackCarousel(popular.ifEmpty { dailyMix }, onTrackClick = { track -> play(listOf(track)) }) }

        item { SectionHeader("Радио по настроению") }
        item {
            HorizontalCarousel {
                vm.moodStations.forEach { station ->
                    item {
                        SquareTile(
                            title = station.title,
                            subtitle = station.subtitle,
                            colorStart = station.colorStart,
                            colorEnd = station.colorEnd,
                            icon = Icons.Filled.Explore,
                            onClick = { nav.navigate("station/${Uri.encode(station.id)}") },
                        )
                    }
                }
            }
        }

        item { SectionHeader("Музыкальные жанры") }
        item {
            androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.genreStations) { station ->
                    Chip(station.title, onClick = { nav.navigate("station/${Uri.encode(station.id)}") })
                }
            }
        }

        if (artistStations.isNotEmpty()) {
            item { SectionHeader("Радио по исполнителям") }
            item {
                HorizontalCarousel {
                    artistStations.forEach { station ->
                        item {
                            SquareTile(
                                title = station.title,
                                subtitle = station.subtitle,
                                colorStart = station.colorStart,
                                colorEnd = station.colorEnd,
                                icon = Icons.Filled.Explore,
                                onClick = { nav.navigate("station/${Uri.encode(station.id)}") },
                            )
                        }
                    }
                }
            }
        }

        if (recommended.isNotEmpty()) {
            item { SectionHeader("Рекомендуем послушать") }
            item { TrackCarousel(recommended, onTrackClick = { track -> play(listOf(track)) }) }
        }
        item {
            Text(
                "Открытия формируются из локальных предпочтений и каталога Openverse CC.",
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
