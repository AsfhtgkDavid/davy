package dev.daika.davy.core.domain.model

import dev.daika.davy.core.domain.repository.PlayerSupportChecker

data class AnimeTranslation(
    val title: String,
    val availablePlayers: List<AnimePlayer>,
    val views: Long? = null,
)

fun AnimePlayer.isSupported(checker: PlayerSupportChecker): Boolean =
    episodes.isNotEmpty() && episodes.all { checker.isUrlSupported(it.iframeUrl) }

fun List<AnimeTranslation>.filterSupportedPlayers(checker: PlayerSupportChecker): List<AnimeTranslation> =
    mapNotNull { translation ->
        val supportedPlayers = translation.availablePlayers.filter { p -> p.isSupported(checker) }
        if (supportedPlayers.isEmpty()) return@mapNotNull null

        val supportedEpisodeNumbers = supportedPlayers
            .asSequence()
            .flatMap { it.episodes }
            .map { it.title }
            .toSet()

        val episodeViews = translation.availablePlayers
            .asSequence()
            .flatMap { it.episodes }
            .filter { it.title in supportedEpisodeNumbers }
            .mapNotNull { it.views }
            .toList()

        val recalculatedViews = when {
            episodeViews.isNotEmpty() -> episodeViews.sum()
            translation.availablePlayers.any { p -> p.episodes.any { it.views != null } } -> null
            else -> translation.views
        }

        translation.copy(
            availablePlayers = supportedPlayers,
            views = recalculatedViews,
        )
    }.sortedByPopularity()

fun List<AnimeTranslation>.sortedByPopularity(): List<AnimeTranslation> =
    sortedWith(
        compareByDescending<AnimeTranslation> { it.views != null }
            .thenByDescending { it.views ?: Long.MIN_VALUE }
            .thenByDescending { translation ->
                translation.availablePlayers.maxOfOrNull { it.episodes.size } ?: 0
            }
    )

fun List<AnimeTranslation>.totalViews(): Long =
    mapNotNull { it.views }.filter { it > 0L }.sum()

fun AnimeTranslation.viewsShare(totalViews: Long): Float {
    val translationViews = views ?: return 0f
    if (totalViews <= 0L || translationViews <= 0L) return 0f
    return (translationViews.toDouble() / totalViews.toDouble()).toFloat().coerceIn(0f, 1f)
}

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
    val iframeUrl: String,
    val views: Long? = null,
)
