package dev.daika.davy.core.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val animeId: Int,
    val malId: Int?,
    val title: String,
    val poster: String,
    val statusId: Int,
    val episodeId: Int,
    val episodeNumber: String,
    val translationTitle: String,
    val positionMs: Long,
    val durationMs: Long,
    val watchedEpisodesCount: Int,
    val availableEpisodes: Int,
    val totalEpisodes: Int,
    val airedEpisodes: Int,
    val nextEpisodeAtSec: Long?,
    val updatedAt: Long,
    val watchedAt: Long,
    val syncState: String
) {
    fun toDomain() = WatchHistoryItem(
        animeId = animeId,
        malId = malId,
        title = title,
        poster = poster,
        status = AnimeStatus.map[statusId] ?: AnimeStatus.RELEASED,
        episodeId = episodeId,
        episodeNumber = episodeNumber,
        translationTitle = translationTitle,
        positionMs = positionMs,
        durationMs = durationMs,
        watchedEpisodesCount = watchedEpisodesCount,
        availableEpisodes = availableEpisodes,
        totalEpisodes = totalEpisodes,
        airedEpisodes = airedEpisodes,
        nextEpisodeAtSec = nextEpisodeAtSec,
        updatedAt = updatedAt,
        watchedAt = watchedAt,
        syncState = runCatching { SyncState.valueOf(syncState) }.getOrDefault(SyncState.LOCAL_ONLY)
    )

    companion object {
        fun fromDomain(item: WatchHistoryItem) = WatchHistoryEntity(
            animeId = item.animeId,
            malId = item.malId,
            title = item.title,
            poster = item.poster,
            statusId = item.status.id,
            episodeId = item.episodeId,
            episodeNumber = item.episodeNumber,
            translationTitle = item.translationTitle,
            positionMs = item.positionMs,
            durationMs = item.durationMs,
            watchedEpisodesCount = item.watchedEpisodesCount,
            availableEpisodes = item.availableEpisodes,
            totalEpisodes = item.totalEpisodes,
            airedEpisodes = item.airedEpisodes,
            nextEpisodeAtSec = item.nextEpisodeAtSec,
            updatedAt = item.updatedAt,
            watchedAt = item.watchedAt,
            syncState = item.syncState.name
        )
    }
}
