package com.nextmusic.app.ui.viewmodel

import android.app.Application
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.domain.model.Track
import kotlinx.coroutines.flow.*

sealed class StationKind {
    object Mix : StationKind()
    object Mood : StationKind()
    object Genre : StationKind()
    object Artist : StationKind()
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
    val newReleases = repository.newReleases()
    val popularNow = repository.popularNow()

    val moodStations = listOf(
        RadioStation("m_energetic", "Заряд энергии", "Бодрые треки", StationKind.Mood, "energetic", 0xFFEF8354, 0xFF5A3B35),
        RadioStation("m_relax", "Спокойствие", "Расслабляющая волна", StationKind.Mood, "relax", 0xFF9DE7E0, 0xFF253D46),
        RadioStation("m_happy", "Хорошее настроение", "Позитив и радость", StationKind.Mood, "happy", 0xFFC7F464, 0xFF3E4A2C),
        RadioStation("m_neutral", "Для фона", "Мягкий фоновый микс", StationKind.Mood, "neutral", 0xFFB9C6FF, 0xFF353A5C),
    )

    val genreStations = listOf(
        RadioStation("g_electronic", "Electronic", "Электроника", StationKind.Genre, "Electronic", 0xFFB8F2E6, 0xFF314B5C),
        RadioStation("g_pop", "Pop", "Поп-музыка", StationKind.Genre, "Pop", 0xFFC7F464, 0xFF3E4A2C),
        RadioStation("g_dance", "Dance", "Танцевальные ритмы", StationKind.Genre, "Dance", 0xFFF2C6A0, 0xFF5A3B35),
        RadioStation("g_reggae", "Reggae", "Регги и риддим", StationKind.Genre, "Reggae", 0xFFB9C6FF, 0xFF353A5C),
        RadioStation("g_ambient", "Ambient", "Атмосферные звуки", StationKind.Genre, "Ambient", 0xFF9DE7E0, 0xFF253D46),
        RadioStation("g_rock", "Rock", "Гитарная мощь", StationKind.Genre, "Rock", 0xFFEF8354, 0xFF5A3B35),
    )

    val stations: List<RadioStation> = moodStations + genreStations

    /** Artist radio is backed by the same persistent catalog, not a fake stream. */
    val artistStations: Flow<List<RadioStation>> = repository.observeCatalogArtists().map { artists ->
        artists.take(8).map { artist ->
            RadioStation(
                id = "artist_${artist.id}",
                title = artist.name,
                subtitle = "Треки исполнителя · ${artist.genre}",
                kind = StationKind.Artist,
                key = artist.id,
                colorStart = artist.colorStart,
                colorEnd = artist.colorEnd,
            )
        }
    }

    fun tracksFor(station: RadioStation): Flow<List<Track>> = when (station.kind) {
        StationKind.Mood -> repository.byMood(station.key)
        StationKind.Genre -> repository.byGenre(station.key)
        StationKind.Artist -> repository.observeArtistTracks(station.key)
        StationKind.Mix -> repository.forYou()
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) = playback.playTracks(tracks, startIndex)
}
