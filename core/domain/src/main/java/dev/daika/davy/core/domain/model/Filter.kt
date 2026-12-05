package dev.daika.davy.core.domain.model

import java.util.Calendar

data class FilterOption(
    val id: String,
    val title: String
)

enum class AnimeType(val apiValue: String) {
    TV("tv"),
    MOVIE("movie"),
    OVA("ova"),
    ONA("ona"),
    SPECIAL("special"),
    SHORT_FILM("shortfilm"),
    SHORT_TV("shorttv");

    companion object {
        val byApiValue = entries.associateBy(AnimeType::apiValue)
    }
}

enum class AnimeSort(val apiValue: String?) {
    RELEVANCE(null),
    RATING("rating"),
    RATING_COUNT("rating_counters"),
    VIEWS("views"),
    YEAR("year"),
    TITLE("title"),
    TOP("top");

    companion object {
        val byApiValue = entries.associateBy { it.apiValue ?: "none" }
    }
}

data class AnimeFilterState(
    val selectedGenres: Set<String> = emptySet(),
    val excludedGenres: Set<String> = emptySet(),
    val selectedTypes: Set<AnimeType> = emptySet(),
    val selectedStatuses: Set<AnimeStatus> = emptySet(),
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val selectedSort: AnimeSort = AnimeSort.RELEVANCE
) {
    fun hasActiveFilters(): Boolean = activeFiltersCount() > 0

    fun activeFiltersCount(): Int {
        var count = 0
        count += selectedGenres.size
        count += excludedGenres.size
        count += selectedTypes.size
        count += selectedStatuses.size
        if (yearFrom != null || yearTo != null) count++
        if (selectedSort != AnimeSort.RELEVANCE) count++
        return count
    }
}

val ALL_YEARS: List<Int> by lazy {
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    (currentYear downTo 1980).toList()
}

val ALL_GENRES = emptyList<FilterOption>()

val ALL_TYPES = listOf(
    FilterOption("tv", "TV Series"),
    FilterOption("movie", "Movie"),
    FilterOption("ova", "OVA"),
    FilterOption("ona", "ONA"),
    FilterOption("special", "Special"),
    FilterOption("shortfilm", "Short Film"),
    FilterOption("shorttv", "Short TV")
)

val ALL_STATUSES = listOf(
    FilterOption("released", "Released"),
    FilterOption("ongoing", "Ongoing"),
    FilterOption("announcement", "Announcement")
)

val ALL_SORT_OPTIONS = listOf(
    FilterOption("none", "Relevance"),
    FilterOption("rating", "Rating"),
    FilterOption("rating_counters", "Rating Count"),
    FilterOption("views", "Views"),
    FilterOption("year", "Year"),
    FilterOption("title", "Title"),
    FilterOption("top", "Top")
)

fun String.isValidSearchQuery(): Boolean = isNotBlank() && length >= 2