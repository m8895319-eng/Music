package com.nextmusic.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.ThemeMode
import com.nextmusic.app.ui.components.*
import com.nextmusic.app.ui.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    nav: androidx.navigation.NavController,
    vm: ProfileViewModel,
) {
    val displayName by vm.displayName.collectAsState()
    val nickName by vm.nickName.collectAsState()
    val theme by vm.theme.collectAsState()
    val volume by vm.volume.collectAsState()
    val stats by vm.stats.collectAsState()
    val favoriteArtists by vm.favoriteArtists.collectAsState()
    val favoriteGenres by vm.favoriteGenres.collectAsState()
    val likedCount by vm.likedCount.collectAsState()
    val playlistsCount by vm.playlistsCount.collectAsState()

    var editProfile by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editNick by remember { mutableStateOf("") }
    var showAuth by remember { mutableStateOf(false) }

    fun openEditor() {
        editName = displayName.ifBlank { "Гость" }
        editNick = nickName.ifBlank { "@guest" }
        editProfile = true
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(88.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFC7F464), Color(0xFF314B5C))))
                        .clickable { openEditor() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (displayName.ifBlank { "Г" }).first().uppercase(),
                        color = Color(0xFF11150A), style = MaterialTheme.typography.headlineMedium,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(displayName.ifBlank { "Гость" }, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                Text(nickName.ifBlank { "@guest" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { openEditor() }) { Text("Редактировать профиль") }
            }
        }

        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Треки", stats.first.toString(), Modifier.weight(1f))
                StatCard("Минуты", stats.second.toString(), Modifier.weight(1f))
                StatCard("Лайки", likedCount.toString(), Modifier.weight(1f))
                StatCard("Плейлисты", playlistsCount.toString(), Modifier.weight(1f))
            }
        }

        item {
            Button(
                onClick = { nav.navigate("import") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Перенести музыку")
            }
        }

        if (favoriteGenres.isNotEmpty()) {
            item { SectionHeader("Любимые жанры") }
            item {
                androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(favoriteGenres) { genre ->
                        Chip(genre, onClick = { nav.navigate("genre/${Uri.encode(genre)}") })
                    }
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

        item { SectionHeader("Оформление") }
        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    Chip(
                        text = when (mode) {
                            ThemeMode.DARK -> "Тёмная"
                            ThemeMode.LIGHT -> "Светлая"
                            ThemeMode.SYSTEM -> "Системная"
                        },
                        selected = theme == mode,
                        onClick = { vm.setTheme(mode) },
                    )
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = volume,
                    onValueChange = { vm.setVolume(it) },
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                )
                Text("${(volume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item { SectionHeader("Аккаунт и данные") }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    "Локальный гостевой профиль · данные хранятся на устройстве",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = { showAuth = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Google Sign-In · информация")
                }
                TextButton(onClick = {
                    vm.signOut()
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Сбросить локальный профиль")
                }
            }
        }
        item {
            Text(
                "NEXT MUSIC использует Openverse API для открытого каталога.\nSpotify требует OAuth; Google Sign-In требует отдельной настройки OAuth и backend.",
                Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (editProfile) {
        AlertDialog(
            onDismissRequest = { editProfile = false },
            title = { Text("Профиль") },
            text = {
                Column {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Имя") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = editNick, onValueChange = { editNick = it }, label = { Text("Никнейм") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setDisplayName(editName.trim())
                    vm.setNickName(editNick.trim())
                    editProfile = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { editProfile = false }) { Text("Отмена") } },
        )
    }

    if (showAuth) {
        AlertDialog(
            onDismissRequest = { showAuth = false },
            title = { Text("Google Sign-In") },
            text = {
                Column {
                    Text(
                        "Это только интерфейс. Для настоящего входа нужен OAuth Android client ID и backend для проверки ID token. Firebase не настроен.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Гостевой профиль и локальная библиотека остаются доступны.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showAuth = false }) { Text("Понятно") } },
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
