package dev.daika.davy.feature.details.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.model.getPlayerByEpisodeId
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.TvDropdown
import dev.daika.davy.core.ui.util.ifElse

@Composable
fun TvPlaySelectionDialog(
    anime: Anime,
    history: WatchHistoryItem?,
    onDismiss: () -> Unit,
    onEpisodeSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val isSingleEpisodeTitle = anime.isSingleEpisodeTitle()

    var selectedTranslation by remember(anime.translations, history?.translationTitle) {
        mutableStateOf(anime.translations.run {
            if (history != null) {
                firstOrNull { it.title == history.translationTitle }
                    ?: firstOrNull()
            } else {
                firstOrNull()
            }
        })
    }
    var selectedPlayer by remember(selectedTranslation) {
        mutableStateOf(selectedTranslation?.availablePlayers?.run {
            if (history != null) {
                firstOrNull { it.player == anime.translations.getPlayerByEpisodeId(history.episodeId)?.player }
                    ?: firstOrNull()
            } else {
                firstOrNull()
            }
        })
    }

    var isTranslationExpanded by remember { mutableStateOf(false) }
    var isPlayerExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .width(600.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (isSingleEpisodeTitle) {
                    TvDropdown(
                        modifier = Modifier.fillMaxWidth(),
                        items = anime.translations,
                        selectedItem = selectedTranslation,
                        onItemSelected = { selectedTranslation = it },
                        isExpanded = isTranslationExpanded,
                        onExpandedChange = {
                            isTranslationExpanded = it
                            if (it) isPlayerExpanded = false
                        },
                        itemText = { translation ->
                            val maxEps = translation.availablePlayers.maxOfOrNull {
                                it.episodes.size
                            } ?: 0
                            context.getString(
                                R.string.details_translation_episodes_format,
                                translation.title,
                                maxEps
                            )
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        TvDropdown(
                            modifier = Modifier.weight(1f),
                            items = anime.translations,
                            selectedItem = selectedTranslation,
                            onItemSelected = { selectedTranslation = it },
                            isExpanded = isTranslationExpanded,
                            onExpandedChange = {
                                isTranslationExpanded = it
                                if (it) isPlayerExpanded = false
                            },
                            itemText = { translation ->
                                val maxEps = translation.availablePlayers.maxOfOrNull {
                                    it.episodes.size
                                } ?: 0
                                context.getString(
                                    R.string.details_translation_episodes_format,
                                    translation.title,
                                    maxEps
                                )
                            }
                        )

                        TvDropdown(
                            modifier = Modifier.weight(1f),
                            items = selectedTranslation?.availablePlayers ?: emptyList(),
                            selectedItem = selectedPlayer,
                            onItemSelected = { selectedPlayer = it },
                            isExpanded = isPlayerExpanded,
                            onExpandedChange = {
                                isPlayerExpanded = it
                                if (it) isTranslationExpanded = false
                            },
                            itemText = { player ->
                                context.getString(
                                    R.string.details_translation_episodes_format,
                                    player.player,
                                    player.episodes.size
                                )
                            }
                        )
                    }
                }

                Text(
                    text = if (isSingleEpisodeTitle) stringResource(R.string.details_players) else stringResource(
                        R.string.details_episodes
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (isSingleEpisodeTitle) {
                    val players = selectedTranslation?.availablePlayers ?: emptyList()
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(300.dp)
                    ) {
                        items(players) { player ->
                            Button(
                                onClick = {
                                    player.episodes.firstOrNull()
                                        ?.let { onEpisodeSelected(it.videoId) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = ButtonDefaults.shape(shape = RoundedCornerShape(8.dp)),
                                colors = ButtonDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.primary,
                                )
                            ) {
                                Text(
                                    text = player.player,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    val episodes = selectedPlayer?.episodes ?: emptyList()
                    val focusRequester = remember { FocusRequester() }
                    LaunchedEffect(Unit) {
                        runCatching {
                            focusRequester.requestFocus()
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(48.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(300.dp)
                    ) {
                        items(episodes) { episode ->
                            val (isWatched, isLastWatched) = episode.title.toIntOrNull()
                                ?.let { epNum ->
                                    history?.let { hist ->
                                        hist.episodeNumber.toIntOrNull()?.let { watchedEpNum ->
                                            Pair(epNum <= watchedEpNum, epNum == watchedEpNum)
                                        }
                                    }
                                } ?: Pair(false, false)

                            Button(
                                onClick = { onEpisodeSelected(episode.videoId) },
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .ifElse(
                                        condition = isLastWatched,
                                        ifTrueModifier = Modifier.focusRequester(focusRequester),
                                    ),
                                shape = ButtonDefaults.shape(shape = RoundedCornerShape(8.dp)),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.colors(
                                    containerColor = if (isWatched) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.primary,
                                )
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = episode.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isWatched) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
