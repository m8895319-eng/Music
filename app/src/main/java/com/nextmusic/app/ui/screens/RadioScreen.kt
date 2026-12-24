package com.nextmusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

    fun play(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        playerVm.playTracks(tracks)
        nav.navigate("player")
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Радио / Миксы", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text("Бесконечный звук под ваш вкус", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.Radio, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            }
        }
        item {
            Box(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(170.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF0F172A))))
                    .clickable { play(dailyMix) }
                    .padding(20.dp),
            ) {
                Column {
                    Text("ЕЖЕДНЕВНЫЙ МИКС", color = Color(0xFFC4B5FD), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("Твой персональный\nрадиоэфир", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { play(dailyMix) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF4C1D95)),
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Включить")
                    }
                }
            }
        }
        item { SectionHeader("Персональные станции") }
        item {
            HorizontalCarousel {
                vm.stations.forEach { station ->
                    item {
                        SquareTile(
                            title = station.title,
                            subtitle = station.subtitle,
                            colorStart = station.colorStart,
                            colorEnd = station.colorEnd,
                            icon = Icons.Filled.Radio,
                            onClick = { nav.navigate("station/${station.id}") },
                        )
                    }
                }
            }
        }
        item { SectionHeader("Рекомендуем послушать") }
        item {
            TrackCarousel(recommended, onTrackClick = { track ->
                playerVm.playTracks(listOf(track))
                nav.navigate("player")
            })
        }
    }
}
