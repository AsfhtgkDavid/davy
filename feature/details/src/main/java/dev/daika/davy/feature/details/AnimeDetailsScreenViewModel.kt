package dev.daika.davy.feature.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data class AnimeDetailsScreenDestination(
    val animeId: Int
)

@HiltViewModel
class AnimeDetailsScreenViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
) : ViewModel() {
    private val animeId: Int = checkNotNull(savedStateHandle["animeId"])

    private var _uiState =
        MutableStateFlow<AnimeDetailsScreenUiState>(AnimeDetailsScreenUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        getAnimeDetails()
    }

    fun getAnimeDetails() {
        _uiState.value = AnimeDetailsScreenUiState.Loading
        viewModelScope.launch {
            try {
                val animeDetails = getAnimeDetailsUseCase(animeId, true)
                _uiState.value = AnimeDetailsScreenUiState.Success(animeDetails)
            } catch (e: Exception) {
                _uiState.value = AnimeDetailsScreenUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}

sealed interface AnimeDetailsScreenUiState {
    object Loading : AnimeDetailsScreenUiState
    data class Success(val anime: Anime) : AnimeDetailsScreenUiState
    data class Error(val message: String) : AnimeDetailsScreenUiState
}
