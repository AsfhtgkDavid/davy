package dev.daika.davy.feature.details.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.getPlayerByEpisodeId
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.AnimeGenreChip
import dev.daika.davy.core.ui.component.ErrorView
import dev.daika.davy.core.ui.component.LoadingIndicator
import dev.daika.davy.core.ui.component.MobileBookmarkCategoriesSheet
import dev.daika.davy.feature.details.AnimeDetailsScreenUiState
import dev.daika.davy.feature.details.AnimeDetailsScreenViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileAnimeDetailsScreen(
    onBackPressed: () -> Unit,
    onEpisodeSelected: (Int, Int) -> Unit,
    onAnotherAnimeSelected: (Anime) -> Unit,
    animeDetailsScreenViewModel: AnimeDetailsScreenViewModel = hiltViewModel()
) {
    val state by animeDetailsScreenViewModel.uiState.collectAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    var showBookmarkSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            val successState = state as? AnimeDetailsScreenUiState.Success
            val showRemoveHistoryAction = successState?.history != null
            val showNotificationAction =
                successState?.anime?.status == AnimeStatus.ONGOING && showRemoveHistoryAction

            TopAppBar(
                title = {
                    Text(
                        text = successState?.anime?.title ?: "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    if (successState != null && showRemoveHistoryAction) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.cd_more_options)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                if (showNotificationAction) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(
                                                    if (successState.isNotificationEnabled) {
                                                        R.string.action_disable_notifications
                                                    } else {
                                                        R.string.action_enable_notifications
                                                    }
                                                )
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (successState.isNotificationEnabled) {
                                                    Icons.Default.NotificationsOff
                                                } else {
                                                    Icons.Default.NotificationsActive
                                                },
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            animeDetailsScreenViewModel.toggleAnimeNotification()
                                        }
                                    )
                                }
                                if (showRemoveHistoryAction) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(text = stringResource(R.string.action_remove_from_history))
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            animeDetailsScreenViewModel.removeHistoryItem()
                                        }
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (val currentState = state) {
                is AnimeDetailsScreenUiState.Loading -> {
                    LoadingIndicator()
                }

                is AnimeDetailsScreenUiState.Success -> {
                    val anime = currentState.anime
                    val history = currentState.history

                    val resumeEpisodeId = remember(anime.translations, history?.episodeId) {
                        history?.episodeId?.takeIf { episodeId ->
                            anime.translations.getPlayerByEpisodeId(episodeId) != null
                        }
                    }

                    val targetEpisodeId = remember(anime.translations, resumeEpisodeId) {
                        resumeEpisodeId ?: anime.translations
                            .firstOrNull()?.availablePlayers?.firstOrNull()?.episodes?.firstOrNull()?.videoId
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        MobileAnimeHeader(anime = anime)

                        Spacer(modifier = Modifier.height(16.dp))

                        val hasPlayable = anime.hasPlayableEpisodes()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (targetEpisodeId != null) {
                                        onEpisodeSelected(anime.id, targetEpisodeId)
                                    }
                                },
                                enabled = hasPlayable,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (resumeEpisodeId != null && history != null) {
                                        stringResource(
                                            R.string.action_continue_episode,
                                            history.episodeNumber
                                        )
                                    } else {
                                        stringResource(R.string.action_watch_online)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }

                            if (currentState.isBookmarked) {
                                FilledTonalIconButton(
                                    onClick = { showBookmarkSheet = true },
                                    modifier = Modifier.size(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = stringResource(R.string.cd_bookmarked),
                                    )
                                }
                            } else {
                                OutlinedIconButton(
                                    onClick = { showBookmarkSheet = true },
                                    modifier = Modifier.size(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkBorder,
                                        contentDescription = stringResource(R.string.cd_bookmark),
                                    )
                                }
                            }
                        }

                        if (anime.genres.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(anime.genres) { genre ->
                                    AnimeGenreChip(genre = genre, backgroundTransparent = false)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        MobileAnimeDescription(description = anime.description)

                        Spacer(modifier = Modifier.height(20.dp))

                        MobileEpisodeSelector(
                            translations = anime.translations,
                            history = history,
                            onEpisodeSelected = { videoId ->
                                onEpisodeSelected(anime.id, videoId)
                            }
                        )

                        if (anime.viewingOrder.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(24.dp))
                            MobileViewingOrderSection(
                                viewingOrder = anime.viewingOrder,
                                onAnimeSelected = onAnotherAnimeSelected
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))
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
    }

    val successState = state as? AnimeDetailsScreenUiState.Success
    if (showBookmarkSheet && successState != null) {
        MobileBookmarkCategoriesSheet(
            animeTitle = successState.anime.title,
            isBookmarked = successState.isBookmarked,
            categories = successState.bookmarkCategories,
            initialSelectedCategoryIds = successState.bookmark?.categoryIds.orEmpty(),
            onSave = animeDetailsScreenViewModel::saveBookmark,
            onRemoveBookmark = animeDetailsScreenViewModel::removeBookmark,
            onCreateCategory = animeDetailsScreenViewModel::createBookmarkCategory,
            onDismiss = { showBookmarkSheet = false },
        )
    }
}
