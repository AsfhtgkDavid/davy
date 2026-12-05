package dev.daika.davy.core.domain.usecase

import androidx.paging.PagingData
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeFilterState
import dev.daika.davy.core.domain.repository.AnimeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class SearchAnimeUseCase @Inject constructor(
    private val repository: AnimeRepository
) {
    operator fun invoke(query: String, filter: AnimeFilterState): Flow<PagingData<Anime>> {
        if (!filter.isSearchAllowed(query)) {
            return flowOf(PagingData.empty())
        }
        return repository.searchAnime(query, filter)
    }
}
