package dev.daika.davy.feature.home.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.Feed
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.ui.component.MobileRatingAnimeCard
import dev.daika.davy.core.ui.util.getDisplaySeasonTitle

@Composable
fun MobileFeedGrid(
    feed: Feed,
    history: List<WatchHistoryItem>,
    onAnimeSelected: (Anime) -> Unit,
    onOpenHistory: () -> Unit,
    onHistoryItemUpdate: (WatchHistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(contentType = "HistoryRow", span = { GridItemSpan(maxLineSpan) }) {
            MobileHistoryRow(
                history = history,
                onAnimeSelected = onAnimeSelected,
                onOpenHistory = onOpenHistory,
                onHistoryItemUpdate = onHistoryItemUpdate
            )
        }

        item(contentType = "SeasonTitle", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = feed.getDisplaySeasonTitle(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        items(feed.items, key = { it.id }, contentType = { "SeasonAnime" }) { anime ->
            MobileRatingAnimeCard(
                anime = anime,
                onClick = { onAnimeSelected(anime) }
            )
        }
    }
}
