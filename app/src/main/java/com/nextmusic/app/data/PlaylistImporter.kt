package com.nextmusic.app.data

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextmusic.app.domain.model.ImportBatch
import com.nextmusic.app.domain.model.ImportMatch
import com.nextmusic.app.domain.model.ImportReport
import com.nextmusic.app.domain.model.ImportedSong
import com.nextmusic.app.domain.model.Track

/**
 * Metadata-only playlist importer. It deliberately does not download or copy
 * audio from Spotify, Apple Music, YouTube Music, Yandex Music or any other service.
 */
class PlaylistImporter {

    fun parse(
        content: String,
        source: String = "manual",
        name: String = "Импортированный плейлист",
    ): ImportBatch {
        val value = content.trim()
        require(value.isNotEmpty()) { "Файл плейлиста пуст" }
        val batch = if (value.first() == '[' || value.first() == '{') {
            parseJson(value)
        } else {
            parseDelimitedOrText(value)
        }
        require(batch.songs.isNotEmpty()) { "В плейлисте не найдено композиций" }
        return batch.copy(source = source, name = name.ifBlank { batch.name })
    }

    fun match(batch: ImportBatch, catalog: List<Track>): ImportReport {
        val matches = batch.songs.map { song ->
            val best = catalog
                .mapNotNull { track -> score(song, track)?.let { track to it } }
                .maxByOrNull { it.second }
                ?.first
            ImportMatch(song, best)
        }
        return ImportReport(
            matches = matches,
            unmatched = matches.filter { it.track == null }.map { it.song },
        )
    }

    private fun parseJson(content: String): ImportBatch {
        val root = try {
            JsonParser.parseString(content)
        } catch (error: Exception) {
            throw IllegalArgumentException("Не удалось разобрать JSON плейлиста", error)
        }
        val playlistName = root.asJsonObjectOrNull()?.stringField("name", "title", "playlist") ?: "Импортированный плейлист"
        val array = when {
            root.isJsonArray -> root.asJsonArray
            root.isJsonObject && root.asJsonObject.has("tracks") ->
                root.asJsonObject.getAsJsonArray("tracks")
            root.isJsonObject && root.asJsonObject.has("items") ->
                root.asJsonObject.getAsJsonArray("items")
            root.isJsonObject && root.asJsonObject.has("playlists") ->
                root.asJsonObject.getAsJsonArray("playlists")?.firstOrNull()?.let { playlist ->
                    playlist.asJsonObjectOrNull()?.getAsJsonArray("tracks") ?: JsonArray()
                } ?: JsonArray()
            root.isJsonObject -> JsonArray().apply { add(root) }
            else -> JsonArray()
        }
        val songs = array.mapNotNull { jsonSong(it) }
        return ImportBatch(name = playlistName, songs = songs)
    }

    private fun jsonSong(element: JsonElement): ImportedSong? {
        if (element.isJsonPrimitive) {
            val value = element.asString.trim()
            return value.takeIf { it.isNotBlank() }?.let { ImportedSong(it) }
        }
        val obj = element.asJsonObjectOrNull() ?: return null
        val title = obj.stringField("title", "name", "track", "song")
        if (title.isBlank()) return null
        val artist = obj.stringField("artist", "artistName", "creator", "performer")
            .ifBlank {
                obj.getAsJsonArray("artists")?.mapNotNull { artist ->
                    artist.asJsonObjectOrNull()?.stringField("name", "title")
                        ?: artist.takeIf { it.isJsonPrimitive }?.asString
                }?.joinToString(", ").orEmpty()
            }
        val album = obj.stringField("album", "albumName", "collection")
        return ImportedSong(title = title, artist = artist, album = album)
    }

    private fun parseDelimitedOrText(content: String): ImportBatch {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.isEmpty()) return ImportBatch("Импортированный плейлист", songs = emptyList())
        val firstFields = splitDelimited(lines.first())
        val hasHeader = firstFields.any { normalizeHeader(it) in headerNames } &&
            firstFields.size > 1
        val delimiter = chooseDelimiter(lines.first())
        val titleIndex = if (hasHeader) firstFields.indexOfFirst { normalizeHeader(it) in titleHeaders }.let { if (it < 0) 0 else it } else 0
        val artistIndex = if (hasHeader) firstFields.indexOfFirst { normalizeHeader(it) in artistHeaders } else -1
        val albumIndex = if (hasHeader) firstFields.indexOfFirst { normalizeHeader(it) in albumHeaders } else -1
        val dataLines = if (hasHeader) lines.drop(1) else lines
        val songs = dataLines.mapNotNull { line ->
            val fields = splitDelimited(line, delimiter)
            if (fields.size > 1) {
                val title = fields.getOrNull(titleIndex).orEmpty().trim()
                val artist = if (artistIndex >= 0) fields.getOrNull(artistIndex).orEmpty().trim() else fields.getOrNull(1).orEmpty().trim()
                val album = if (albumIndex >= 0) fields.getOrNull(albumIndex).orEmpty().trim() else fields.getOrNull(2).orEmpty().trim()
                ImportedSong(title.removeSurrounding("\""), artist.removeSurrounding("\""), album.removeSurrounding("\""))
            } else {
                parsePlainLine(line)
            }
        }.filter { it.title.isNotBlank() }
        return ImportBatch("Импортированный плейлист", songs = songs)
    }

    private fun parsePlainLine(line: String): ImportedSong {
        val clean = line.replace(Regex("^\\s*\\d+[.)]\\s*"), "").trim().removeSurrounding("\"")
        val separator = listOf(" — ", " – ", " - ", "\t").firstOrNull { clean.contains(it) }
        if (separator == null) return ImportedSong(clean)
        val parts = clean.split(separator, limit = 2)
        return ImportedSong(
            title = parts[0].trim(),
            artist = parts.getOrElse(1) { "" }.trim(),
        )
    }

    private fun chooseDelimiter(line: String): Char = when {
        line.count { it == '\t' } > 0 -> '\t'
        line.count { it == ';' } > line.count { it == ',' } -> ';'
        else -> ','
    }

    private fun splitDelimited(line: String, delimiter: Char = chooseDelimiter(line)): List<String> {
        if (delimiter == '\t' && !line.contains('\t')) return listOf(line)
        if (delimiter != '\t' && !line.contains(delimiter)) return listOf(line)
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        line.forEach { char ->
            when {
                char == '"' -> quoted = !quoted
                char == delimiter && !quoted -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(char)
            }
        }
        result += current.toString()
        return result
    }

    private fun score(song: ImportedSong, track: Track): Int? {
        val wantedTitle = normalize(song.title)
        val wantedArtist = normalizeArtist(song.artist)
        val trackTitle = normalize(track.title)
        val trackArtist = normalizeArtist(track.artist)
        if (wantedTitle.isBlank() || trackTitle.isBlank()) return null
        val titleScore = when {
            wantedTitle == trackTitle -> 70
            wantedTitle.length >= 3 && trackTitle.contains(wantedTitle) -> 45
            trackTitle.length >= 3 && wantedTitle.contains(trackTitle) -> 45
            else -> return null
        }
        if (wantedArtist.isBlank()) return titleScore
        if (trackArtist.isBlank()) return null
        val artistScore = when {
            wantedArtist == trackArtist -> 30
            wantedArtist.length >= 3 && trackArtist.contains(wantedArtist) -> 20
            trackArtist.length >= 3 && wantedArtist.contains(trackArtist) -> 20
            else -> return null
        }
        return titleScore + artistScore
    }

    private fun normalize(value: String): String = value
        .lowercase()
        .replace(Regex("\\([^)]*\\)"), " ")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")

    private fun normalizeArtist(value: String): String = normalize(value)
        .replace(Regex("\\b(feat|ft|with)\\b.*$"), "")
        .trim()

    private fun normalizeHeader(value: String): String = normalize(value)

    private fun JsonObject.stringField(vararg keys: String): String = keys.firstNotNullOfOrNull { key ->
        get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotEmpty() }
    }.orEmpty()

    private fun JsonElement.asJsonObjectOrNull(): JsonObject? =
        if (isJsonObject) asJsonObject else null

    private companion object {
        val headerNames = setOf("title", "name", "track", "song", "artist", "artistname", "album", "albumname")
        val titleHeaders = setOf("title", "name", "track", "song")
        val artistHeaders = setOf("artist", "artistname", "creator", "performer")
        val albumHeaders = setOf("album", "albumname", "collection")
    }
}
