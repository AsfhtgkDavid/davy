package dev.daika.davy.feature.search

import androidx.paging.PagingData
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeFilterState
import dev.daika.davy.core.domain.model.FilterOption
import dev.daika.davy.core.domain.usecase.GetAnimeGenresUseCase
import dev.daika.davy.core.domain.usecase.SearchAnimeUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val searchAnimeUseCase: SearchAnimeUseCase = mockk()
    private val getAnimeGenresUseCase: GetAnimeGenresUseCase = mockk()

    @Before
    fun setup() {
        every { searchAnimeUseCase(any(), any()) } returns flowOf(PagingData.empty<Anime>())
    }

    @Test
    fun `init loads genres and populates genreOptions`() = runTest {
        val genres = listOf(
            FilterOption(id = "action", title = "Action"),
            FilterOption(id = "comedy", title = "Comedy")
        )
        coEvery { getAnimeGenresUseCase() } returns genres

        val viewModel = SearchScreenViewModel(
            searchAnimeUseCase = searchAnimeUseCase,
            getAnimeGenresUseCase = getAnimeGenresUseCase
        )

        val expectedOptions = listOf(
            FilterOption(id = "action", title = "Action"),
            FilterOption(id = "comedy", title = "Comedy")
        )
        assertEquals(expectedOptions, viewModel.genreOptions.value)
    }

    @Test
    fun `updateSearchQuery updates searchQuery state`() = runTest {
        coEvery { getAnimeGenresUseCase() } returns emptyList()

        val viewModel = SearchScreenViewModel(
            searchAnimeUseCase = searchAnimeUseCase,
            getAnimeGenresUseCase = getAnimeGenresUseCase
        )

        assertEquals("", viewModel.searchQuery.value)

        viewModel.updateSearchQuery("Solo Leveling")
        assertEquals("Solo Leveling", viewModel.searchQuery.value)
    }

    @Test
    fun `updateFilterState updates filterState`() = runTest {
        coEvery { getAnimeGenresUseCase() } returns emptyList()

        val viewModel = SearchScreenViewModel(
            searchAnimeUseCase = searchAnimeUseCase,
            getAnimeGenresUseCase = getAnimeGenresUseCase
        )

        val newFilter = AnimeFilterState(
            selectedGenres = setOf("fantasy"),
            yearFrom = 2024
        )
        viewModel.updateFilterState(newFilter)

        assertEquals(newFilter, viewModel.filterState.value)
    }
}
