package com.nextmusic.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.data.PlaylistImporter
import com.nextmusic.app.domain.model.ImportBatch
import com.nextmusic.app.domain.model.ImportReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ImportViewModel(application: Application, container: AppContainer) :
    NmViewModel(application, container) {

    private val importer = PlaylistImporter()
    private val _content = MutableStateFlow("")
    val content: StateFlow<String> = _content.asStateFlow()
    private val _playlistName = MutableStateFlow("Мой импортированный плейлист")
    val playlistName: StateFlow<String> = _playlistName.asStateFlow()
    private val _source = MutableStateFlow("manual")
    val source: StateFlow<String> = _source.asStateFlow()
    private val _batch = MutableStateFlow<ImportBatch?>(null)
    val batch: StateFlow<ImportBatch?> = _batch.asStateFlow()
    private val _report = MutableStateFlow<ImportReport?>(null)
    val report: StateFlow<ImportReport?> = _report.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress.asStateFlow()
    private val _progressTotal = MutableStateFlow(0)
    val progressTotal: StateFlow<Int> = _progressTotal.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun setContent(value: String) {
        _content.value = value
        _error.value = null
    }

    fun setPlaylistName(value: String) {
        _playlistName.value = value
    }

    fun selectSource(value: String) {
        _source.value = value
        _message.value = when (value) {
            "manual" -> "Можно вставить или выбрать экспортированный плейлист."
            else -> "OAuth для $value не настроен в этой сборке. Не входим и не копируем audio: вы можете импортировать экспорт плейлиста файлом."
        }
        _error.value = null
    }

    fun parse() {
        if (_busy.value) return
        _busy.value = true
        _error.value = null
        _message.value = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val parsed = importer.parse(
                    content = _content.value,
                    source = _source.value,
                    name = _playlistName.value.trim(),
                )
                val catalog = repository.observeTracks().first()
                    .filter { it.source != "demo" && it.isPlayable }
                _batch.value = parsed
                _report.value = importer.match(parsed, catalog)
                _message.value = "Разобрано ${parsed.songs.size} композиций. Проверьте найденные и ненайденные треки."
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                _error.value = t.message ?: "Не удалось разобрать плейлист"
            } finally {
                _busy.value = false
            }
        }
    }

    fun importPlaylist(favoriteMatches: Boolean = false) {
        val current = _batch.value ?: return
        if (_busy.value) return
        _busy.value = true
        _error.value = null
        _message.value = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = repository.importPlaylist(current, favoriteMatches)
                _report.value = result
                _message.value = "Плейлист сохранён: ${result.importedCount} найдено, ${result.unmatched.size} не найдено."
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                _error.value = t.message ?: "Не удалось сохранить плейлист"
            } finally {
                _busy.value = false
            }
        }
    }

    /** Finds missing metadata in Openverse, then imports the updated matches. */
    fun findMissingAndImport(favoriteMatches: Boolean = false) {
        val current = _batch.value ?: return
        val missing = _report.value?.unmatched.orEmpty()
        if (missing.isEmpty()) {
            importPlaylist(favoriteMatches)
            return
        }
        if (_busy.value) return
        _busy.value = true
        _error.value = null
        _message.value = null
        _progress.value = 0
        _progressTotal.value = missing.size.coerceAtMost(10)
        viewModelScope.launch(Dispatchers.IO) {
            val failures = mutableListOf<String>()
            try {
                missing.take(10).forEachIndexed { index, song ->
                    _progress.value = index + 1
                    try {
                        val query = listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" ")
                        repository.searchOpenverse(query)
                        delay(350)
                    } catch (t: Throwable) {
                        if (t is kotlinx.coroutines.CancellationException) throw t
                        failures += song.title
                    }
                }
                val result = repository.importPlaylist(current, favoriteMatches)
                _report.value = result
                val suffix = if (missing.size > 10) " Обработаны первые 10 отсутствующих; остальные можно найти повторным запуском." else ""
                val failureSuffix = if (failures.isEmpty()) "" else " Не удалось найти: ${failures.joinToString()}."
                _message.value = "Плейлист сохранён: ${result.importedCount} найдено, ${result.unmatched.size} не найдено.$suffix$failureSuffix"
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                _error.value = t.message ?: "Не удалось найти отсутствующие композиции"
            } finally {
                _busy.value = false
                _progress.value = 0
                _progressTotal.value = 0
            }
        }
    }

    fun clearMessage() {
        _message.value = null
        _error.value = null
    }
}
