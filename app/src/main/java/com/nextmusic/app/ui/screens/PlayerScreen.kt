package com.nextmusic.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.nextmusic.app.domain.model.RepeatMode
import com.nextmusic.app.domain.model.Track
import com.nextmusic.app.ui.components.*
import com.nextmusic.app.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    nav: androidx.navigation.NavController,
    playerVm: PlayerViewModel,
) {
    val queue by playerVm.queue.collectAsState()
    val index by playerVm.currentIndex.collectAsState()
    val isPlaying by playerVm.isPlaying.collectAsState()
    val shuffle by playerVm.shuffle.collectAsState()
    val repeat by playerVm.repeat.collectAsState()
    val player by playerVm.player.collectAsState()
    val sleepMinutes by playerVm.sleepMinutes.collectAsState()

    val track = queue.getOrNull(index)

    var showQueue by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    val lyricsEnabled by playerVm.showLyrics.collectAsState(initial = false)

    val liked by playerVm.observeLiked(track?.id ?: "").collectAsState(initial = false)
    val disliked by playerVm.observeDisliked(track?.id ?: "").collectAsState(initial = false)
    val downloaded by playerVm.observeDownloaded(track?.id ?: "").collectAsState(initial = false)

    val (pos, dur) = rememberProgress(player)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun openUrl(url: String) {
        if (url.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            android.widget.Toast.makeText(context, "Не удалось открыть ссылку", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    if (track == null) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (player == null) CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text(
                    if (player == null) "Подключение плеера…" else "В очереди нет треков",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (player != null) {
                    TextButton(onClick = { nav.popBackStack() }) { Text("Вернуться") }
                }
            }
        }
        return
    }

    val densityBg = Brush.verticalGradient(
        listOf(colorOf(track.colorStart).copy(alpha = 0.35f), MaterialTheme.colorScheme.background),
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Сейчас играет", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(densityBg)) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(16.dp))
                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val coverSize = minOf(maxWidth, 420.dp)
                    PlayerCover(track, isPlaying, Modifier.size(coverSize))
                }
                Spacer(Modifier.height(28.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
                        Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    IconButton(onClick = {
                        if (track != null) scope.launch { playerVm.toggleDislike(track.id) }
                    }) {
                        Icon(Icons.Filled.ThumbDown, contentDescription = "не рекомендовать", tint = if (disliked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        if (track != null) scope.launch { playerVm.toggleLike(track.id) }
                    }) {
                        Icon(Icons.Filled.Favorite, contentDescription = "нравится", tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (track.externalUrl.isNotBlank()) {
                        IconButton(onClick = { openUrl(track.externalUrl) }) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Открыть оригинал", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (track.source == "demo" || track.source == "local") {
                        IconButton(onClick = {
                            scope.launch { playerVm.toggleDownload(track) }
                        }) {
                            Icon(
                                if (downloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                contentDescription = "офлайн",
                                tint = if (downloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SourceBadge(track.source)
                    if (track.license.isNotBlank()) {
                        Text(
                            track.license,
                            modifier = Modifier.clickable(enabled = track.licenseUrl.isNotBlank()) {
                                openUrl(track.licenseUrl)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (track.licenseUrl.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (track.licenseUrl.isNotBlank()) {
                            Icon(
                                Icons.Filled.OpenInNew,
                                contentDescription = "Открыть текст лицензии",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                if (track.attribution.isNotBlank()) {
                    Text(
                        track.attribution,
                        Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Slider(
                    value = pos.toFloat().coerceIn(0f, dur.toFloat().coerceAtLeast(1f)),
                    onValueChange = { player?.seekTo(it.toLong()) },
                    valueRange = 0f..dur.toFloat().coerceAtLeast(1f),
                    modifier = Modifier.fillMaxWidth(),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMs(pos), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMs(dur), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    ControlButton(Icons.Filled.Shuffle, "перемешать", shuffle) { playerVm.toggleShuffle() }
                    ControlButton(Icons.Filled.SkipPrevious, "назад", false, 32) { playerVm.previous() }
                    Box(
                        Modifier.size(72.dp).clip(CircleShape)
                            .testTag("player_play_pause")
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { playerVm.togglePlayPause() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Пауза" else "Воспроизведение",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    ControlButton(Icons.Filled.SkipNext, "вперёд", false, 32) { playerVm.next() }
                    val repTint = if (repeat != RepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Box(Modifier.size(48.dp).clickable { playerVm.cycleRepeat() }, contentAlignment = Alignment.Center) {
                        Icon(
                            if (repeat == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = "повтор", tint = repTint,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                VolumeRow(player)

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = { showSleep = true }) {
                        Icon(Icons.Filled.Bedtime, contentDescription = null, tint = if (sleepMinutes != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text(if (sleepMinutes != null) "$sleepMinutes мин" else "Таймер сна", color = if (sleepMinutes != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (lyricsEnabled) {
                        TextButton(onClick = { showLyricsSheet = true }) {
                            Icon(Icons.Filled.Lyrics, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(4.dp))
                            Text("Текст", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { showQueue = true }) {
                        Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text("Очередь", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showQueue) QueueSheet(
        current = track,
        queue = queue,
        currentIndex = index,
        player = player,
        onDismiss = { showQueue = false },
        onSelect = { playerVm.seekToIndex(it) },
        onRemove = { playerVm.removeQueueItem(it) },
        onMove = { from, to -> playerVm.moveQueueItem(from, to) },
    )
    if (showLyricsSheet) LyricsSheet(track, onDismiss = { showLyricsSheet = false })
    if (showSleep) SleepSheet(current = sleepMinutes, onPick = { playerVm.setSleepTimer(it); showSleep = false }, onDismiss = { showSleep = false })
}

@Composable
private fun PlayerCover(track: Track, isPlaying: Boolean, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1.025f else 1f,
        label = "cover-scale",
    )
    Box(modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }, contentAlignment = Alignment.Center) {
        TrackArtwork(
            track = track,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
        )
        if (isPlaying) {
            Box(
                Modifier.align(Alignment.BottomEnd).padding(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = "Воспроизведение", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ControlButton(icon: ImageVector, desc: String, active: Boolean, size: Int = 24, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = desc, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(size.dp))
    }
}

@Composable
private fun VolumeRow(player: Player?) {
    var vol by remember { mutableStateOf(player?.volume ?: 1f) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.VolumeDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = vol, onValueChange = { vol = it; player?.volume = it },
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
        )
        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSheet(
    current: Track?,
    queue: List<Track>,
    currentIndex: Int,
    player: Player?,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxHeight(0.8f).padding(16.dp)) {
            Text("Очередь воспроизведения", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(queue) { i, t ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(i) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("%02d".format(i + 1), color = if (i == currentIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.title, color = if (i == currentIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            Text(t.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (i == currentIndex) Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { onMove(i, i - 1) }, enabled = i > 0) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Переместить выше", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onMove(i, i + 1) }, enabled = i < queue.lastIndex) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Переместить ниже", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRemove(i) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Удалить из очереди", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsSheet(track: Track, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxHeight(0.85f).padding(24.dp)) {
            Text(track.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            val text = if (track.lyrics.isBlank()) "Текст песни недоступен.\n\nПодключите лицензированный источник текстов, чтобы отображать слова композиций." else track.lyrics
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.6)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepSheet(current: Int?, onPick: (Int?) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    val options = listOf(15, 30, 45, 60, null)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(24.dp)) {
            Text("Таймер сна", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(16.dp))
            options.forEach { m ->
                val selected = current == m
                Box(
                    Modifier.fillMaxWidth().clickable { onPick(m) }.padding(12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        if (m == null) "Отключить" else "$m минут",
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

// ----- Local like/dislike mirror (avoids propagation complexity in the player screen) -----
private fun formatMs(ms: Long): String {
    val total = (ms / 1000).toInt().coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
