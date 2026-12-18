package com.eyadmkv.mawja.feature.podcasts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eyadmkv.mawja.core.data.DownloadedEpisode
import com.eyadmkv.mawja.core.data.EpisodeDownloads
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DownloadsUiState(
    val episodes: List<DownloadedEpisode> = emptyList(),
    val loading: Boolean = true,
) {
    /** Sizes read from the files, added up for the header. */
    val totalBytes: Long get() = episodes.sumOf { it.file()?.length() ?: 0L }
}

/** What is on the phone, with the sizes the files actually take. */
class DownloadsViewModel(private val downloads: EpisodeDownloads) : ViewModel() {

    private val _state = MutableStateFlow(DownloadsUiState())
    val state: StateFlow<DownloadsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val episodes = downloads.downloaded().sortedByDescending { it.downloadedAtEpochMs }
            _state.update { it.copy(episodes = episodes, loading = false) }
        }
    }

    fun delete(episodeId: String) {
        viewModelScope.launch {
            downloads.remove(episodeId)
            refresh()
        }
    }

    /** Undo: the file comes back from the feed, and the row with it. */
    fun restore(episode: DownloadedEpisode) {
        viewModelScope.launch {
            downloads.restore(episode)
            refresh()
        }
    }

    companion object {
        fun factory(downloads: EpisodeDownloads): ViewModelProvider.Factory =
            viewModelFactory { initializer { DownloadsViewModel(downloads) } }
    }
}
