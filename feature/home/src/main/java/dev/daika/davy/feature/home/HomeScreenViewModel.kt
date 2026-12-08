package dev.daika.davy.feature.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.Feed
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.GetAnimeVideosUseCase
import dev.daika.davy.core.domain.usecase.GetFeedUseCase
import dev.daika.davy.core.domain.usecase.ObserveHistoryUseCase
import dev.daika.davy.core.domain.usecase.SaveWatchProgressUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
object HomeScreenDestination

@HiltViewModel
class HomeScreenViewModel @Inject constructor(
    private val getFeedUseCase: GetFeedUseCase,
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val getAnimeVideosUseCase: GetAnimeVideosUseCase,
    private val saveAnimeHistoryUseCase: SaveWatchProgressUseCase,
    observeHistoryUseCase: ObserveHistoryUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow<HomeScreenUiState>(HomeScreenUiState.Loading)
    val uiState = _uiState.asStateFlow()
    val history = observeHistoryUseCase().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    init {
        loadFeed()
    }

    fun loadFeed() {
        _uiState.value = HomeScreenUiState.Loading
        viewModelScope.launch {
            try {
                val feed = getFeedUseCase()
                _uiState.value = HomeScreenUiState.Success(feed)
            } catch (e: Exception) {
                _uiState.value = HomeScreenUiState.Error(e.message ?: "Unknown error")
                Log.e("HomeScreenViewModel", "Error loading feed: ${e.message}", e)
            }
        }
    }

    fun refreshHistoryItem(animeId: Int) {
        val item = history.value.find { it.animeId == animeId }
        val now = System.currentTimeMillis()
        if (item != null && now - item.updatedAt < 600_000 && ((item.nextEpisodeAtSec != null && item.nextEpisodeAtSec!! <= now / 1000) || item.airedEpisodes < item.availableEpisodes)) {
            viewModelScope.launch {
                var updatedItem: WatchHistoryItem?
                if (item.nextEpisodeAtSec != null && item.nextEpisodeAtSec!! <= now) {
                    val anime = getAnimeDetailsUseCase(animeId, needVideos = true)
                    updatedItem = item.copy(
                        status = anime.status,
                        totalEpisodes = anime.totalEpisodes,
                        airedEpisodes = anime.airedEpisodes,
                        nextEpisodeAtSec = anime.nextEpisodeDate,
                        availableEpisodes = anime.translations.asSequence()
                            .flatMap { it.availablePlayers }.flatMap { it.episodes }
                            .mapNotNull { it.title.toIntOrNull() }.maxOrNull() ?: 0,
                        updatedAt = now
                    )
                } else {
                    val translations = getAnimeVideosUseCase(animeId)
                    updatedItem = item.copy(
                        availableEpisodes = translations.asSequence()
                            .flatMap { it.availablePlayers }.flatMap { it.episodes }
                            .mapNotNull { it.title.toIntOrNull() }.maxOrNull() ?: 0,
                        updatedAt = now
                    )
                }
                saveAnimeHistoryUseCase(updatedItem)
            }
        }
    }
}

sealed interface HomeScreenUiState {
    object Loading : HomeScreenUiState
    data class Success(val feed: Feed) : HomeScreenUiState
    data class Error(val message: String) : HomeScreenUiState
}
