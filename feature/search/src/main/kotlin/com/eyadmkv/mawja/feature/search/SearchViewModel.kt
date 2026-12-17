package com.eyadmkv.mawja.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.StationRepository
import com.eyadmkv.mawja.core.model.Station
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<Station> = emptyList(),
    val isSearching: Boolean = false,
)

/**
 * Search by name. Results land 300 ms after typing stops (PRD F3), which is the debounce below
 * rather than a request per keystroke.
 */
class SearchViewModel(
    private val repository: StationRepository,
    private val countryCode: Flow<String>,
) : ViewModel() {

    private var country: String? = null
    private var lastQuery: String = ""

    init {
        viewModelScope.launch {
            countryCode.collect { code ->
                country = code
                if (lastQuery.isNotBlank()) onQueryChange(lastQuery)
            }
        }
    }

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(text: String) {
        lastQuery = text
        _state.update { it.copy(query = text, isSearching = text.trim().length >= MIN_QUERY) }
        searchJob?.cancel()
        if (text.trim().length < MIN_QUERY) {
            _state.update { it.copy(results = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            val scoped = country
            val results = repository.search(text, countryCode = scoped)
            _state.update { it.copy(results = results, isSearching = false) }
        }
    }

    companion object {
        const val DEBOUNCE_MS = 300L
        const val MIN_QUERY = 2

        fun factory(repository: StationRepository, countryCode: Flow<String>): ViewModelProvider.Factory =
            viewModelFactory { initializer { SearchViewModel(repository, countryCode) } }
    }
}
