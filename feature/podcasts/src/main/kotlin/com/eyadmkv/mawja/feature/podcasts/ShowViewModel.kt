package com.eyadmkv.mawja.feature.podcasts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.PodcastRepository
import com.eyadmkv.mawja.core.podcast.FeedResult
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why a show page has no episodes to list, in the terms the screen can actually say out loud. */
enum class ShowFailure { NoFeed, Unreachable, NotAFeed, TooLarge, Empty }

data class ShowUiState(
    val show: PodcastShow,
    val episodes: List<PodcastEpisode> = emptyList(),
    val loading: Boolean = true,
    val failure: ShowFailure? = null,
    val subscribed: Boolean = false,
    /** A body that parsed far enough to keep its episodes is still worth showing, with a warning. */
    val truncated: Boolean = false,
)

/**
 * One show: its feed, parsed, newest first.
 *
 * The feed is read once per visit and kept while the screen is open; a subscription is stored so the
 * list of subscribed shows works without a network call, but the episodes themselves are not cached
 * yet, and the screen says so plainly when the feed cannot be read.
 */
class ShowViewModel(
    private val repository: PodcastRepository,
    show: PodcastShow,
) : ViewModel() {

    private val _state = MutableStateFlow(ShowUiState(show = show))
    val state: StateFlow<ShowUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.update { it.copy(subscribed = repository.isSubscribed(it.show.id)) }
        }
        load()
    }

    fun retry() = load()

    fun toggleSubscription() {
        val current = _state.value
        viewModelScope.launch {
            val subscribed = repository.setSubscribed(current.show, !current.subscribed)
            _state.update { it.copy(subscribed = subscribed) }
        }
    }

    private fun load() {
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            when (val result = repository.feed(_state.value.show)) {
                is FeedResult.Ok -> _state.update {
                    it.copy(episodes = result.feed.episodes, loading = false, failure = null, truncated = result.feed.truncated)
                }
                is FeedResult.Malformed -> _state.update {
                    it.copy(episodes = result.feed.episodes, loading = false, failure = null, truncated = true)
                }
                is FeedResult.EmptyFeed -> _state.update {
                    it.copy(episodes = emptyList(), loading = false, failure = ShowFailure.Empty)
                }
                is FeedResult.FeedTooLarge -> _state.update {
                    it.copy(episodes = emptyList(), loading = false, failure = ShowFailure.TooLarge)
                }
                is FeedResult.NotAFeed -> _state.update {
                    it.copy(
                        episodes = emptyList(),
                        loading = false,
                        failure = if (it.show.feedUrl.isNullOrBlank()) ShowFailure.NoFeed else ShowFailure.NotAFeed,
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: PodcastRepository, show: PodcastShow): ViewModelProvider.Factory =
            viewModelFactory { initializer { ShowViewModel(repository, show) } }
    }
}
