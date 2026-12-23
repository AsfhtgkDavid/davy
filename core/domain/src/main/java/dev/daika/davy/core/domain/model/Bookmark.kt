package dev.daika.davy.core.domain.model

data class Bookmark(
    val animeId: Int,
    val title: String,
    val poster: String,
    val status: AnimeStatus,
    val addedAt: Long,
    val categoryIds: Set<Long> = emptySet(),
) {
    fun toAnime(): Anime = Anime(
        id = animeId,
        title = title,
        description = "",
        url = "",
        poster = poster,
        status = status,
    )
}
