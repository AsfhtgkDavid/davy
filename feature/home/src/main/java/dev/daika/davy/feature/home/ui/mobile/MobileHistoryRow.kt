package dev.daika.davy.feature.home.ui.mobile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.AnimeHistoryBadge
import dev.daika.davy.core.ui.component.MobileBaseAnimeCard

@Composable
fun MobileHistoryRow(
    history: List<WatchHistoryItem>,
    onAnimeSelected: (Anime) -> Unit,
    onOpenHistory: () -> Unit,
    onHistoryItemUpdate: (WatchHistoryItem) -> Unit,
) {
    if (history.isEmpty()) return
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = stringResource(R.string.history_continue_watching),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(onClick = onOpenHistory) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.action_open_history),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp)
        ) {
            itemsIndexed(
                history,
                key = { _, item -> item.animeId },
                contentType = { _, _ -> "HistoryItem" }
            ) { _, item ->
                LaunchedEffect(item.animeId) {
                    onHistoryItemUpdate(item)
                }
                val anime = item.toAnime()
                MobileBaseAnimeCard(
                    anime = anime,
                    onClick = { onAnimeSelected(anime) },
                    modifier = Modifier
                        .padding(7.dp)
                        .width(150.dp)
                ) {
                    AnimeHistoryBadge(item)
                }
            }
        }
    }
}
