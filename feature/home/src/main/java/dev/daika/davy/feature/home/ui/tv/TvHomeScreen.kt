package dev.daika.davy.feature.home.ui.tv

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.ErrorView
import dev.daika.davy.core.ui.component.LoadingIndicator
import dev.daika.davy.core.ui.component.TvAnimeItem
import dev.daika.davy.core.ui.component.TvAnimeRow
import dev.daika.davy.core.ui.component.TvRow
import dev.daika.davy.core.ui.util.getDisplaySeasonTitle
import dev.daika.davy.feature.home.HomeScreenUiState
import dev.daika.davy.feature.home.HomeScreenViewModel

@Composable
fun TvHomeScreen(
    onAnimeSelected: (Anime) -> Unit,
    onSearchClicked: () -> Unit,
    onSwitchModeClicked: () -> Unit = {},
    homeScreenViewModel: HomeScreenViewModel = hiltViewModel()
) {
    val state by homeScreenViewModel.uiState.collectAsState()
    val history by homeScreenViewModel.history.collectAsState()

    LazyColumn {
        item(contentType = "HeaderActions") {
            TvHomeHeader(
                onSearchClicked = onSearchClicked,
                onSwitchModeClicked = onSwitchModeClicked
            )
        }

        when (val currentState = state) {
            is HomeScreenUiState.Loading -> {
                item(contentType = "LoadingState") {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator()
                    }
                }
            }

            is HomeScreenUiState.Success -> {
                item(contentType = "AnimeRow") {
                    TvAnimeRow(
                        modifier = Modifier.padding(top = 8.dp),
                        animeList = currentState.feed.items,
                        title = currentState.feed.getDisplaySeasonTitle(),
                        onAnimeSelected = onAnimeSelected
                    )
                }

                if (history.isNotEmpty()) {
                    item(key = "HistoryRow", contentType = "HistoryRow") {
                        TvRow(
                            items = history,
                            key = { it.animeId },
                            title = stringResource(R.string.history_continue_watching),
                            contentType = "HistoryItem"
                        ) { index, item, itemModifier ->
                            LaunchedEffect(Unit) {
                                homeScreenViewModel.refreshHistoryItem(item.animeId)
                            }
                            val epText = buildString {
                                append(item.episodeNumber)
                                if (item.availableEpisodes != 0 && item.availableEpisodes != item.totalEpisodes) {
                                    append(" [${item.availableEpisodes}]")
                                }
                                if (item.totalEpisodes != 0 && item.totalEpisodes > 0) {
                                    append(" / ${item.totalEpisodes}")
                                } else {
                                    append(" / ?")
                                }
                            }
                            TvAnimeItem(
                                anime = item.toAnime(),
                                modifier = itemModifier,
                                index = index,
                                onAnimeSelected = onAnimeSelected
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 8.dp, bottom = 10.dp),
                                    colors = SurfaceDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(
                                            alpha = 0.7f
                                        ),
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = epText,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is HomeScreenUiState.Error -> {
                item(contentType = "ErrorState") {
                    ErrorView(
                        message = currentState.message,
                        onRetry = { homeScreenViewModel.loadFeed() }
                    )
                }
            }
        }
    }
}

