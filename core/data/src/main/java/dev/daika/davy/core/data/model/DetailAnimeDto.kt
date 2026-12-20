package dev.daika.davy.core.data.model

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeRating
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DetailAnimeDto(
    @SerialName("anime_id")
    val id: Int,
    val title: String,
    val description: String,
    @SerialName("anime_url")
    val url: String,
    val poster: AnimePostersDto,
    val rating: AnimeRatingDto,
    val genres: List<AnimeGenreDto>,
    @SerialName("other_titles")
    val otherTitles: List<String> = emptyList(),
    val videos: List<AnimeVideoDto> = emptyList(),
    @SerialName("viewing_order")
    val viewingOrder: List<ViewingOrderAnimeDto> = emptyList(),
    @SerialName("anime_status")
    val status: AnimeStatusDto,
    @SerialName("remote_ids")
    val remoteIds: RemoteIdsDto? = null,
    val episodes: AnimeEpisodesDto? = null,
) {
    fun toEntity() = Anime(
        id = id,
        title = title,
        description = description,
        url = url,
        poster = poster.fullsize,
        rating = rating.toEntity(),
        genres = genres.map { it.toEntity() },
        otherTitles = otherTitles,
        translations = videos.toEntity(),
        viewingOrder = viewingOrder.map { item ->
            val entity = item.toEntity()
            if (entity.id == id) entity.copy(rating = rating.toEntity()) else entity
        },
        status = status.toEntity(),
        malId = remoteIds?.malId,
        totalEpisodes = episodes?.count ?: 0,
        airedEpisodes = episodes?.aired ?: 0,
        nextEpisodeDate = episodes?.nextDate,
    )
}

@Serializable
data class ViewingOrderAnimeDto(
    @SerialName("anime_id")
    val id: Int,
    val title: String,
    val description: String,
    @SerialName("anime_url")
    val url: String,
    val poster: AnimePostersDto,
    val rating: Double = 0.0,
    @SerialName("anime_status")
    val status: AnimeStatusDto,
) {
    fun toEntity() = Anime(
        id = id,
        title = title,
        description = description,
        url = url,
        poster = poster.fullsize,
        rating = AnimeRating(rating, 0),
        status = status.toEntity(),
    )
}

@Serializable
data class AnimeEpisodesDto(
    val count: Int = 0,
    val aired: Int = 0,
    @SerialName("next_date")
    val nextDate: Long? = null,
    @SerialName("prev_date")
    val prevDate: Long? = null,
)
