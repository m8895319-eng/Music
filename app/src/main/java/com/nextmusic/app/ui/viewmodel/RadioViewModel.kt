package com.nextmusic.app.ui.viewmodel

import android.app.Application
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.domain.model.Track
import kotlinx.coroutines.flow.*

sealed class StationKind {
    object Mix : StationKind()
    object Mood : StationKind()
    object Genre : StationKind()
}

data class RadioStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: StationKind,
    val key: String,
    val colorStart: Long,
    val colorEnd: Long,
)

class RadioViewModel(application: Application, container: AppContainer) :
    NmViewModel(application, container) {

    val dailyMix = repository.dailyMix()
    val recommended = repository.recommended()
    val forYou = repository.forYou()

    private val moodStations = listOf(
        RadioStation("m_energetic", "Заряд энергии", "Бодрые треки", StationKind.Mood, "energetic", 0xFFEF4444, 0xFFF59E0B),
        RadioStation("m_chill", "Спокойствие", "Расслабляющая волна", StationKind.Mood, "chill", 0xFF22D3EE, 0xFF3B82F6),
        RadioStation("m_happy", "Хорошее настроение", "Позитив и радость", StationKind.Mood, "happy", 0xFFEC4899, 0xFF8B5CF6),
        RadioStation("m_relax", "Отдых", "Лоу-фай и джаз", StationKind.Mood, "relax", 0xFF10B981, 0xFF22D3EE),
        RadioStation("m_focus", "Концентрация", "Для работы и учёбы", StationKind.Mood, "focus", 0xFF6366F1, 0xFF8B5CF6),
    )

    private val genreStations = listOf(
        RadioStation("g_electronic", "Electronic", "Новое в электронике", StationKind.Genre, "Electronic", 0xFF8B5CF6, 0xFF22D3EE),
        RadioStation("g_synthwave", "Synthwave", "Ретро-футуризм", StationKind.Genre, "Synthwave", 0xFFEC4899, 0xFF8B5CF6),
        RadioStation("g_lofi", "Lo-fi", "Тёплый бит", StationKind.Genre, "Lo-fi", 0xFFF59E0B, 0xFFEF4444),
        RadioStation("g_pop", "Pop", "Популярное", StationKind.Genre, "Pop", 0xFF22D3EE, 0xFF3B82F6),
        RadioStation("g_hiphop", "Hip-Hop", "Бит и флоу", StationKind.Genre, "Hip-Hop", 0xFF10B981, 0xFF22D3EE),
        RadioStation("g_ambient", "Ambient", "Атмосферные звуки", StationKind.Genre, "Ambient", 0xFF6366F1, 0xFF8B5CF6),
        RadioStation("g_rock", "Rock", "Гитарная мощь", StationKind.Genre, "Rock", 0xFFEF4444, 0xFFF59E0B),
        RadioStation("g_jazz", "Jazz", "Вечерний джаз", StationKind.Genre, "Jazz", 0xFFF472B6, 0xFFA78BFA),
    )

    val stations: List<RadioStation> = moodStations + genreStations

    fun tracksFor(station: RadioStation): Flow<List<Track>> = when (station.kind) {
        StationKind.Mood -> repository.byMood(station.key)
        StationKind.Genre -> repository.byGenre(station.key)
        StationKind.Mix -> repository.forYou()
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) = playback.playTracks(tracks, startIndex)
}
