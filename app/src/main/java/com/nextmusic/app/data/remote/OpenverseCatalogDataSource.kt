package com.nextmusic.app.data.remote

import com.google.gson.annotations.SerializedName
import com.nextmusic.app.data.local.entity.AlbumEntity
import com.nextmusic.app.data.local.entity.ArtistEntity
import com.nextmusic.app.data.local.entity.PlaylistEntity
import com.nextmusic.app.data.local.entity.TrackEntity
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Searches openly licensed audio through the public Openverse API.
 *
 * Openverse aggregates third-party catalogs. Every returned item keeps its
 * creator, license, attribution and original landing page. This source only
 * accepts CC0, public-domain and CC BY music; it never copies audio from a
 * commercial service. The app must display the Openverse attribution and the
 * per-track license when presenting these results.
 */
class OpenverseCatalogDataSource(
    private val api: OpenverseApi,
) {
    suspend fun search(query: String, pageSize: Int = 20): DemoCatalog.Seed {
        require(query.isNotBlank()) { "Openverse search query must not be blank" }
        val response = api.search(
            query = query.trim(),
            category = "music",
            license = OPEN_LICENSES,
            pageSize = pageSize.coerceIn(1, 20),
        )
        return openverseSeed(response.results)
    }

    companion object {
        const val OPEN_LICENSES = "cc0,pdm,by"

        fun create(): OpenverseCatalogDataSource {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()
            val retrofit = Retrofit.Builder()
                .baseUrl("https://api.openverse.org/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            return OpenverseCatalogDataSource(retrofit.create(OpenverseApi::class.java))
        }

        /** A small, real catalog so the UI is useful before the first network refresh. */
        fun seed(): DemoCatalog.Seed = openverseSeed(
            listOf(
                seedAudio(
                    "fc233d60-dcd5-4bce-aee4-b3602fb478bf", "MUSIC", "FOXAPET",
                    "https://prod-1.storage.jamendo.com/?trackid=3964&format=mp32",
                    "https://www.jamendo.com/track/3964", "2.5", 279_000,
                    listOf("disco", "funk", "rnb"), "P-F-M", "https://www.jamendo.com/album/621/p-f-m",
                ),
                seedAudio(
                    "511e2329-9cd9-4f79-9b0a-5ad3a0ecb1d3", "Five4One - Music (Original Mix)", "Five4One",
                    "https://prod-1.storage.jamendo.com/?trackid=1436507&format=mp32",
                    "https://www.jamendo.com/track/1436507", "3.0", 236_000,
                    listOf("pop"), "Music", "https://www.jamendo.com/album/167284/music",
                ),
                seedAudio(
                    "448b1f25-51f1-4793-ab95-a328e1bac0be", "Dark Music", "BrunoXe",
                    "https://prod-1.storage.jamendo.com/?trackid=9450&format=mp32",
                    "https://www.jamendo.com/track/9450", "2.5", 128_000,
                    listOf("electronic"), "aprendiendo desde 2004", "https://www.jamendo.com/album/1420/aprendiendo-desde-2004",
                ),
                seedAudio(
                    "c94334b3-8e3c-4d33-8247-faf23e8b1148", "Sky Line - FREE MUSIC", "ANtarcticbreeze",
                    "https://prod-1.storage.jamendo.com/?trackid=1210829&format=mp32",
                    "https://www.jamendo.com/track/1210829", "3.0", 169_000,
                    listOf("pop"), "MUSIC FOR FREE USE", "https://www.jamendo.com/album/145424/music-for-free-use",
                ),
                seedAudio(
                    "745ea2ac-be6c-4317-b0d6-c27f97bdc7f2", "Be Happy - FREE MUSIC", "ANtarcticbreeze",
                    "https://prod-1.storage.jamendo.com/?trackid=1210892&format=mp32",
                    "https://www.jamendo.com/track/1210892", "3.0", 184_000,
                    listOf("pop"), "MUSIC FOR FREE USE", "https://www.jamendo.com/album/145424/music-for-free-use",
                ),
                seedAudio(
                    "f8daf41a-c059-486d-8d06-089357be8f9b", "House Music", "Chriss Izovitch",
                    "https://prod-1.storage.jamendo.com/?trackid=730068&format=mp32",
                    "https://www.jamendo.com/track/730068", "3.0", 456_000,
                    emptyList(), "INFINITY", "https://www.jamendo.com/album/85335/infinity",
                ),
                seedAudio(
                    "99ec9af2-3787-4935-83b9-79c86594e38f", "Five4One - Music (Extended Mix)", "Five4One",
                    "https://prod-1.storage.jamendo.com/?trackid=1436515&format=mp32",
                    "https://www.jamendo.com/track/1436515", "3.0", 236_000,
                    listOf("dance", "electropop", "pop"), "Music", "https://www.jamendo.com/album/167284/music",
                ),
                seedAudio(
                    "466d1ac2-371c-4b58-84b7-b62f8fe0590f",
                    "Reggae music offficial feat Natural-Ital Dialo riddim by Ital Général", "RMS DADDY",
                    "https://prod-1.storage.jamendo.com/?trackid=550952&format=mp32",
                    "https://www.jamendo.com/track/550952", "2.0", 291_000,
                    emptyList(), "C'EST CA CE MONDE", "https://www.jamendo.com/album/64153/c-est-ca-ce-monde",
                ),
            ),
        )

        private fun seedAudio(
            id: String,
            title: String,
            creator: String,
            audioUrl: String,
            landingUrl: String,
            licenseVersion: String,
            durationMs: Long,
            genres: List<String>,
            albumTitle: String,
            albumLandingUrl: String,
        ) = OpenverseAudio(
            id = id,
            title = title,
            creator = creator,
            foreignLandingUrl = landingUrl,
            url = audioUrl,
            license = "by",
            licenseVersion = licenseVersion,
            licenseUrl = "https://creativecommons.org/licenses/by/$licenseVersion/",
            provider = "jamendo",
            category = "music",
            genres = genres,
            duration = durationMs,
            thumbnail = "https://api.openverse.org/v1/audio/$id/thumb/",
            audioSet = OpenverseAudioSet(
                title = albumTitle,
                foreignLandingUrl = albumLandingUrl,
                creator = creator,
            ),
        )
    }
}

interface OpenverseApi {
    @GET("v1/audio/")
    suspend fun search(
        @Query("q") query: String,
        @Query("category") category: String,
        @Query("license") license: String,
        @Query("page_size") pageSize: Int,
    ): OpenverseSearchResponse
}

data class OpenverseSearchResponse(
    val results: List<OpenverseAudio> = emptyList(),
)

data class OpenverseAudio(
    val id: String = "",
    val title: String = "",
    val creator: String = "",
    @SerializedName("foreign_landing_url") val foreignLandingUrl: String = "",
    val url: String = "",
    val license: String = "",
    @SerializedName("license_version") val licenseVersion: String = "",
    @SerializedName("license_url") val licenseUrl: String = "",
    val provider: String = "",
    val category: String = "",
    val genres: List<String> = emptyList(),
    val duration: Long = 0L,
    val thumbnail: String = "",
    val attribution: String = "",
    @SerializedName("audio_set") val audioSet: OpenverseAudioSet = OpenverseAudioSet(),
)

data class OpenverseAudioSet(
    val title: String = "",
    @SerializedName("foreign_landing_url") val foreignLandingUrl: String = "",
    val creator: String = "",
)

private val openverseColors = listOf(
    0xFFB8F2E6L to 0xFF314B5CL,
    0xFFC7F464L to 0xFF3E4A2CL,
    0xFFB9C6FFL to 0xFF353A5CL,
    0xFFF2C6A0L to 0xFF5A3B35L,
)

internal fun openverseSeed(items: List<OpenverseAudio>): DemoCatalog.Seed {
    val valid = items.filter {
        it.id.isNotBlank() && it.title.isNotBlank() && it.url.isHttpUrl() &&
            it.license in setOf("cc0", "pdm", "by") &&
            (it.category.isBlank() || it.category.equals("music", ignoreCase = true))
    }
    val tracks = valid.map { it.toTrackEntity() }
    val artists = valid.map { it.toArtistEntity() }
        .distinctBy { it.id }
    val albums = valid.groupBy { it.albumId() }.map { (albumId, group) ->
        val first = group.first()
        AlbumEntity(
            id = albumId,
            title = first.audioSet.title.ifBlank { "Openverse" },
            artist = first.creator.ifBlank { "Неизвестный автор" },
            year = 0,
            trackIds = group.map { "openverse_${it.id}" },
            colorStart = colorFor(first.genres.firstOrNull()).first,
            colorEnd = colorFor(first.genres.firstOrNull()).second,
            coverUrl = first.thumbnail,
        )
    }
    val ids = tracks.map { it.id }
    val chillIds = tracks.filter { it.mood == "relax" || it.mood == "neutral" }.map { it.id }.ifEmpty { ids }
    val energyIds = tracks.filter { it.mood == "energetic" || it.mood == "happy" }.map { it.id }.ifEmpty { ids }
    val playlists = listOf(
        PlaylistEntity(
            id = "pl_open_mix", name = "Открытый микс",
            description = "Реальные CC-треки Openverse", trackIds = ids.take(8),
            isSystem = true, colorStart = 0xFFB8F2E6, colorEnd = 0xFF314B5C,
        ),
        PlaylistEntity(
            id = "pl_open_new", name = "Новые в каталоге",
            description = "Свежие записи из открытого каталога", trackIds = ids,
            isSystem = true, colorStart = 0xFFC7F464, colorEnd = 0xFF3E4A2C,
        ),
        PlaylistEntity(
            id = "pl_open_chill", name = "Спокойные открытия",
            description = "ambient, chill и мягкие звучания", trackIds = chillIds,
            isSystem = true, colorStart = 0xFF9DE7E0, colorEnd = 0xFF253D46,
        ),
        PlaylistEntity(
            id = "pl_open_energy", name = "Энергия без шума",
            description = "Pop, dance и бодрые треки", trackIds = energyIds,
            isSystem = true, colorStart = 0xFFF2C6A0, colorEnd = 0xFF5A3B35,
        ),
    )
    return DemoCatalog.Seed(tracks, artists, albums, playlists)
}

private fun OpenverseAudio.albumId(): String =
    "openverse_album_${audioSet.creator.ifBlank { creator }}_${audioSet.title.ifBlank { "single" }}"

private fun OpenverseAudio.artistId(): String =
    "openverse_artist_${creator.ifBlank { "unknown" }}"

private fun OpenverseAudio.toTrackEntity(): TrackEntity {
    val genre = genres.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: "Open music"
    val mood = when {
        genres.any { it.contains("ambient", true) || it.contains("chill", true) } -> "relax"
        genres.any { it.contains("happy", true) || it.contains("upbeat", true) } -> "happy"
        genres.any { it.contains("rock", true) || it.contains("energy", true) } -> "energetic"
        else -> "neutral"
    }
    val colors = colorFor(genre)
    val licenseName = license.uppercase() + if (licenseVersion.isBlank()) "" else " $licenseVersion"
    return TrackEntity(
        id = "openverse_$id",
        title = title,
        artist = creator.ifBlank { "Неизвестный автор" },
        artistId = artistId(),
        album = audioSet.title.ifBlank { "Openverse" },
        albumId = albumId(),
        genre = genre,
        mood = mood,
        // Openverse reports seconds; bundled seed values are already milliseconds.
        // Accept both forms so API results and the offline seed have the same unit.
        durationMs = when {
            duration in 1L..86_400L -> duration * 1_000L
            duration > 86_400L -> duration
            else -> 30_000L
        },
        streamUrl = url,
        audioAsset = "",
        lyrics = "",
        isExplicit = false,
        releaseDate = "",
        colorStart = colors.first,
        colorEnd = colors.second,
        sourceUrl = url,
        source = "openverse",
        coverUrl = thumbnail,
        externalUrl = foreignLandingUrl,
        attribution = attribution.ifBlank {
            "\"$title\" by ${creator.ifBlank { "Неизвестный автор" }} · $licenseName"
        },
        license = licenseName,
        licenseUrl = licenseUrl,
    )
}

private fun OpenverseAudio.toArtistEntity(): ArtistEntity {
    val colors = colorFor(genres.firstOrNull())
    return ArtistEntity(
        id = artistId(),
        name = creator.ifBlank { "Неизвестный автор" },
        genre = genres.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: "Open music",
        monthlyListeners = "",
        colorStart = colors.first,
        colorEnd = colors.second,
        imageUrl = thumbnail,
    )
}

private fun String.isHttpUrl(): Boolean = runCatching {
    val uri = java.net.URI(this)
    uri.scheme in setOf("http", "https") && !uri.host.isNullOrBlank()
}.getOrDefault(false)

private fun colorFor(genre: String?): Pair<Long, Long> {
    val value = genre.orEmpty().lowercase()
    val index = when {
        value.contains("electronic") || value.contains("dance") -> 0
        value.contains("pop") || value.contains("happy") -> 1
        value.contains("rock") || value.contains("reggae") -> 3
        else -> 2
    }
    return openverseColors[index]
}
