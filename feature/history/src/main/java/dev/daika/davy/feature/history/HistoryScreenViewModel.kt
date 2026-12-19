package dev.daika.davy.feature.history

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.ObserveHistoryUseCase
import dev.daika.davy.core.domain.usecase.RefreshWatchHistoryItemUseCase
import dev.daika.davy.core.domain.usecase.RemoveHistoryItemUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
object HistoryScreenDestination

@HiltViewModel
class HistoryScreenViewModel @Inject constructor(
    observeHistoryUseCase: ObserveHistoryUseCase,
    private val removeHistoryItemUseCase: RemoveHistoryItemUseCase,
    private val refreshWatchHistoryItemUseCase: RefreshWatchHistoryItemUseCase
) :
    ViewModel() {
    val history = observeHistoryUseCase().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    fun removeItem(animeId: Int) {
        viewModelScope.launch {
            removeHistoryItemUseCase(animeId)
        }
    }

    fun refreshHistoryItem(item: WatchHistoryItem) {
        viewModelScope.launch {
            refreshWatchHistoryItemUseCase(item).onFailure {
                Log.e("HistoryScreenViewModel", "Error refreshing history item: ${it.message}", it)
            }
        }
    }
}
