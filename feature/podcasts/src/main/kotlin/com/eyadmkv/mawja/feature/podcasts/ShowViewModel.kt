package com.eyadmkv.mawja.feature.podcasts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.DownloadOutcome
import com.eyadmkv.mawja.core.data.DownloadPolicy
import com.eyadmkv.mawja.core.data.EpisodeDownloads
import com.eyadmkv.mawja.core.data.PodcastRepository
import com.eyadmkv.mawja.core.podcast.FeedResult
import com.eyadmkv.mawja.core.podcast.PodcastEpisode
import com.eyadmkv.mawja.core.podcast.PodcastShow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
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
    /** Where each episode's download stands, by episode id. */
    val downloads: Map<String, EpisodeDownloadState> = emptyMap(),
    /** Set when a download was asked for on mobile data with the wifi rule on. */
    val blockedEpisode: PodcastEpisode? = null,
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
    private val downloads: EpisodeDownloads,
    private val overMobileData: Flow<Boolean>,
    private val metered: () -> Boolean,
    show: PodcastShow,
) : ViewModel() {

    private val downloadJobs = mutableMapOf<String, Job>()

    private val _state = MutableStateFlow(ShowUiState(show = show))
    val state: StateFlow<ShowUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.update { it.copy(subscribed = repository.isSubscribed(it.show.id)) }
        }
        load()
        loadDownloaded()
    }

    fun retry() = load()

    /**
     * Asking for a download: on a metered connection with the rule on, nothing starts and the screen
     * is told why, with the two ways forward. Silence here is the thing he hates most.
     */
    fun requestDownload(episode: PodcastEpisode, anyway: Boolean = false) {
        viewModelScope.launch {
            val allowed = anyway || DownloadPolicy.allows(
                overMobileData = overMobileData.first(),
                metered = metered(),
            )
            if (!allowed) {
                _state.update { it.copy(blockedEpisode = episode) }
                return@launch
            }
            startDownload(episode)
        }
    }

    fun dismissBlocked() = _state.update { it.copy(blockedEpisode = null) }

    fun cancelDownload(episode: PodcastEpisode) {
        downloadJobs.remove(episode.id)?.cancel()
        viewModelScope.launch {
            downloads.cancel(episode)
            _state.update { it.copy(downloads = it.downloads - episode.id) }
        }
    }

    fun removeDownload(episode: PodcastEpisode) {
        viewModelScope.launch {
            downloads.remove(episode.id)
            _state.update { it.copy(downloads = it.downloads + (episode.id to EpisodeDownloadState.NotDownloaded)) }
        }
    }

    private fun startDownload(episode: PodcastEpisode) {
        _state.update {
            it.copy(
                blockedEpisode = null,
                downloads = it.downloads + (episode.id to EpisodeDownloadState.Downloading(0f)),
            )
        }
        downloadJobs[episode.id] = viewModelScope.launch {
            val outcome = downloads.download(episode, _state.value.show) { written, total ->
                if (total > 0L) {
                    val progress = (written.toFloat() / total).coerceIn(0f, 1f)
                    _state.update {
                        it.copy(downloads = it.downloads + (episode.id to EpisodeDownloadState.Downloading(progress)))
                    }
                }
            }
            val final = when (outcome) {
                is DownloadOutcome.Done -> EpisodeDownloadState.Downloaded
                DownloadOutcome.Cancelled -> EpisodeDownloadState.NotDownloaded
                is DownloadOutcome.Failed -> EpisodeDownloadState.Failed
            }
            _state.update { it.copy(downloads = it.downloads + (episode.id to final)) }
            downloadJobs.remove(episode.id)
        }
    }

    fun toggleSubscription() {
        val current = _state.value
        viewModelScope.launch {
            val subscribed = repository.setSubscribed(current.show, !current.subscribed)
            _state.update { it.copy(subscribed = subscribed) }
        }
    }

    /** What is already on the phone, so a row opens showing a check rather than an arrow. */
    private fun loadDownloaded() {
        viewModelScope.launch {
            val onPhone = downloads.downloaded().map { it.episodeId }.toSet()
            _state.update { state ->
                state.copy(
                    downloads = state.downloads + onPhone.associateWith { EpisodeDownloadState.Downloaded },
                )
            }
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
                is FeedResult.Unreachable -> _state.update {
                    it.copy(episodes = emptyList(), loading = false, failure = ShowFailure.Unreachable)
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
        fun factory(
            repository: PodcastRepository,
            downloads: EpisodeDownloads,
            overMobileData: Flow<Boolean>,
            metered: () -> Boolean,
            show: PodcastShow,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ShowViewModel(repository, downloads, overMobileData, metered, show) }
        }
    }
}
