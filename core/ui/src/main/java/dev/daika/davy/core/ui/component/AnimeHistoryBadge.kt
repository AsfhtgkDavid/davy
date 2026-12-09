package dev.daika.davy.core.ui.component

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.domain.model.WatchHistoryItem

@Composable
fun BoxScope.AnimeHistoryBadge(item: WatchHistoryItem) {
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

    Surface(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(start = 8.dp, bottom = 10.dp),
        color = MaterialTheme.colorScheme.surface.copy(
            alpha = 0.7f
        ),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = epText,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(
                horizontal = 8.dp,
                vertical = 4.dp
            )
        )
    }
}