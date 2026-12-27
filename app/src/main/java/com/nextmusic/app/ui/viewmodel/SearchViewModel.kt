package com.nextmusic.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.domain.model.SearchResult
import com.nextmusic.app.domain.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(application: Application, container: AppContainer) :
    NmViewModel(application, container) {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val _request = MutableStateFlow(0L)

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    val recentSearches: StateFlow<List<String>> = settings.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val popularSearches = flowOf(listOf("Electronic", "Pop", "Jazz", "Ambient", "Rock", "Reggae"))

    val results: StateFlow<SearchResult> = combine(_query, _request) { query, _ -> query }
        .debounce(450)
        .flatMapLatest { q ->
            if (q.isBlank()) {
                _searching.value = false
                _searchError.value = null
                flowOf(SearchResult())
            } else {
                _searching.value = true
                _searchError.value = null
                flow {
                    // Local results are useful even when the network is unavailable.
                    emit(repository.search(q).first())
                    if (q.trim().length >= 2) {
                        try {
                            repository.searchOpenverse(q)
                            emit(repository.search(q).first())
                        } catch (t: Throwable) {
                            if (t is CancellationException) throw t
                            _searchError.value = t.message ?: "Openverse временно недоступен"
                            emit(repository.search(q).first())
                        }
                    }
                }.flowOn(Dispatchers.IO)
                    .onCompletion {
                        if (_query.value == q) _searching.value = false
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResult())

    fun setQuery(q: String) {
        _query.value = q
        if (q.isBlank()) {
            _searching.value = false
            _searchError.value = null
        } else {
            _searchError.value = null
        }
    }

    fun submitSearch(q: String) {
        val value = q.trim()
        if (value.isNotEmpty()) viewModelScope.launch { settings.addSearch(value) }
        setQuery(value)
        _request.value += 1
    }

    fun clearQuery() {
        setQuery("")
    }

    fun removeRecent(q: String) {
        viewModelScope.launch { settings.removeSearch(q) }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) = playback.playTracks(tracks, startIndex)
}
