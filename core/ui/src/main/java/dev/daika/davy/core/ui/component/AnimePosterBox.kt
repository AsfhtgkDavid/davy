package dev.daika.davy.core.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.daika.davy.core.domain.model.Anime

@Composable
fun AnimePosterBox(
    anime: Anime,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {}
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.aspectRatio(2f / 3f)) {
        PosterImage(
            anime = anime,
            modifier = Modifier.fillMaxSize()
        )
        overlay()
    }
}
