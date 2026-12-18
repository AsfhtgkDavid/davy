package dev.daika.davy.core.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.daika.davy.core.domain.model.AnimeSeason
import dev.daika.davy.core.domain.model.AnimeSort
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AnimeType
import dev.daika.davy.core.domain.model.Feed
import dev.daika.davy.core.ui.R

@Composable
fun AnimeType.getDisplayTitle(): String = when (this) {
    AnimeType.TV -> stringResource(R.string.type_tv)
    AnimeType.MOVIE -> stringResource(R.string.type_movie)
    AnimeType.OVA -> stringResource(R.string.type_ova)
    AnimeType.ONA -> stringResource(R.string.type_ona)
    AnimeType.SPECIAL -> stringResource(R.string.type_special)
    AnimeType.SHORT_FILM -> stringResource(R.string.type_shortfilm)
    AnimeType.SHORT_TV -> stringResource(R.string.type_shorttv)
}

@Composable
fun AnimeStatus.getDisplayTitle(): String = when (this) {
    AnimeStatus.RELEASED -> stringResource(R.string.status_released)
    AnimeStatus.ONGOING -> stringResource(R.string.status_ongoing)
    AnimeStatus.ANNOUNCE -> stringResource(R.string.status_announcement)
}

@Composable
fun AnimeSort.getDisplayTitle(): String = when (this) {
    AnimeSort.RELEVANCE -> stringResource(R.string.sort_relevance)
    AnimeSort.RATING -> stringResource(R.string.sort_rating)
    AnimeSort.RATING_COUNT -> stringResource(R.string.sort_rating_count)
    AnimeSort.VIEWS -> stringResource(R.string.sort_views)
    AnimeSort.YEAR -> stringResource(R.string.sort_year)
    AnimeSort.TITLE -> stringResource(R.string.sort_title)
    AnimeSort.TOP -> stringResource(R.string.sort_top)
}

@Composable
fun Feed.getDisplaySeasonTitle(): String {
    val seasonName = when (AnimeSeason.fromSeasonNumber(season)) {
        AnimeSeason.WINTER -> stringResource(R.string.season_winter)
        AnimeSeason.SPRING -> stringResource(R.string.season_spring)
        AnimeSeason.SUMMER -> stringResource(R.string.season_summer)
        AnimeSeason.AUTUMN -> stringResource(R.string.season_autumn)
    }
    return stringResource(R.string.feed_season_title, seasonName, year)
}

@Composable
fun formatSelectionHint(
    selectedTitles: List<String>,
    defaultHint: String
): String = when {
    selectedTitles.isEmpty() -> defaultHint
    selectedTitles.size == 1 -> selectedTitles.first()
    selectedTitles.size == 2 -> selectedTitles.joinToString(", ")
    else -> stringResource(
        R.string.filter_selection_hint_more,
        selectedTitles.take(2).joinToString(", "),
        selectedTitles.size - 2
    )
}
