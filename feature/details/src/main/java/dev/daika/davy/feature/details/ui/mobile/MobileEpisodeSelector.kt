package dev.daika.davy.feature.details.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.domain.model.AnimeTranslation
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.model.getPlayerByEpisodeId
import dev.daika.davy.core.domain.model.maxEpisodeCount
import dev.daika.davy.core.domain.model.totalViews
import dev.daika.davy.core.domain.model.viewsShare
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.util.fillFractionBackground
import dev.daika.davy.feature.details.ui.component.TranslationViewsBadge

@Composable
fun MobileEpisodeSelector(
    translations: List<AnimeTranslation>,
    history: WatchHistoryItem?,
    onEpisodeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (translations.isEmpty()) return

    var selectedTranslation by remember(translations, history?.translationTitle) {
        mutableStateOf(
            translations.run {
                if (history != null) {
                    firstOrNull { it.title == history.translationTitle }
                        ?: firstOrNull()
                } else {
                    firstOrNull()
                }
            }
        )
    }
    var selectedPlayer by remember(selectedTranslation) {
        mutableStateOf(
            selectedTranslation?.availablePlayers?.run {
                if (history != null) {
                    firstOrNull { it.player == translations.getPlayerByEpisodeId(history.episodeId)?.player }
                        ?: firstOrNull()
                } else {
                    firstOrNull()
                }
            }
        )
    }
    var isTranslationDropdownOpen by remember { mutableStateOf(false) }
    var isPlayerDropdownOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.details_voiceover_and_episodes),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Translation Dropdown
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { isTranslationDropdownOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = selectedTranslation?.title
                            ?: stringResource(R.string.details_select_voiceover),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                }
                val totalViews = remember(translations) { translations.totalViews() }
                val hasViewStats = totalViews > 0L
                val fillColor = MaterialTheme.colorScheme.primary

                DropdownMenu(
                    expanded = isTranslationDropdownOpen,
                    onDismissRequest = { isTranslationDropdownOpen = false },
                    modifier = Modifier.widthIn(min = 240.dp)
                ) {
                    translations.forEach { translation ->
                        val isSelected = translation == selectedTranslation
                        val views = translation.views

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillFractionBackground(
                                    fraction = translation.viewsShare(totalViews),
                                    color = fillColor,
                                )
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(
                                            R.string.details_translation_episodes_format,
                                            translation.title,
                                            translation.maxEpisodeCount
                                        ),
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                trailingIcon = if (hasViewStats && views != null) {
                                    {
                                        TranslationViewsBadge(
                                            views = views,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textStyle = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    selectedTranslation = translation
                                    isTranslationDropdownOpen = false
                                }
                            )
                        }
                    }
                }
            }

            val availablePlayers = selectedTranslation?.availablePlayers ?: emptyList()
            if (availablePlayers.size > 1) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { isPlayerDropdownOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = selectedPlayer?.player
                                ?: stringResource(R.string.details_player),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = isPlayerDropdownOpen,
                        onDismissRequest = { isPlayerDropdownOpen = false }
                    ) {
                        availablePlayers.forEach { player ->
                            DropdownMenuItem(
                                text = { Text(player.player) },
                                onClick = {
                                    selectedPlayer = player
                                    isPlayerDropdownOpen = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val episodes = selectedPlayer?.episodes ?: emptyList()
        if (episodes.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                episodes.forEach { episode ->
                    val isWatched = episode.title.toIntOrNull()?.let { epNum ->
                        history?.let { hist ->
                            hist.episodeNumber.toIntOrNull()?.let { watchedEpNum ->
                                epNum <= watchedEpNum
                            }
                        }
                    } ?: false
                    Surface(
                        onClick = { onEpisodeSelected(episode.videoId) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isWatched) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.size(width = 64.dp, height = 40.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = episode.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isWatched) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
