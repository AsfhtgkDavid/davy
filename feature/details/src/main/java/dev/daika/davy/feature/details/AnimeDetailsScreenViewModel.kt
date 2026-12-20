package dev.daika.davy.feature.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.ObserveAnimeHistoryUseCase
import dev.daika.davy.core.domain.usecase.ObserveAnimeNotificationEnabledUseCase
import dev.daika.davy.core.domain.usecase.RemoveHistoryItemUseCase
import dev.daika.davy.core.domain.usecase.SetAnimeNotificationEnabledUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@Serializable
data class AnimeDetailsScreenDestination(
    val animeId: Int
)

@HiltViewModel
class AnimeDetailsScreenViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeAnimeHistoryUseCase: ObserveAnimeHistoryUseCase,
    observeAnimeNotificationEnabledUseCase: ObserveAnimeNotificationEnabledUseCase,
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val removeHistoryItemUseCase: RemoveHistoryItemUseCase,
    private val setAnimeNotificationEnabledUseCase: SetAnimeNotificationEnabledUseCase,
) : ViewModel() {
    private val animeId: Int = checkNotNull(savedStateHandle["animeId"])

    private var _uiState =
        MutableStateFlow<AnimeDetailsScreenUiState>(AnimeDetailsScreenUiState.Loading)
    val uiState = combine(
        _uiState,
        observeAnimeHistoryUseCase(animeId),
        observeAnimeNotificationEnabledUseCase(animeId)
    ) { state, history, isNotificationEnabled ->
        if (state is AnimeDetailsScreenUiState.Success) {
            state.copy(
                history = history,
                isNotificationEnabled = isNotificationEnabled
            )
        } else {
            state
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnimeDetailsScreenUiState.Loading
    )

    init {
        getAnimeDetails()
    }

    fun getAnimeDetails() {
        _uiState.value = AnimeDetailsScreenUiState.Loading
        viewModelScope.launch {
            try {
                val animeDetails = getAnimeDetailsUseCase(animeId, true)
                _uiState.value = AnimeDetailsScreenUiState.Success(animeDetails)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                _uiState.value = AnimeDetailsScreenUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun removeHistoryItem() {
        viewModelScope.launch {
            if (_uiState.value is AnimeDetailsScreenUiState.Success) {
                val anime = (_uiState.value as AnimeDetailsScreenUiState.Success).anime
                removeHistoryItemUseCase(anime.id)
            }
        }
    }

    fun toggleAnimeNotification() {
        val current = uiState.value as? AnimeDetailsScreenUiState.Success ?: return
        setAnimeNotificationEnabledUseCase(
            animeId = current.anime.id,
            enabled = !current.isNotificationEnabled
        )
    }
}

sealed interface AnimeDetailsScreenUiState {
    object Loading : AnimeDetailsScreenUiState
    data class Success(
        val anime: Anime,
        val history: WatchHistoryItem? = null,
        val isNotificationEnabled: Boolean = true,
    ) : AnimeDetailsScreenUiState

    data class Error(val message: String) : AnimeDetailsScreenUiState
}
