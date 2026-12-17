package dev.daika.davy.core.data.model

import dev.daika.davy.core.domain.model.AnimeEpisode
import dev.daika.davy.core.domain.model.AnimePlayer
import dev.daika.davy.core.domain.model.AnimeTranslation
import dev.daika.davy.core.domain.model.sortedByPopularity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AnimeVideoDto(
    @SerialName("video_id")
    val id: Int,
    @SerialName("iframe_url")
    val iframeUrl: String,
    val data: PlayerDataDto,
    val number: String,
    val views: Long? = null,
)

@Serializable
data class PlayerDataDto(
    val player: String,
    val dubbing: String,
)

fun List<AnimeVideoDto>.toEntity(): List<AnimeTranslation> {
    return this.groupBy { it.data.dubbing }
        .map { (dubbing, videosInDubbing) ->
            val videoViews = videosInDubbing.mapNotNull { it.views }
            AnimeTranslation(
                title = dubbing,
                availablePlayers = videosInDubbing
                    .groupBy { it.data.player }
                    .map { (player, episodes) ->
                        AnimePlayer(
                            player = player,
                            episodes = episodes.map {
                                AnimeEpisode(
                                    videoId = it.id,
                                    title = it.number,
                                    iframeUrl = it.iframeUrl,
                                    views = it.views,
                                )
                            }
                        )
                    }
                    .sortedBy { it.player },
                views = if (videoViews.isEmpty()) null else videoViews.sum(),
            )
        }
        .sortedByPopularity()
}
