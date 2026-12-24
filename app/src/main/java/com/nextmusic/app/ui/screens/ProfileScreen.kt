package com.nextmusic.app.ui.screens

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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.AudioQuality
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
    val quality by vm.quality.collectAsState()
    val volume by vm.volume.collectAsState()
    val showLyrics by vm.showLyrics.collectAsState()
    val stats by vm.stats.collectAsState()
    val favoriteArtists by vm.favoriteArtists.collectAsState()
    val favoriteGenres by vm.favoriteGenres.collectAsState()
    val likedCount by vm.likedCount.collectAsState()
    val playlistsCount by vm.playlistsCount.collectAsState()

    var editProfile by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editNick by remember { mutableStateOf("") }
    var showAuth by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Локальный режим · данные хранятся на устройстве") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(104.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF22D3EE))))
                        .clickable { editName = displayName.ifBlank { "Гость" }; editNick = nickName.ifBlank { "@guest" }; editProfile = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (displayName.ifBlank { "Г" }).first().uppercase(),
                        color = Color.White, style = MaterialTheme.typography.headlineMedium,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(displayName.ifBlank { "Гость" }, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(nickName.ifBlank { "@guest" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { editName = displayName; editNick = nickName; editProfile = true }) { Text("Редактировать профиль") }
            }
        }

        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Треки", stats.first.toString(), Modifier.weight(1f))
                StatCard("Минуты", stats.second.toString(), Modifier.weight(1f))
                StatCard("Лайки", likedCount.toString(), Modifier.weight(1f))
                StatCard("Плейлисты", playlistsCount.toString(), Modifier.weight(1f))
            }
        }

        item { SectionHeader("Любимые жанры") }
        item {
            if (favoriteGenres.isEmpty()) Text("Оценивайте треки, чтобы увидеть предпочтения", Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            else LazyGenreRow(favoriteGenres) { genre -> nav.navigate("genre/$genre") }
        }

        item { SectionHeader("Любимые исполнители") }
        item {
            if (favoriteArtists.isEmpty()) EmptyState("Пока нет избранных исполнителей")
            else HorizontalCarousel {
                favoriteArtists.forEach { artist -> item { ArtistCard(artist, onClick = { nav.navigate("artist/${artist.id}") }) } }
            }
        }

        item { SectionHeader("Оформление") }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.values().forEach { mode ->
                    Chip(
                        text = when (mode) { ThemeMode.DARK -> "Тёмная"; ThemeMode.LIGHT -> "Светлая"; ThemeMode.SYSTEM -> "Системная" },
                        selected = theme == mode,
                        onClick = { vm.setTheme(mode) },
                    )
                }
            }
        }

        item { SectionHeader("Качество звука") }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AudioQuality.values().forEach { value ->
                    Chip(value.name, selected = quality == value, onClick = { vm.setQuality(value) })
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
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

        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Показывать текст песни", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text("Только для доступных licensed sources", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = showLyrics, onCheckedChange = { vm.setShowLyrics(it) })
            }
        }

        item { SectionHeader("Облако и аккаунт") }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showAuth = true }, modifier = Modifier.fillMaxWidth()) { Text("Войти / регистрация") }
                    OutlinedButton(onClick = { vm.syncLibrary { ok, message -> status = message } }, modifier = Modifier.fillMaxWidth()) { Text("Отправить библиотеку в облако") }
                    OutlinedButton(onClick = { vm.restoreLibrary { ok, message -> status = message } }, modifier = Modifier.fillMaxWidth()) { Text("Восстановить библиотеку") }
                }
            }
        }

        item {
            TextButton(onClick = { vm.signOut(); status = "Локальный профиль сброшен" }, modifier = Modifier.padding(horizontal = 16.dp)) {
                Icon(Icons.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Выйти / сбросить профиль")
            }
        }
        item {
            Text(
                "NEXT MUSIC · демо-каталог с royalty-free audio\nБез Firebase все функции работают локально.",
                Modifier.padding(20.dp), style = MaterialTheme.typography.labelSmall,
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
            title = { Text("Firebase аккаунт") },
            text = {
                Column {
                    Text("Для облака нужен google-services.json. Без него вход недоступен, локальный режим продолжит работать.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Пароль") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        vm.signIn(email.trim(), password) { ok, message -> status = message; if (ok) showAuth = false }
                    }) { Text("Войти") }
                    TextButton(onClick = {
                        vm.register(email.trim(), password) { ok, message -> status = message; if (ok) showAuth = false }
                    }) { Text("Создать аккаунт") }
                }
            },
            confirmButton = { TextButton(onClick = { showAuth = false }) { Text("Закрыть") } },
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LazyGenreRow(values: List<String>, onClick: (String) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(values) { value -> Chip(value, onClick = { onClick(value) }) }
    }
}
