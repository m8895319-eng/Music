package com.nextmusic.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.nextmusic.app.data.AppContainer
import com.nextmusic.app.domain.model.SearchResult
import com.nextmusic.app.domain.model.Track
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(application: Application, container: AppContainer) :
    NmViewModel(application, container) {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    val recentSearches: StateFlow<List<String>> = settings.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val popularSearches = flowOf(listOf("NOVA ECHO", "Lumen Void", "energetic", "Jazz", "Ambient", "Hip-Hop"))

    val results: StateFlow<SearchResult> = _query
        .debounce(200)
        .flatMapLatest { q ->
            if (q.isBlank()) {
                _searching.value = false
                _searchError.value = null
                flowOf(SearchResult())
            } else {
                _searching.value = true
                _searchError.value = null
                repository.search(q)
                    .catch { error ->
                        _searchError.value = error.message ?: "Поиск временно недоступен"
                        emit(SearchResult())
                    }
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
    }

    fun clearQuery() {
        setQuery("")
    }

    fun removeRecent(q: String) {
        viewModelScope.launch { settings.removeSearch(q) }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) = playback.playTracks(tracks, startIndex)
}
