package dev.daika.davy.core.domain.model

import dev.daika.davy.core.domain.repository.PlayerSupportChecker

data class AnimeTranslation(
    val title: String,
    val availablePlayers: List<AnimePlayer>,
    val views: Int?
)

fun AnimePlayer.isSupported(checker: PlayerSupportChecker): Boolean =
    episodes.isNotEmpty() && episodes.all { checker.isUrlSupported(it.iframeUrl) }

fun List<AnimeTranslation>.filterSupportedPlayers(checker: PlayerSupportChecker): List<AnimeTranslation> =
    map { it.copy(availablePlayers = it.availablePlayers.filter { p -> p.isSupported(checker) }) }
        .filter { it.availablePlayers.isNotEmpty() }

fun List<AnimeTranslation>.getPlayerByEpisodeId(episodeId: Int): AnimePlayer? {
    return this.firstNotNullOfOrNull { translation ->
        translation.availablePlayers.firstOrNull { player ->
            player.episodes.any { episode -> episode.videoId == episodeId }
        }
    }
}

fun List<AnimeTranslation>.maxAvailableEpisode(): Int? = asSequence()
    .flatMap { it.availablePlayers }
    .flatMap { it.episodes }
    .mapNotNull { it.title.toIntOrNull() }
    .maxOrNull()

data class AnimePlayer(
    val player: String,
    val episodes: List<AnimeEpisode>
)

data class AnimeEpisode(
    val videoId: Int,
    val title: String,
    val iframeUrl: String
)
