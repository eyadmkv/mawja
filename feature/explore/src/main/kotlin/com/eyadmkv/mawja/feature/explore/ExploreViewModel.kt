package com.eyadmkv.mawja.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.StationRepository
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.model.StationOrder
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What Explore is asking the directory, and what came back.
 *
 * [stations] and [loading] are separate so a filter change never blanks the list: the previous
 * answer stays on screen until the new one arrives, which is the difference between a list that
 * narrows and a screen that looks broken for half a second.
 *
 * [offline] is not the same answer as an empty list. Empty means the directory replied and nothing
 * matches; offline means the question was never answered. The screen says those differently.
 */
data class ExploreUiState(
    val genre: String? = null,
    val language: String? = DEFAULT_LANGUAGE,
    val countryCode: String? = null,
    val order: StationOrder = StationOrder.Popular,
    val stations: List<Station> = emptyList(),
    val loading: Boolean = true,
    val offline: Boolean = false,
    /** True once the directory has answered at least once, so "no matches" is a real answer. */
    val loaded: Boolean = false,
) {
    val hasFilters: Boolean
        get() = genre != null || countryCode != null || language != DEFAULT_LANGUAGE

    /** The filters as they would be after clearing: the language default stays, it is the market. */
    val cleared: ExploreUiState
        get() = copy(genre = null, countryCode = null, language = DEFAULT_LANGUAGE)
}

const val DEFAULT_LANGUAGE = "arabic"

/**
 * Explore asks one question at a time and keeps the last answer while the next is in flight. A new
 * question cancels the one before it, so a slow reply for a filter the user has already left cannot
 * overwrite the list they are looking at.
 */
class ExploreViewModel(private val repository: StationRepository) : ViewModel() {

    private val _state = MutableStateFlow(ExploreUiState())
    val state: StateFlow<ExploreUiState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        load()
    }

    fun selectGenre(tag: String?) = update { it.copy(genre = tag) }

    fun selectLanguage(code: String?) = update { it.copy(language = code) }

    fun selectCountry(code: String?) = update { it.copy(countryCode = code) }

    fun selectOrder(order: StationOrder) = update { it.copy(order = order) }

    fun clearFilters() = update { it.cleared }

    fun retry() = load()

    private fun update(change: (ExploreUiState) -> ExploreUiState) {
        _state.update(change)
        load()
    }

    private fun load() {
        job?.cancel()
        val question = _state.value
        _state.update { it.copy(loading = true) }
        job = viewModelScope.launch {
            val result = repository.discover(
                tag = question.genre,
                language = question.language,
                countryCode = question.countryCode,
                order = question.order,
            )
            _state.update {
                it.copy(
                    // Keep what is on screen when the directory could not be reached.
                    stations = if (result.offline) it.stations else result.stations,
                    loading = false,
                    offline = result.offline,
                    loaded = it.loaded || !result.offline,
                )
            }
        }
    }

    companion object {
        fun factory(repository: StationRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { ExploreViewModel(repository) } }
    }
}
