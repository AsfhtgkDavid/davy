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
import kotlin.coroutines.cancellation.CancellationException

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
        val item = history.value.find { it.animeId == animeId } ?: return
        val now = System.currentTimeMillis()
        val nowSec = now / 1000
        val nextEpisodePassed = item.nextEpisodeAtSec != null && item.nextEpisodeAtSec!! <= nowSec
        val waitingForUpload = item.availableEpisodes < item.airedEpisodes

        if (now - item.updatedAt < 600_000L || (!nextEpisodePassed && !waitingForUpload)) return

        viewModelScope.launch {
            try {
                val updatedItem = if (nextEpisodePassed) {
                    val anime = getAnimeDetailsUseCase(animeId, needVideos = true)
                    item.copy(
                        status = anime.status,
                        totalEpisodes = anime.totalEpisodes,
                        airedEpisodes = anime.airedEpisodes,
                        nextEpisodeAtSec = anime.nextEpisodeDate,
                        availableEpisodes = anime.translations.asSequence()
                            .flatMap { it.availablePlayers }.flatMap { it.episodes }
                            .mapNotNull { it.title.toIntOrNull() }.maxOrNull()
                            ?: item.availableEpisodes,
                        updatedAt = now
                    )
                } else {
                    val translations = getAnimeVideosUseCase(animeId)
                    item.copy(
                        availableEpisodes = translations.asSequence()
                            .flatMap { it.availablePlayers }.flatMap { it.episodes }
                            .mapNotNull { it.title.toIntOrNull() }.maxOrNull()
                            ?: item.availableEpisodes,
                        updatedAt = now
                    )
                }
                saveAnimeHistoryUseCase(updatedItem)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HomeScreenViewModel", "Failed to refresh history item $animeId", e)
            }
        }
    }
}

sealed interface HomeScreenUiState {
    object Loading : HomeScreenUiState
    data class Success(val feed: Feed) : HomeScreenUiState
    data class Error(val message: String) : HomeScreenUiState
}
