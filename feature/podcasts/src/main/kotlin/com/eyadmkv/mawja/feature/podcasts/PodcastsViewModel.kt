package com.eyadmkv.mawja.feature.podcasts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.PodcastRepository
import com.eyadmkv.mawja.core.podcast.DirectoryResult
import com.eyadmkv.mawja.core.podcast.PodcastShow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The browse screen: the storefront chart until something is typed, search once it is, and a genre
 * when one is picked.
 *
 * A failure is kept as the directory's own reason rather than collapsed into "error", because
 * throttled wants a wait, unavailable wants a connection, and neither is the same as a search that
 * genuinely found nothing.
 */
data class PodcastsUiState(
    val query: String = "",
    /** The genre being browsed, or null for the chart. */
    val genre: String? = null,
    val shows: List<PodcastShow> = emptyList(),
    val subscribed: Set<String> = emptySet(),
    val loading: Boolean = true,
    val failure: DirectoryResult.Reason? = null,
    val loaded: Boolean = false,
) {
    val searching: Boolean get() = query.isNotBlank()
    val empty: Boolean get() = loaded && failure == null && shows.isEmpty()
}

class PodcastsViewModel(
    private val repository: PodcastRepository,
    private val countryCode: Flow<String>,
) : ViewModel() {

    private val _state = MutableStateFlow(PodcastsUiState())
    val state: StateFlow<PodcastsUiState> = _state.asStateFlow()

    private var country: String = "EG"
    private var job: Job? = null

    init {
        viewModelScope.launch {
            countryCode.collect { code ->
                val changed = code != country
                country = code
                if (changed || !_state.value.loaded) load()
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(subscribed = repository.subscriptions().map { show -> show.id }.toSet()) }
        }
    }

    fun onQueryChange(text: String) {
        _state.update { it.copy(query = text) }
        job?.cancel()
        if (text.isBlank()) {
            load()
            return
        }
        job = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            load()
        }
    }

    fun selectGenre(genre: String?) {
        _state.update { it.copy(genre = genre, query = "") }
        load()
    }

    fun retry() = load()

    /** Subscribe or unsubscribe, and keep the star honest whatever the store answers. */
    fun toggleSubscription(show: PodcastShow) {
        val subscribed = show.id in _state.value.subscribed
        viewModelScope.launch {
            val nowSubscribed = repository.setSubscribed(show, !subscribed)
            _state.update {
                it.copy(
                    subscribed = if (nowSubscribed) it.subscribed + show.id else it.subscribed - show.id,
                )
            }
        }
    }

    private fun load() {
        job?.cancel()
        val question = _state.value
        // The previous answer stays on screen while the next question runs.
        _state.update { it.copy(loading = true) }
        job = viewModelScope.launch {
            val result = when {
                question.query.isNotBlank() -> repository.search(question.query, country)
                question.genre != null -> repository.browseGenre(question.genre, country)
                else -> repository.topShows(country)
            }
            _state.update {
                when (result) {
                    is DirectoryResult.Ok -> it.copy(
                        shows = result.value,
                        loading = false,
                        failure = null,
                        loaded = true,
                    )
                    is DirectoryResult.Failed -> it.copy(
                        loading = false,
                        failure = result.reason,
                    )
                }
            }
        }
    }

    companion object {
        const val DEBOUNCE_MS = 300L

        fun factory(repository: PodcastRepository, countryCode: Flow<String>): ViewModelProvider.Factory =
            viewModelFactory { initializer { PodcastsViewModel(repository, countryCode) } }
    }
}

/** The genres the browse chips offer, as Apple's index names them. */
val PODCAST_GENRES = listOf(
    "Education",
    "Comedy",
    "News",
    "Society & Culture",
    "Arts",
    "Business",
)
