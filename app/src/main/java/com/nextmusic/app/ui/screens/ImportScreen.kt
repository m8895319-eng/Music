package com.nextmusic.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nextmusic.app.domain.model.ImportReport
import com.nextmusic.app.domain.model.ImportedSong
import com.nextmusic.app.domain.model.Track
import com.nextmusic.app.ui.components.*
import com.nextmusic.app.ui.viewmodel.ImportViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImportScreen(
    nav: androidx.navigation.NavController,
    vm: ImportViewModel,
) {
    val content by vm.content.collectAsState()
    val playlistName by vm.playlistName.collectAsState()
    val source by vm.source.collectAsState()
    val batch by vm.batch.collectAsState()
    val report by vm.report.collectAsState()
    val busy by vm.busy.collectAsState()
    val progress by vm.progress.collectAsState()
    val progressTotal by vm.progressTotal.collectAsState()
    val message by vm.message.collectAsState()
    val error by vm.error.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var favoriteMatches by remember { mutableStateOf(false) }
    var fileError by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: throw IllegalArgumentException("Не удалось прочитать файл")
                    }
                    vm.setContent(text)
                    fileError = null
                } catch (t: Throwable) {
                    fileError = t.message ?: "Не удалось прочитать файл"
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { ScreenTopBar(nav = nav, title = "Перенести музыку") },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Text("Перенос без копирования audio", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Импортируются только названия, исполнители, альбомы и порядок. OAuth других сервисов не настроен, поэтому вход не имитируется.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Text("Источник экспорта", Modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
                androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Chip("Файл / текст", selected = source == "manual", onClick = { vm.selectSource("manual") }) }
                    item { Chip("Spotify", selected = source == "spotify", onClick = { vm.selectSource("spotify") }) }
                    item { Chip("Apple Music", selected = source == "apple", onClick = { vm.selectSource("apple") }) }
                    item { Chip("YouTube Music", selected = source == "youtube", onClick = { vm.selectSource("youtube") }) }
                    item { Chip("Яндекс Музыка", selected = source == "yandex", onClick = { vm.selectSource("yandex") }) }
                }
            }

            item {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { vm.setPlaylistName(it) },
                    label = { Text("Название плейлиста") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            item {
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.FileUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Выбрать CSV, JSON или TXT")
                }
            }
            item {
                OutlinedTextField(
                    value = content,
                    onValueChange = { vm.setContent(it) },
                    label = { Text("Экспорт плейлиста") },
                    placeholder = { Text("Название — Исполнитель\nДругая песня, Артист, Альбом") },
                    minLines = 7,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            item {
                Button(
                    onClick = { vm.parse() },
                    enabled = content.isNotBlank() && !busy,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Разобрать плейлист")
                }
            }

            if (busy) {
                item {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        if (progressTotal > 0) {
                            LinearProgressIndicator(
                                progress = { (progress.toFloat() / progressTotal).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (progressTotal > 0) "Поиск совпадений: $progress из $progressTotal" else "Обрабатываем данные…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (message != null) item { InfoBanner(message ?: "", error = false) }
            if (error != null || fileError != null) item { InfoBanner(error ?: fileError ?: "Ошибка", error = true) }

            batch?.let { currentBatch ->
                report?.let { currentReport ->
                    item {
                        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                            Text(
                                "${currentBatch.name} · найдено ${currentReport.importedCount} из ${currentBatch.songs.size}",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Демо-WAV не используются как заменители исходных композиций.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    item {
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            currentReport.matches.take(40).forEach { match ->
                                ImportResultRow(match.song, match.track)
                            }
                        }
                    }
                    if (currentReport.unmatched.isNotEmpty()) {
                        item {
                            Text(
                                "Не найдено: ${currentReport.unmatched.joinToString { it.title }}. Можно поискать эти метаданные в Openverse.",
                                Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    item {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Добавить найденные в избранное", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = favoriteMatches, onCheckedChange = { favoriteMatches = it })
                        }
                    }
                    item {
                        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.importPlaylist(favoriteMatches) },
                                enabled = !busy && currentReport.matches.any { it.track != null },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Сохранить найденные") }
                            if (currentReport.unmatched.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { vm.findMissingAndImport(favoriteMatches) },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Найти отсутствующие в Openverse")
                                }
                            }
                            if (currentReport.playlistId.isNotBlank()) {
                                TextButton(onClick = { nav.navigate("playlist/${currentReport.playlistId}") }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Открыть созданный плейлист")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Формат CSV: title,artist,album. JSON: массив объектов с title и artist. Текст: по одной песне в строке.",
                    Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ImportResultRow(song: ImportedSong, track: Track?) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(song.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                track?.let { "${it.artist} · ${it.album}" } ?: song.artist.ifBlank { "Исполнитель не указан" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (track != null) {
            SourceBadge(track.source)
        } else {
            Text("Не найден", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun InfoBanner(text: String, error: Boolean) {
    Surface(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text,
            Modifier.padding(14.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
