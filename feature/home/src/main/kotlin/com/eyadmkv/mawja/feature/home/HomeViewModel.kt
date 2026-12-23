package com.eyadmkv.mawja.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.StationRepository
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.model.Station
import kotlinx.coroutines.flow.Flow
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
    val recent: List<Station> = emptyList(),
    /** The market the list is for; the header names it in the app's own language. */
    val countryCode: String = Countries.default.code,
)

class HomeViewModel(
    private val repository: StationRepository,
    private val countryCode: Flow<String>,
    private val onCountrySelected: (String) -> Unit = {},
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var currentCountry: String = Countries.default.code

    init {
        viewModelScope.launch {
            repository.recentStations().collect { recent -> _state.update { it.copy(recent = recent) } }
        }
        viewModelScope.launch {
            countryCode.collect { code ->
                if (code == currentCountry && _state.value.stations.isNotEmpty()) return@collect
                currentCountry = code
                _state.value = HomeUiState(
                    countryCode = code,
                    isLoading = true,
                    recent = _state.value.recent,
                )
                load()
            }
        }
    }

    fun selectCountry(code: String) = onCountrySelected(code)

    fun load(force: Boolean = false) {
        val country = currentCountry
        viewModelScope.launch {
            _state.update { it.copy(isLoading = it.stations.isEmpty()) }

            val cached = repository.cachedTopInCountry(country)
            if (cached.isNotEmpty()) {
                _state.update { it.copy(stations = cached, isLoading = false) }
            }

            val reached = repository.refreshTopInCountry(country, force)
            val stations = repository.cachedTopInCountry(country)
            _state.update {
                it.copy(
                    stations = stations,
                    offline = !reached && stations.isEmpty(),
                    isLoading = false,
                    countryCode = country,
                )
            }
        }
    }

    companion object {
        fun factory(
            repository: StationRepository,
            countryCode: Flow<String>,
            onCountrySelected: (String) -> Unit,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(repository, countryCode, onCountrySelected) }
        }
    }
}
