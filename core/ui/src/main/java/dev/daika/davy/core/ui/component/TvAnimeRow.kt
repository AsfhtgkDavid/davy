package dev.daika.davy.core.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import dev.daika.davy.core.domain.model.Anime

@Composable
fun TvAnimeRow(
    animeList: List<Anime>,
    modifier: Modifier = Modifier,
    title: String? = null,
    onAnimeSelected: (Anime) -> Unit = {}
) {
    TvRow(
        items = animeList,
        key = { it.id },
        modifier = modifier,
        title = title,
        contentType = "AnimeItem"
    ) { index, anime, itemModifier ->
        TvAnimeItem(
            anime = anime,
            modifier = itemModifier,
            index = index,
            onAnimeSelected = onAnimeSelected
        ) {
            AnimeRatingBadge(
                rating = anime.rating.average,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                starSize = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
