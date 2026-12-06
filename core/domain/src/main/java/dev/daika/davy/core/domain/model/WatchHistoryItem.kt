package dev.daika.davy.core.domain.model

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
    val rating: Double,
    val episodeId: Int,
    val episodeNumber: String,
    val translationTitle: String,
    val playerName: String,
    val positionMs: Long,
    val durationMs: Long,
    val watchedEpisodesCount: Int = 0,
    val updatedAt: Long,
    val syncState: SyncState = SyncState.LOCAL_ONLY
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val isEpisodeCompleted: Boolean
        get() = durationMs > 0L && progressFraction >= 0.9f

    fun toAnime(): Anime = Anime(
        id = animeId,
        title = title,
        description = "",
        url = "",
        poster = poster,
        status = status,
        rating = AnimeRating(rating, 0)
    )
}