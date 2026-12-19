package dev.daika.davy.feature.search.ui.mobile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.domain.model.ALL_YEARS
import dev.daika.davy.core.domain.model.AnimeFilterState
import dev.daika.davy.core.domain.model.AnimeSort
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AnimeType
import dev.daika.davy.core.domain.model.FilterOption
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.util.getDisplayTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileFilterBottomSheet(
    filterState: AnimeFilterState,
    genreOptions: List<FilterOption>,
    onFilterChange: (AnimeFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    var tempState by remember { mutableStateOf(filterState) }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.filter_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                if (tempState.hasActiveFilters()) {
                    Text(
                        text = stringResource(R.string.filter_reset_all),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .clickable { tempState = AnimeFilterState() }
                            .padding(4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.filter_sort_by),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimeSort.entries.forEach { sort ->
                    FilterChip(
                        selected = tempState.selectedSort == sort,
                        onClick = { tempState = tempState.copy(selectedSort = sort) },
                        label = { Text(sort.getDisplayTitle()) },
                        colors = chipColors
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.filter_anime_status),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimeStatus.entries.forEach { status ->
                    val isSelected = status in tempState.selectedStatuses
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val updated = if (isSelected) {
                                tempState.selectedStatuses - status
                            } else {
                                tempState.selectedStatuses + status
                            }
                            tempState = tempState.copy(selectedStatuses = updated)
                        },
                        label = { Text(status.getDisplayTitle()) },
                        colors = chipColors
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.filter_anime_type),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimeType.entries.forEach { type ->
                    val isSelected = type in tempState.selectedTypes
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val updated = if (isSelected) {
                                tempState.selectedTypes - type
                            } else {
                                tempState.selectedTypes + type
                            }
                            tempState = tempState.copy(selectedTypes = updated)
                        },
                        label = { Text(type.getDisplayTitle()) },
                        colors = chipColors
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.filter_year),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                YearDropdownField(
                    label = tempState.yearFrom?.let {
                        stringResource(
                            R.string.filter_year_from_value,
                            it
                        )
                    }
                        ?: stringResource(R.string.filter_year_from),
                    onYearSelected = { year ->
                        tempState = tempState.copy(
                            yearFrom = year,
                            yearTo = tempState.yearTo?.takeIf { year == null || it >= year }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                YearDropdownField(
                    label = tempState.yearTo?.let {
                        stringResource(
                            R.string.filter_year_to_value,
                            it
                        )
                    }
                        ?: stringResource(R.string.filter_year_to),
                    onYearSelected = { year ->
                        tempState = tempState.copy(
                            yearTo = year,
                            yearFrom = tempState.yearFrom?.takeIf { year == null || it <= year }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (genreOptions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.filter_include_genres),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    genreOptions.forEach { genre ->
                        val isSelected = genre.id in tempState.selectedGenres
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                tempState = if (isSelected) {
                                    tempState.copy(selectedGenres = tempState.selectedGenres - genre.id)
                                } else {
                                    tempState.copy(
                                        selectedGenres = tempState.selectedGenres + genre.id,
                                        excludedGenres = tempState.excludedGenres - genre.id
                                    )
                                }
                            },
                            label = { Text(genre.title) },
                            colors = chipColors
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.filter_exclude_genres),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    genreOptions.forEach { genre ->
                        val isExcluded = genre.id in tempState.excludedGenres
                        FilterChip(
                            selected = isExcluded,
                            onClick = {
                                tempState = if (isExcluded) {
                                    tempState.copy(excludedGenres = tempState.excludedGenres - genre.id)
                                } else {
                                    tempState.copy(
                                        excludedGenres = tempState.excludedGenres + genre.id,
                                        selectedGenres = tempState.selectedGenres - genre.id
                                    )
                                }
                            },
                            label = { Text(genre.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    onFilterChange(tempState)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.filter_apply_filters),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun YearDropdownField(
    label: String,
    onYearSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(text = label, maxLines = 1, modifier = Modifier.weight(1f))
            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 280.dp)
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.filter_year_any)) },
                onClick = {
                    onYearSelected(null)
                    expanded = false
                }
            )
            ALL_YEARS.forEach { year ->
                DropdownMenuItem(
                    text = { Text(year.toString()) },
                    onClick = {
                        onYearSelected(year)
                        expanded = false
                    }
                )
            }
        }
    }
}
