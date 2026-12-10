package dev.daika.davy.core.data.model

import dev.daika.davy.core.domain.model.Anime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchAnimeDto(
    @SerialName("anime_id")
    val id: Int,
    val title: String,
    val description: String,
    @SerialName("anime_url")
    val url: String,
    val poster: AnimePostersDto,
    val rating: AnimeRatingDto,
    val genres: List<AnimeGenreDto>,
    @SerialName("anime_status")
    val status: AnimeStatusDto,
    @SerialName("remote_ids")
    val remoteIds: RemoteIdsDto? = null
) {
    fun toEntity() = Anime(
        id = id,
        title = title,
        description = description,
        url = url,
        poster = poster.fullsize,
        rating = rating.toEntity(),
        genres = genres.map { it.toEntity() },
        status = status.toEntity(),
        malId = remoteIds?.malId,
    )
}
