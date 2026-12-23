package dev.daika.davy.feature.details.ui.tv

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.ui.component.ErrorView
import dev.daika.davy.core.ui.component.LoadingIndicator
import dev.daika.davy.core.ui.component.PosterImage
import dev.daika.davy.core.ui.component.TvBookmarkCategoriesDialog
import dev.daika.davy.feature.details.AnimeDetailsScreenUiState
import dev.daika.davy.feature.details.AnimeDetailsScreenViewModel

@Composable
fun TvAnimeDetailsScreen(
    onEpisodeSelected: (Int, Int) -> Unit,
    onAnotherAnimeSelected: (Anime) -> Unit,
    animeDetailsScreenViewModel: AnimeDetailsScreenViewModel = hiltViewModel()
) {
    val state by animeDetailsScreenViewModel.uiState.collectAsState()
    var showPlayDialog by remember { mutableStateOf(false) }
    var showBookmarkDialog by remember { mutableStateOf(false) }

    when (val currentState = state) {
        is AnimeDetailsScreenUiState.Loading -> {
            LoadingIndicator()
        }

        is AnimeDetailsScreenUiState.Success -> {
            val anime = currentState.anime
            val history = currentState.history
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                TvHeaderControls(
                    onPlayClick = { showPlayDialog = true },
                    onBookmarkClick = { showBookmarkDialog = true },
                    onHistoryItemRemove = animeDetailsScreenViewModel::removeHistoryItem,
                    isPlayable = anime.hasPlayableEpisodes(),
                    isBookmarked = currentState.isBookmarked,
                    isShowHistory = history != null
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    PosterImage(
                        anime = anime,
                        modifier = Modifier
                            .width(260.dp)
                            .aspectRatio(2f / 3f)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    TvAnimeDescription(anime = anime, modifier = Modifier.weight(1f))
                }

                if (anime.viewingOrder.isNotEmpty()) {
                    TvViewingOrderSection(
                        viewingOrder = anime.viewingOrder,
                        onAnimeSelected = onAnotherAnimeSelected
                    )
                }
            }

            if (showPlayDialog) {
                TvPlaySelectionDialog(
                    anime = anime,
                    history = history,
                    onDismiss = { showPlayDialog = false },
                    onEpisodeSelected = { episodeId ->
                        showPlayDialog = false
                        onEpisodeSelected(anime.id, episodeId)
                    }
                )
            }

            if (showBookmarkDialog) {
                TvBookmarkCategoriesDialog(
                    animeTitle = anime.title,
                    isBookmarked = currentState.isBookmarked,
                    categories = currentState.bookmarkCategories,
                    initialSelectedCategoryIds = currentState.bookmark?.categoryIds.orEmpty(),
                    onSave = animeDetailsScreenViewModel::saveBookmark,
                    onRemoveBookmark = animeDetailsScreenViewModel::removeBookmark,
                    onCreateCategory = animeDetailsScreenViewModel::createBookmarkCategory,
                    onDismiss = { showBookmarkDialog = false },
                )
            }
        }

        is AnimeDetailsScreenUiState.Error -> {
            ErrorView(
                message = currentState.message,
                onRetry = { animeDetailsScreenViewModel.getAnimeDetails() }
            )
        }
    }
}
