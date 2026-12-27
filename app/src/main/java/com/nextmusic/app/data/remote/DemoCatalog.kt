package com.nextmusic.app.data.remote

import com.nextmusic.app.data.local.entity.*

/**
 * NEXT MUSIC demo catalog.
 *
 * This is an explicitly labelled offline test catalog. Every track points to a
 * short generated WAV tone stored in `assets/audio/` (see tools/generate_audio.py).
 * These are original synthesized demo sounds, not commercial songs and not a
 * substitute for a licensed music catalog. Real catalog entries are seeded and
 * loaded separately by OpenverseCatalogDataSource.
 */
object DemoCatalog {

    private const val DUR = 12_000L

    data class Seed(
        val tracks: List<TrackEntity>,
        val artists: List<ArtistEntity>,
        val albums: List<AlbumEntity>,
        val playlists: List<PlaylistEntity>,
    )

    fun all(): Seed {
        val tracks = trackData.map { (id, title, artist, artistId, album, albumId, genre, mood, asset, colorS, colorE, lyrics) ->
            TrackEntity(
                id = id, title = title, artist = artist, artistId = artistId,
                album = album, albumId = albumId, genre = genre, mood = mood,
                durationMs = DUR, streamUrl = "asset:///audio/$asset", audioAsset = asset,
                sourceUrl = "asset:///audio/$asset",
                source = "demo",
                attribution = "Оригинальное демо-audio NEXT MUSIC · синтезированный тестовый сигнал",
                lyrics = lyrics, isExplicit = false, releaseDate = "2024",
                colorStart = colorS, colorEnd = colorE,
            )
        }
        return Seed(tracks, artistData, albumData, playlistData)
    }

    // ----- Artists -----
    private val artistData = listOf(
        ArtistEntity("a_nova", "NOVA ECHO", "Electronic", "2.4M", 0xFF8B5CF6, 0xFF22D3EE),
        ArtistEntity("a_lumen", "Lumen Void", "Synthwave", "1.8M", 0xFFEC4899, 0xFF8B5CF6),
        ArtistEntity("a_ember", "Ember Sky", "Lo-fi", "980K", 0xFFF59E0B, 0xFFEF4444),
        ArtistEntity("a_aria", "Aria Bloom", "Pop", "3.1M", 0xFF22D3EE, 0xFF3B82F6),
        ArtistEntity("a_kade", "Kade Rivers", "Hip-Hop", "2.0M", 0xFF10B981, 0xFF22D3EE),
        ArtistEntity("a_solace", "Solace", "Ambient", "640K", 0xFF6366F1, 0xFF8B5CF6),
        ArtistEntity("a_rune", "Rune", "Rock", "1.2M", 0xFFEF4444, 0xFFF59E0B),
        ArtistEntity("a_mira", "Mira Vale", "Jazz", "430K", 0xFFF472B6, 0xFFA78BFA),
    )

    // ----- Albums -----
    private val albumData = listOf(
        AlbumEntity("al_neon", "Neon Horizons", "NOVA ECHO", 2024, listOf("t01", "t02", "t03", "t04"), 0xFF8B5CF6, 0xFF22D3EE),
        AlbumEntity("al_midnight", "Midnight Circuit", "Lumen Void", 2023, listOf("t05", "t06", "t07"), 0xFFEC4899, 0xFF8B5CF6),
        AlbumEntity("al_warm", "Warm Static", "Ember Sky", 2024, listOf("t08", "t09", "t10"), 0xFFF59E0B, 0xFFEF4444),
        AlbumEntity("al_glow", "Glow Theory", "Aria Bloom", 2024, listOf("t11", "t12", "t13"), 0xFF22D3EE, 0xFF3B82F6),
        AlbumEntity("al_flow", "Flow State", "Kade Rivers", 2023, listOf("t14", "t15", "t16"), 0xFF10B981, 0xFF22D3EE),
        AlbumEntity("al_drift", "Drift", "Solace", 2024, listOf("t17", "t18"), 0xFF6366F1, 0xFF8B5CF6),
        AlbumEntity("al_spark", "Spark Line", "Rune", 2023, listOf("t19", "t20", "t21"), 0xFFEF4444, 0xFFF59E0B),
        AlbumEntity("al_blue", "Blue Hours", "Mira Vale", 2024, listOf("t22", "t23", "t24"), 0xFFF472B6, 0xFFA78BFA),
    )

    // ----- Tracks -----
    private val trackData = listOf(
        T("t01", "Neon Horizon", "NOVA ECHO", "a_nova", "Neon Horizons", "al_neon", "Electronic", "energetic", "t01.wav", 0xFF8B5CF6, 0xFF22D3EE, "Lights along the wire / We are the neon fire / Running through the night."),
        T("t02", "Pulse Drive", "NOVA ECHO", "a_nova", "Neon Horizons", "al_neon", "Electronic", "energetic", "t02.wav", 0xFF8B5CF6, 0xFF22D3EE, "Pulse in my chest / Drive me to the coast / We never slow down."),
        T("t03", "Glass City", "NOVA ECHO", "a_nova", "Neon Horizons", "al_neon", "Electronic", "focus", "t03.wav", 0xFF8B5CF6, 0xFF22D3EE, "Glass towers reflect / Everything we left / Somewhere in the dark."),
        T("t04", "Afterglow", "NOVA ECHO", "a_nova", "Neon Horizons", "al_neon", "Electronic", "chill", "t04.wav", 0xFF8B5CF6, 0xFF22D3EE, "Afterglow remains / Soft on the windowpane / Hold it while you can."),
        T("t05", "Midnight Circuit", "Lumen Void", "a_lumen", "Midnight Circuit", "al_midnight", "Synthwave", "energetic", "t05.wav", 0xFFEC4899, 0xFF8B5CF6, "Circuit in the night / Headlights burning bright / Take me anywhere."),
        T("t06", "Violet Rain", "Lumen Void", "a_lumen", "Midnight Circuit", "al_midnight", "Synthwave", "sad", "t06.wav", 0xFFEC4899, 0xFF8B5CF6, "Violet rain falls / On the empty malls / Dancing all alone."),
        T("t07", "Retrograde", "Lumen Void", "a_lumen", "Midnight Circuit", "al_midnight", "Synthwave", "chill", "t07.wav", 0xFFEC4899, 0xFF8B5CF6, "Retrograde again / Old familiar train / Back to where we start."),
        T("t08", "Warm Static", "Ember Sky", "a_ember", "Warm Static", "al_warm", "Lo-fi", "relax", "t08.wav", 0xFFF59E0B, 0xFFEF4444, "Warm static hums / Coffee and the drums / Easy, take your time."),
        T("t09", "Paper Planes", "Ember Sky", "a_ember", "Warm Static", "al_warm", "Lo-fi", "relax", "t09.wav", 0xFFF59E0B, 0xFFEF4444, "Paper planes glide / On the afternoon tide / Nothing left to prove."),
        T("t10", "Slow Sunday", "Ember Sky", "a_ember", "Warm Static", "al_warm", "Lo-fi", "relax", "t10.wav", 0xFFF59E0B, 0xFFEF4444, "Slow Sunday song / Nothing going wrong / Just the radio."),
        T("t11", "Glow Theory", "Aria Bloom", "a_aria", "Glow Theory", "al_glow", "Pop", "happy", "t11.wav", 0xFF22D3EE, 0xFF3B82F6, "Glow in your eyes / Brighter than the skies / We are alight."),
        T("t12", "Sweet Static", "Aria Bloom", "a_aria", "Glow Theory", "al_glow", "Pop", "happy", "t12.wav", 0xFF22D3EE, 0xFF3B82F6, "Sweet static sound / Spinning me around / Dance until the dawn."),
        T("t13", "Paradise Line", "Aria Bloom", "a_aria", "Glow Theory", "al_glow", "Pop", "energetic", "t13.wav", 0xFF22D3EE, 0xFF3B82F6, "Paradise line / Everything is fine / Flying out of sight."),
        T("t14", "Flow State", "Kade Rivers", "a_kade", "Flow State", "al_flow", "Hip-Hop", "energetic", "t14.wav", 0xFF10B981, 0xFF22D3EE, "Flow state on / Never gone / Riding to the sun."),
        T("t15", "City Streets", "Kade Rivers", "a_kade", "Flow State", "al_flow", "Hip-Hop", "energetic", "t15.wav", 0xFF10B981, 0xFF22D3EE, "City streets alive / Gotta survive / Moving like the tide."),
        T("t16", "Late Nights", "Kade Rivers", "a_kade", "Flow State", "al_flow", "Hip-Hop", "chill", "t16.wav", 0xFF10B981, 0xFF22D3EE, "Late nights and lows / Everybody knows / We keep it real."),
        T("t17", "Drift", "Solace", "a_solace", "Drift", "al_drift", "Ambient", "focus", "t17.wav", 0xFF6366F1, 0xFF8B5CF6, "Drift on the air / Nothing left to care / Weightless and free."),
        T("t18", "Quiet Space", "Solace", "a_solace", "Drift", "al_drift", "Ambient", "relax", "t18.wav", 0xFF6366F1, 0xFF8B5CF6, "Quiet space inside / Open up and ride / The calm of the sea."),
        T("t19", "Spark Line", "Rune", "a_rune", "Spark Line", "al_spark", "Rock", "energetic", "t19.wav", 0xFFEF4444, 0xFFF59E0B, "Spark line ignite / We were born to fight / Louder than the storm."),
        T("t20", "Red Horizon", "Rune", "a_rune", "Spark Line", "al_spark", "Rock", "energetic", "t20.wav", 0xFFEF4444, 0xFFF59E0B, "Red horizon calls / Breaking down the walls / We are not afraid."),
        T("t21", "Thunder Road", "Rune", "a_rune", "Spark Line", "al_spark", "Rock", "energetic", "t21.wav", 0xFFEF4444, 0xFFF59E0B, "Thunder on the road / Carrying the load / Free until the end."),
        T("t22", "Blue Hours", "Mira Vale", "a_mira", "Blue Hours", "al_blue", "Jazz", "chill", "t22.wav", 0xFFF472B6, 0xFFA78BFA, "Blue hours begin / Where do we begin / Soft upon the keys."),
        T("t23", "Velvet Mood", "Mira Vale", "a_mira", "Blue Hours", "al_blue", "Jazz", "relax", "t23.wav", 0xFFF472B6, 0xFFA78BFA, "Velvet mood tonight / Candle burning bright / Smoke upon the air."),
        T("t24", "Midnight Café", "Mira Vale", "a_mira", "Blue Hours", "al_blue", "Jazz", "chill", "t24.wav", 0xFFF472B6, 0xFFA78BFA, "Midnight café glow / Where the slow songs go / Time forgets to pass."),
    )

    // ----- System playlists -----
    private val playlistData = listOf(
        PlaylistEntity("pl_foryou", "Демо · для тебя", "Тестовая подборка синтезированного аудио", listOf("t01", "t11", "t05", "t14", "t08"), true, 0xFF8B5CF6, 0xFF22D3EE),
        PlaylistEntity("pl_dailymix", "Демо · микс #1", "NOVA ECHO, Aria Bloom, Lumen Void · демо", listOf("t01", "t02", "t11", "t12", "t05"), true, 0xFF8B5CF6, 0xFFEC4899),
        PlaylistEntity("pl_chill", "Демо · расслабление", "Тестовые треки для отдыха", listOf("t08", "t09", "t10", "t18", "t23"), true, 0xFF10B981, 0xFF22D3EE),
        PlaylistEntity("pl_focus", "Демо · концентрация", "Тестовый эмбиент и лоу-фай", listOf("t03", "t17", "t18", "t08"), true, 0xFF6366F1, 0xFF8B5CF6),
        PlaylistEntity("pl_energy", "Демо · энергия", "Тестовые треки для проверки плеера", listOf("t19", "t20", "t21", "t13", "t14", "t15"), true, 0xFFEF4444, 0xFFF59E0B),
        PlaylistEntity("pl_new", "Демо · новинки", "Синтезированный тестовый каталог", listOf("t01", "t08", "t11", "t17", "t22"), true, 0xFF22D3EE, 0xFF3B82F6),
        PlaylistEntity("pl_popular", "Демо · популярное", "Тестовая подборка, не реальные чарты", listOf("t11", "t14", "t05", "t19", "t01"), true, 0xFFEC4899, 0xFF8B5CF6),
    )

    // Moods and genres used by the home carousels.
    val moods = listOf("energetic", "chill", "happy", "relax", "sad", "focus")
    val genres = listOf("Electronic", "Synthwave", "Lo-fi", "Pop", "Hip-Hop", "Ambient", "Rock", "Jazz")

    private data class T(
        val id: String, val title: String, val artist: String, val artistId: String,
        val album: String, val albumId: String, val genre: String, val mood: String,
        val asset: String, val colorS: Long, val colorE: Long, val lyrics: String,
    )
}
