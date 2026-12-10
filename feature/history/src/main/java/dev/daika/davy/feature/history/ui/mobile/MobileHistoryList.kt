package dev.daika.davy.feature.history.ui.mobile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.AnimePosterBox

@Composable
fun MobileHistoryList(
    history: List<WatchHistoryItem>,
    onAnimeSelected: (Anime) -> Unit,
    onRemoveHistoryItem: (Int) -> Unit,
    onHistoryItemUpdate: (WatchHistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .padding(horizontal = 14.dp)
            .fillMaxSize()
    ) {
        itemsIndexed(
            items = history,
            key = { _, item -> item.animeId },
            contentType = { _, _ -> "HistoryItem" }
        ) { _, item ->
            MobileHistoryListItem(
                historyItem = item,
                onAnimeSelected = onAnimeSelected,
                onRemoveHistoryItem = onRemoveHistoryItem,
                onHistoryItemUpdate = onHistoryItemUpdate
            )
        }
    }
}

@Composable
fun MobileHistoryListItem(
    historyItem: WatchHistoryItem,
    onAnimeSelected: (Anime) -> Unit,
    onRemoveHistoryItem: (Int) -> Unit,
    onHistoryItemUpdate: (WatchHistoryItem) -> Unit
) {
    LaunchedEffect(historyItem.animeId) {
        onHistoryItemUpdate(historyItem)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .clickable(
                onClick = { onAnimeSelected(historyItem.toAnime()) }
            )
    ) {
        AnimePosterBox(
            anime = historyItem.toAnime(),
            modifier = Modifier
                .padding(end = 14.dp)
                .width(80.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = historyItem.title,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall
            )
            val subtitle = buildString {
                append(historyItem.translationTitle)
                append(" • ")
                append(
                    stringResource(
                        R.string.history_episode_watched,
                        historyItem.episodeNumber
                    )
                )
                if (historyItem.availableEpisodes != historyItem.episodeNumber.toIntOrNull()) {
                    append(" • ")
                    append(
                        stringResource(
                            R.string.history_episodes_available,
                            historyItem.availableEpisodes
                        )
                    )
                }
            }
            Text(
                text = subtitle,
                overflow = TextOverflow.Ellipsis,
                maxLines = 3,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        IconButton({ onRemoveHistoryItem(historyItem.animeId) }) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription =
                    stringResource(R.string.action_remove_from_history),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}