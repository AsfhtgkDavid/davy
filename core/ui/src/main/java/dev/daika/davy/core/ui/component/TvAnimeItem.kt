package dev.daika.davy.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ShapeDefaults
import androidx.tv.material3.StandardCardContainer
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.ui.util.ifElse

@Composable
fun TvAnimeItem(
    anime: Anime,
    modifier: Modifier,
    index: Int,
    onAnimeSelected: (Anime) -> Unit,
    onAnimeFocused: (Anime) -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }
    StandardCardContainer(
        modifier = Modifier
            .width(150.dp)
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
                if (isFocused) {
                    onAnimeFocused(anime)
                }
            }
            .focusProperties {
                left = if (index == 0) FocusRequester.Cancel else FocusRequester.Default
            }
            .ifElse(
                isFocused,
                Modifier
                    .scale(1.1f)
                    .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(4.dp))
            )
            .then(modifier),
        title = {
            AnimeItemTitle(
                anime = anime,
                isFocused = isFocused,
            )
        },
        imageCard = {
            Surface(
                onClick = { onAnimeSelected(anime) },
                onLongClick = onLongClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f),
                shape = ClickableSurfaceDefaults.shape(ShapeDefaults.ExtraSmall),
                border = ClickableSurfaceDefaults.border(
                    focusedBorder = Border(
                        border = BorderStroke(
                            width = 3.dp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = ShapeDefaults.ExtraSmall
                    )
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                content = {
                    AnimePosterBox(
                        anime = anime,
                        overlay = overlay
                    )
                }
            )
        },
    )
}

@Composable
private fun AnimeItemTitle(anime: Anime, isFocused: Boolean) {
    Text(
        text = anime.title,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal
        ),
        color = if (isFocused) MaterialTheme.colorScheme.onSecondary else Color.Unspecified,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .ifElse(isFocused, Modifier.basicMarquee()),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
