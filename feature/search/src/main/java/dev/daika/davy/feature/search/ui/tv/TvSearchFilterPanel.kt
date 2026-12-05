package dev.daika.davy.feature.search.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.ALL_YEARS
import dev.daika.davy.core.domain.model.AnimeFilterState
import dev.daika.davy.core.domain.model.AnimeSort
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AnimeType
import dev.daika.davy.core.domain.model.FilterOption
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.util.formatSelectionHint
import dev.daika.davy.core.ui.util.getDisplayTitle

@Composable
fun AnimeFilterPanel(
    filterState: AnimeFilterState,
    genreOptions: List<FilterOption>,
    onFilterStateChange: (AnimeFilterState) -> Unit
) {
    var showFilter by remember { mutableStateOf(false) }
    var activePopup by remember { mutableStateOf<ActiveFilterPopup?>(null) }
    val focusRequester = remember { FocusRequester() }

    val typeOptions = AnimeType.entries.map { FilterOption(it.apiValue, it.getDisplayTitle()) }
    val statusOptions = AnimeStatus.entries.map { FilterOption(it.apiValue, it.getDisplayTitle()) }
    val sortOptions =
        AnimeSort.entries.map { FilterOption(it.apiValue ?: "none", it.getDisplayTitle()) }
    val yearOptions = listOf(FilterOption("none", stringResource(R.string.filter_year_any))) +
            ALL_YEARS.map { FilterOption(it.toString(), it.toString()) }

    Surface(
        onClick = { showFilter = true },
        shape = ClickableSurfaceDefaults.shape(MaterialTheme.shapes.medium),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (filterState.hasActiveFilters()) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            focusedContainerColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.baseline_filter_alt_24),
                contentDescription = stringResource(R.string.cd_filters),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.filter_title),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }

    if (showFilter) {
        LaunchedEffect(Unit) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
        Popup(
            alignment = Alignment.CenterEnd,
            onDismissRequest = { showFilter = false },
            properties = PopupProperties(focusable = true)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showFilter = false }
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(360.dp)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showFilter = false },
                            modifier = Modifier.focusRequester(focusRequester)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.baseline_filter_alt_24),
                                contentDescription = stringResource(R.string.cd_collapse_filters),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.filter_title_uppercase),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (filterState.hasActiveFilters()) {
                            IconButton(
                                onClick = { onFilterStateChange(AnimeFilterState()) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.filter_reset_all),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(40.dp))
                        }
                    }

                    FilterSection(
                        title = stringResource(R.string.filter_include_genres),
                        hint = formatSelectionHint(
                            selectedTitles = genreOptions
                                .filter { it.id in filterState.selectedGenres }
                                .map { it.title },
                            defaultHint = stringResource(R.string.filter_hint_include_genres)
                        ),
                        icon = { FilterIcon(Icons.Default.Add) },
                        onClick = { activePopup = ActiveFilterPopup.INCLUDE_GENRES }
                    )
                    FilterSection(
                        title = stringResource(R.string.filter_exclude_genres),
                        hint = formatSelectionHint(
                            selectedTitles = genreOptions
                                .filter { it.id in filterState.excludedGenres }
                                .map { it.title },
                            defaultHint = stringResource(R.string.filter_hint_exclude_genres)
                        ),
                        icon = { FilterIcon(Icons.Default.Add) },
                        onClick = { activePopup = ActiveFilterPopup.EXCLUDE_GENRES }
                    )
                    FilterSection(
                        title = stringResource(R.string.filter_anime_type),
                        hint = formatSelectionHint(
                            selectedTitles = filterState.selectedTypes.map { it.getDisplayTitle() },
                            defaultHint = stringResource(R.string.filter_hint_anime_type)
                        ),
                        icon = { FilterIcon(Icons.Default.Add) },
                        onClick = { activePopup = ActiveFilterPopup.TYPE }
                    )
                    FilterSection(
                        title = stringResource(R.string.filter_anime_status),
                        hint = formatSelectionHint(
                            selectedTitles = filterState.selectedStatuses.map { it.getDisplayTitle() },
                            defaultHint = stringResource(R.string.filter_hint_anime_status)
                        ),
                        icon = { FilterIcon(Icons.Default.Add) },
                        onClick = { activePopup = ActiveFilterPopup.STATUS }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.filter_year),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterInputField(
                                hint = filterState.yearFrom?.let {
                                    stringResource(R.string.filter_year_from_value, it)
                                } ?: stringResource(R.string.filter_year_from),
                                modifier = Modifier.weight(1f),
                                onClick = { activePopup = ActiveFilterPopup.YEAR_FROM }
                            )
                            FilterInputField(
                                hint = filterState.yearTo?.let {
                                    stringResource(R.string.filter_year_to_value, it)
                                } ?: stringResource(R.string.filter_year_to),
                                modifier = Modifier.weight(1f),
                                onClick = { activePopup = ActiveFilterPopup.YEAR_TO }
                            )
                        }
                    }

                    FilterSection(
                        title = stringResource(R.string.filter_sort_by),
                        hint = filterState.selectedSort.getDisplayTitle(),
                        icon = { FilterIcon(painterResource(R.drawable.outline_sort_24)) },
                        onClick = { activePopup = ActiveFilterPopup.SORT }
                    )
                }
            }
        }

        activePopup?.let { popupType ->
            when (popupType) {
                ActiveFilterPopup.INCLUDE_GENRES -> {
                    FilterSelectionPopup(
                        title = stringResource(R.string.filter_include_genres),
                        items = genreOptions,
                        selectedIds = filterState.selectedGenres,
                        isMultipleChoice = true,
                        onApply = { selected ->
                            onFilterStateChange(
                                filterState.copy(
                                    selectedGenres = selected,
                                    excludedGenres = filterState.excludedGenres - selected
                                )
                            )
                        },
                        onDismiss = { activePopup = null }
                    )
                }

                ActiveFilterPopup.EXCLUDE_GENRES -> {
                    FilterSelectionPopup(
                        title = stringResource(R.string.filter_exclude_genres),
                        items = genreOptions,
                        selectedIds = filterState.excludedGenres,
                        isMultipleChoice = true,
                        onApply = { excluded ->
                            onFilterStateChange(
                                filterState.copy(
                                    excludedGenres = excluded,
                                    selectedGenres = filterState.selectedGenres - excluded
                                )
                            )
                        },
                        onDismiss = { activePopup = null }
                    )
                }

                ActiveFilterPopup.TYPE -> {
                    FilterSelectionPopup(
                        title = stringResource(R.string.filter_anime_type),
                        items = typeOptions,
                        selectedIds = filterState.selectedTypes.mapTo(mutableSetOf()) { it.apiValue },
                        isMultipleChoice = true,
                        onApply = { ids ->
                            val types =
                                ids.mapNotNullTo(mutableSetOf()) { AnimeType.byApiValue[it] }
                            onFilterStateChange(filterState.copy(selectedTypes = types))
                        },
                        onDismiss = { activePopup = null }
                    )
                }

                ActiveFilterPopup.STATUS -> {
                    FilterSelectionPopup(
                        title = stringResource(R.string.filter_anime_status),
                        items = statusOptions,
                        selectedIds = filterState.selectedStatuses.mapTo(mutableSetOf()) { it.apiValue },
                        isMultipleChoice = true,
                        onApply = { ids ->
                            val statuses =
                                ids.mapNotNullTo(mutableSetOf()) { AnimeStatus.byApiValue[it] }
                            onFilterStateChange(filterState.copy(selectedStatuses = statuses))
                        },
                        onDismiss = { activePopup = null }
                    )
                }

                ActiveFilterPopup.YEAR_FROM -> {
                    FilterSelectionPopup(
                        title = stringResource(R.string.filter_year_from_title),
                        items = yearOptions,
                        selectedIds = filterState.yearFrom?.let { setOf(it.toString()) }
                            ?: setOf("none"),
                        isMultipleChoice = false,
                        onApply = { selected ->
                            val year =
                                selected.firstOrNull()?.takeIf { it != "none" }?.toIntOrNull()
                            onFilterStateChange(
                                filterState.copy(
                                    yearFrom = year,
                                    yearTo = filterState.yearTo?.takeIf { year == null || it >= year }
                                )
                            )
                        },
                        onDismiss = { activePopup = null }
                    )
                }

                ActiveFilterPopup.YEAR_TO -> {
                    FilterSelectionPopup(
                        title = stringResource(R.string.filter_year_to_title),
                        items = yearOptions,
                        selectedIds = filterState.yearTo?.let { setOf(it.toString()) }
                            ?: setOf("none"),
                        isMultipleChoice = false,
                        onApply = { selected ->
                            val year =
                                selected.firstOrNull()?.takeIf { it != "none" }?.toIntOrNull()
                            onFilterStateChange(
                                filterState.copy(
                                    yearTo = year,
                                    yearFrom = filterState.yearFrom?.takeIf { year == null || it <= year }
                                )
                            )
                        },
                        onDismiss = { activePopup = null }
                    )
                }

                ActiveFilterPopup.SORT -> {
                    FilterSelectionPopup(
                        title = stringResource(R.string.filter_sort_by),
                        items = sortOptions,
                        selectedIds = setOf(filterState.selectedSort.apiValue ?: "none"),
                        isMultipleChoice = false,
                        onApply = { selected ->
                            val sort = AnimeSort.byApiValue[selected.firstOrNull() ?: "none"]
                                ?: AnimeSort.RELEVANCE
                            onFilterStateChange(filterState.copy(selectedSort = sort))
                        },
                        onDismiss = { activePopup = null }
                    )
                }
            }
        }
    }
}