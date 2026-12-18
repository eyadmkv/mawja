package com.eyadmkv.mawja.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.CustomStationError
import com.eyadmkv.mawja.core.data.StationRepository
import com.eyadmkv.mawja.core.model.Station
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomStationsUiState(
    val stations: List<Station> = emptyList(),
    val name: String = "",
    val url: String = "",
    /** Set after a failed add, cleared as soon as either field changes. */
    val error: CustomStationError? = null,
    val saving: Boolean = false,
    /** Set for the moment after a station is added, so the form says it worked. */
    val added: Boolean = false,
    /** The station waiting on a delete confirmation. */
    val pendingDelete: Station? = null,
)

/**
 * The hand-typed stations: what is stored, the two fields of the form, and the one rule that decides
 * whether the form can submit.
 *
 * The rule itself lives in [StationRepository]'s module, not here, so the form and the store cannot
 * disagree about what a valid station is.
 */
class CustomStationsViewModel(private val repository: StationRepository) : ViewModel() {

    private val _state = MutableStateFlow(CustomStationsUiState())
    val state: StateFlow<CustomStationsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(stations = repository.customStations()) }
        }
    }

    fun onNameChange(value: String) = _state.update { it.copy(name = value, error = null, added = false) }

    fun onUrlChange(value: String) = _state.update { it.copy(url = value, error = null, added = false) }

    fun add() {
        val current = _state.value
        if (current.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val error = repository.addCustomStation(current.name, current.url)
            _state.update {
                if (error == null) {
                    it.copy(
                        stations = repository.customStations(),
                        name = "",
                        url = "",
                        saving = false,
                        error = null,
                        added = true,
                    )
                } else {
                    it.copy(saving = false, error = error, added = false)
                }
            }
        }
    }

    fun askDelete(station: Station) = _state.update { it.copy(pendingDelete = station) }

    fun dismissDelete() = _state.update { it.copy(pendingDelete = null) }

    fun confirmDelete() {
        val station = _state.value.pendingDelete ?: return
        _state.update { it.copy(pendingDelete = null) }
        viewModelScope.launch {
            repository.removeCustomStation(station.id)
            _state.update { it.copy(stations = repository.customStations()) }
        }
    }

    companion object {
        fun factory(repository: StationRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CustomStationsViewModel(repository) }
        }
    }
}
