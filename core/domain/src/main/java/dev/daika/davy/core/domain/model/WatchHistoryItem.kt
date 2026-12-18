package dev.daika.davy.core.domain.model

import kotlin.time.Duration.Companion.seconds

enum class SyncState {
    LOCAL_ONLY,
    PENDING_SYNC,
    SYNCED
}

data class WatchHistoryItem(
    val animeId: Int,
    val malId: Int? = null,
    val title: String,
    val poster: String,
    val status: AnimeStatus,
    val episodeId: Int,
    val episodeNumber: String,
    val translationTitle: String,
    val positionMs: Long,
    val durationMs: Long,
    val watchedEpisodesCount: Int = 0,
    val availableEpisodes: Int,
    val totalEpisodes: Int,
    val airedEpisodes: Int,
    val nextEpisodeAtSec: Long?,
    val updatedAt: Long,
    val watchedAt: Long,
    val syncState: SyncState = SyncState.LOCAL_ONLY
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val isEpisodeCompleted: Boolean
        get() = durationMs > 0L && progressFraction >= 0.9f

    val isWaitingForUpload: Boolean
        get() = availableEpisodes < airedEpisodes

    val nextEpisodeAtMillis: Long?
        get() = nextEpisodeAtSec?.seconds?.inWholeMilliseconds

    fun hasNextEpisodeAired(nowMillis: Long): Boolean =
        nextEpisodeAtMillis?.let { it <= nowMillis } ?: false

    fun toAnime(): Anime = Anime(
        id = animeId,
        title = title,
        description = "",
        url = "",
        poster = poster,
        status = status,
    )
}
