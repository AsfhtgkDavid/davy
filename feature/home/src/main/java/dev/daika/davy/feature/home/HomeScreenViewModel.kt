package dev.daika.davy.feature.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.Feed
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.repository.OnboardingPreferencesRepository
import dev.daika.davy.core.domain.usecase.GetFeedUseCase
import dev.daika.davy.core.domain.usecase.ObserveHistoryUseCase
import dev.daika.davy.core.domain.usecase.RefreshWatchHistoryItemUseCase
import dev.daika.davy.core.domain.usecase.RemoveHistoryItemUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    private val refreshWatchHistoryItemUseCase: RefreshWatchHistoryItemUseCase,
    private val removeHistoryItemUseCase: RemoveHistoryItemUseCase,
    observeHistoryUseCase: ObserveHistoryUseCase,
    private val onboardingPreferencesRepository: OnboardingPreferencesRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<HomeScreenUiState>(HomeScreenUiState.Loading)
    val uiState = _uiState.asStateFlow()
    val history = observeHistoryUseCase().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val suppressSupportWelcomeForSession = MutableStateFlow(false)

    val shouldShowSupportWelcomeDialog: StateFlow<Boolean> = combine(
        onboardingPreferencesRepository.hasSeenSupportDialog,
        suppressSupportWelcomeForSession,
    ) { hasSeen, suppressed ->
        !hasSeen && !suppressed
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        !onboardingPreferencesRepository.hasSeenSupportDialog.value,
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
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                _uiState.value = HomeScreenUiState.Error(e.message ?: "Unknown error")
                Log.e("HomeScreenViewModel", "Error loading feed: ${e.message}", e)
            }
        }
    }

    fun refreshHistoryItem(item: WatchHistoryItem) {
        viewModelScope.launch {
            refreshWatchHistoryItemUseCase(item).onFailure {
                Log.e("HomeScreenViewModel", "Error refreshing history item: ${it.message}", it)
            }
        }
    }

    fun removeHistoryItem(animeId: Int) {
        viewModelScope.launch {
            removeHistoryItemUseCase(animeId)
        }
    }

    fun suppressSupportWelcomeDialog() {
        suppressSupportWelcomeForSession.value = true
    }

    fun dismissSupportWelcomeDialog() {
        onboardingPreferencesRepository.markSupportDialogSeen()
    }
}

sealed interface HomeScreenUiState {
    object Loading : HomeScreenUiState
    data class Success(val feed: Feed) : HomeScreenUiState
    data class Error(val message: String) : HomeScreenUiState
}
