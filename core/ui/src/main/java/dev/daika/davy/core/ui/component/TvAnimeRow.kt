package dev.daika.davy.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
        )
    }
}

