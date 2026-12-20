package dev.daika.davy.feature.search

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.ALL_GENRES
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeFilterState
import dev.daika.davy.core.domain.model.FilterOption
import dev.daika.davy.core.domain.usecase.GetAnimeGenresUseCase
import dev.daika.davy.core.domain.usecase.SearchAnimeUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

@Serializable
object SearchScreenDestination

@HiltViewModel
class SearchScreenViewModel @Inject constructor(
    private val searchAnimeUseCase: SearchAnimeUseCase,
    private val getAnimeGenresUseCase: GetAnimeGenresUseCase
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()
    private val _genreOptions = MutableStateFlow(ALL_GENRES)
    val genreOptions = _genreOptions.asStateFlow()
    private val _filterState = MutableStateFlow(AnimeFilterState())
    val filterState = _filterState.asStateFlow()

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val pagedItems: Flow<PagingData<Anime>> =
        combine(
            searchQuery
                .debounce(300L.milliseconds)
                .distinctUntilChanged(),
            filterState
        ) { query, filter -> query to filter }
            .flatMapLatest { (query, filter) ->
                searchAnimeUseCase(query, filter)
            }
            .cachedIn(viewModelScope)

    init {
        loadGenres()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateFilterState(filterState: AnimeFilterState) {
        _filterState.value = filterState
    }

    private fun loadGenres() {
        viewModelScope.launch {
            try {
                _genreOptions.value = getAnimeGenresUseCase().map { genre ->
                    FilterOption(id = genre.id, title = genre.title)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Log.e("SearchScreenViewModel", "Failed to load genres", e)
            }
        }
    }
}
