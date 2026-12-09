package dev.daika.davy.core.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.domain.model.Anime

@Composable
fun MobileRatingAnimeCard(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MobileBaseAnimeCard(
        anime = anime,
        onClick = onClick,
        modifier = modifier
    ) {
        AnimeRatingBadge(
            rating = anime.rating.average,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
        )
    }
}
