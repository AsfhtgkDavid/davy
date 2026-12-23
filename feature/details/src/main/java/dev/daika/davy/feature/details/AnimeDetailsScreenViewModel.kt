package dev.daika.davy.feature.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.CreateBookmarkCategoryUseCase
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.ObserveAnimeHistoryUseCase
import dev.daika.davy.core.domain.usecase.ObserveAnimeNotificationEnabledUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarkCategoriesUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.RemoveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.RemoveHistoryItemUseCase
import dev.daika.davy.core.domain.usecase.SaveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.SetAnimeNotificationEnabledUseCase
import dev.daika.davy.core.domain.usecase.SyncBookmarkMetadataUseCase
import kotlinx.coroutines.async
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

class DetailsNotificationUseCases @Inject constructor(
    val observeEnabled: ObserveAnimeNotificationEnabledUseCase,
    val setEnabled: SetAnimeNotificationEnabledUseCase,
)

class DetailsBookmarkUseCases @Inject constructor(
    val observeBookmark: ObserveBookmarkUseCase,
    val observeCategories: ObserveBookmarkCategoriesUseCase,
    val saveBookmark: SaveBookmarkUseCase,
    val removeBookmark: RemoveBookmarkUseCase,
    val createCategory: CreateBookmarkCategoryUseCase,
    val syncMetadata: SyncBookmarkMetadataUseCase,
)

@HiltViewModel
class AnimeDetailsScreenViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeAnimeHistoryUseCase: ObserveAnimeHistoryUseCase,
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val removeHistoryItemUseCase: RemoveHistoryItemUseCase,
    private val notificationUseCases: DetailsNotificationUseCases,
    private val bookmarkUseCases: DetailsBookmarkUseCases,
) : ViewModel() {
    private val animeId: Int = checkNotNull(savedStateHandle["animeId"])

    private var _uiState =
        MutableStateFlow<AnimeDetailsScreenUiState>(AnimeDetailsScreenUiState.Loading)
    val uiState = combine(
        _uiState,
        observeAnimeHistoryUseCase(animeId),
        notificationUseCases.observeEnabled(animeId),
        bookmarkUseCases.observeBookmark(animeId),
        bookmarkUseCases.observeCategories(),
    ) { state, history, isNotificationEnabled, bookmark, categories ->
        if (state is AnimeDetailsScreenUiState.Success) {
            state.copy(
                history = history,
                isNotificationEnabled = isNotificationEnabled,
                bookmark = bookmark,
                bookmarkCategories = categories,
            )
        } else {
            state
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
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
                bookmarkUseCases.syncMetadata(animeDetails)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                _uiState.value = AnimeDetailsScreenUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun removeHistoryItem() {
        viewModelScope.launch {
            val success = _uiState.value as? AnimeDetailsScreenUiState.Success ?: return@launch
            removeHistoryItemUseCase(success.anime.id)
        }
    }

    fun toggleAnimeNotification() {
        val current = uiState.value as? AnimeDetailsScreenUiState.Success ?: return
        notificationUseCases.setEnabled(
            animeId = current.anime.id,
            enabled = !current.isNotificationEnabled
        )
    }

    fun saveBookmark(categoryIds: Set<Long>) {
        val current = _uiState.value as? AnimeDetailsScreenUiState.Success ?: return
        viewModelScope.launch {
            bookmarkUseCases.saveBookmark(current.anime, categoryIds)
        }
    }

    fun removeBookmark() {
        val current = _uiState.value as? AnimeDetailsScreenUiState.Success ?: return
        viewModelScope.launch {
            bookmarkUseCases.removeBookmark(current.anime.id)
        }
    }

    suspend fun createBookmarkCategory(name: String): CategoryMutationResult =
        viewModelScope.async { bookmarkUseCases.createCategory(name) }.await()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

sealed interface AnimeDetailsScreenUiState {
    object Loading : AnimeDetailsScreenUiState
    data class Success(
        val anime: Anime,
        val history: WatchHistoryItem? = null,
        val isNotificationEnabled: Boolean = true,
        val bookmark: Bookmark? = null,
        val bookmarkCategories: List<BookmarkCategory> = emptyList(),
    ) : AnimeDetailsScreenUiState {
        val isBookmarked: Boolean
            get() = bookmark != null
    }

    data class Error(val message: String) : AnimeDetailsScreenUiState
}
