package com.eyadmkv.mawja.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.StationRepository
import com.eyadmkv.mawja.core.model.Station
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Home's whole state. One immutable state object, one flow, as docs/ARCHITECTURE.md asks.
 *
 * The cache is read first so the list is never empty while the directory is being asked, and a
 * failed refresh shows the offline banner over what is already there instead of an error screen.
 */
data class HomeUiState(
    val isLoading: Boolean = true,
    val stations: List<Station> = emptyList(),
    val offline: Boolean = false,
    /** Shown at the end of the section header: the market the list is for. */
    val countryLabel: String = "",
)

class HomeViewModel(
    private val repository: StationRepository,
    private val countryCode: String,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        _state.value = HomeUiState(countryLabel = countryCode)
        load()
    }

    fun load(force: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = it.stations.isEmpty()) }

            val cached = repository.cachedTopInCountry(countryCode)
            if (cached.isNotEmpty()) {
                _state.update { it.copy(stations = cached, isLoading = false) }
            }

            val reached = repository.refreshTopInCountry(countryCode, force)
            val stations = repository.cachedTopInCountry(countryCode)
            _state.update {
                it.copy(
                    stations = stations,
                    offline = !reached && stations.isEmpty(),
                    isLoading = false,
                    countryLabel = countryCode,
                )
            }
        }
    }

    companion object {
        fun factory(repository: StationRepository, countryCode: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { HomeViewModel(repository, countryCode) }
            }
    }
}
