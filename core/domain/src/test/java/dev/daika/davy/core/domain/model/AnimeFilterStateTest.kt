package dev.daika.davy.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimeFilterStateTest {

    @Test
    fun `default state has no active filters`() {
        val state = AnimeFilterState()
        assertFalse(state.hasActiveFilters())
        assertEquals(0, state.activeFiltersCount())
    }

    @Test
    fun `selectedSort RELEVANCE does not count as active filter`() {
        val state = AnimeFilterState(selectedSort = AnimeSort.RELEVANCE)
        assertFalse(state.hasActiveFilters())
        assertEquals(0, state.activeFiltersCount())
    }

    @Test
    fun `selectedSort with non-default sort option counts as active filter`() {
        val state = AnimeFilterState(selectedSort = AnimeSort.RATING)
        assertTrue(state.hasActiveFilters())
        assertEquals(1, state.activeFiltersCount())
    }

    @Test
    fun `selectedGenres counts as active filter`() {
        val state = AnimeFilterState(selectedGenres = setOf("action", "drama"))
        assertTrue(state.hasActiveFilters())
        assertEquals(2, state.activeFiltersCount())
    }

    @Test
    fun `excludedGenres counts as active filter`() {
        val state = AnimeFilterState(excludedGenres = setOf("horror"))
        assertTrue(state.hasActiveFilters())
        assertEquals(1, state.activeFiltersCount())
    }

    @Test
    fun `selectedTypes counts as active filter`() {
        val state = AnimeFilterState(selectedTypes = setOf(AnimeType.TV))
        assertTrue(state.hasActiveFilters())
        assertEquals(1, state.activeFiltersCount())
    }

    @Test
    fun `selectedStatuses counts as active filter`() {
        val state = AnimeFilterState(selectedStatuses = setOf(AnimeStatus.ONGOING))
        assertTrue(state.hasActiveFilters())
        assertEquals(1, state.activeFiltersCount())
    }

    @Test
    fun `yearFrom counts as active filter`() {
        val state = AnimeFilterState(yearFrom = 2020)
        assertTrue(state.hasActiveFilters())
        assertEquals(1, state.activeFiltersCount())
    }

    @Test
    fun `yearTo counts as active filter`() {
        val state = AnimeFilterState(yearTo = 2024)
        assertTrue(state.hasActiveFilters())
        assertEquals(1, state.activeFiltersCount())
    }

    @Test
    fun `yearFrom and yearTo together count as a single year range filter`() {
        val state = AnimeFilterState(yearFrom = 2020, yearTo = 2024)
        assertTrue(state.hasActiveFilters())
        assertEquals(1, state.activeFiltersCount())
    }

    @Test
    fun `activeFiltersCount sums all active filter categories`() {
        val state = AnimeFilterState(
            selectedGenres = setOf("action", "fantasy"),
            excludedGenres = setOf("horror"),
            selectedTypes = setOf(AnimeType.TV, AnimeType.MOVIE),
            selectedStatuses = setOf(AnimeStatus.ONGOING),
            yearFrom = 2020,
            yearTo = 2024,
            selectedSort = AnimeSort.RATING
        )
        assertEquals(8, state.activeFiltersCount())
    }
}
