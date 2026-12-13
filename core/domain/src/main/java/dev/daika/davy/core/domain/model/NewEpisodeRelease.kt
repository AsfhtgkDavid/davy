package dev.daika.davy.core.domain.model

data class NewEpisodeRelease(
    val animeId: Int,
    val title: String,
    val poster: String,
    val previousEpisode: Int,
    val newEpisode: Int,
)
