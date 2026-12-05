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
import dev.daika.davy.core.domain.model.isValidSearchQuery
import dev.daika.davy.core.domain.usecase.YummyGetAnimeGenres
import dev.daika.davy.core.domain.usecase.YummySearchAnime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

@Serializable
object SearchScreenDestination

@HiltViewModel
class SearchScreenViewModel @Inject constructor(
    private val yummySearchAnime: YummySearchAnime,
    private val yummyGetAnimeGenres: YummyGetAnimeGenres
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
                if (!query.isValidSearchQuery() && !filter.hasActiveFilters()) {
                    flowOf(PagingData.empty())
                } else {
                    yummySearchAnime(query, filter)
                }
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
                _genreOptions.value = yummyGetAnimeGenres().map { genre ->
                    FilterOption(id = genre.id, title = genre.title)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SearchScreenViewModel", "Failed to load genres", e)
            }
        }
    }

    companion object {
        private const val MIN_QUERY_LENGTH = 2
    }
}