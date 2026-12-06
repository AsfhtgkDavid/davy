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
    val rating: Double,
    val episodeId: Int,
    val episodeNumber: String,
    val translationTitle: String,
    val playerName: String,
    val positionMs: Long,
    val durationMs: Long,
    val watchedEpisodesCount: Int,
    val updatedAt: Long,
    val syncState: String
) {
    fun toDomain() = WatchHistoryItem(
        animeId = animeId,
        malId = malId,
        title = title,
        poster = poster,
        status = AnimeStatus.map[statusId] ?: AnimeStatus.RELEASED,
        rating = rating,
        episodeId = episodeId,
        episodeNumber = episodeNumber,
        translationTitle = translationTitle,
        playerName = playerName,
        positionMs = positionMs,
        durationMs = durationMs,
        watchedEpisodesCount = watchedEpisodesCount,
        updatedAt = updatedAt,
        syncState = runCatching { SyncState.valueOf(syncState) }.getOrDefault(SyncState.LOCAL_ONLY)
    )

    companion object {
        fun fromDomain(item: WatchHistoryItem) = WatchHistoryEntity(
            animeId = item.animeId,
            malId = item.malId,
            title = item.title,
            poster = item.poster,
            statusId = item.status.id,
            rating = item.rating,
            episodeId = item.episodeId,
            episodeNumber = item.episodeNumber,
            translationTitle = item.translationTitle,
            playerName = item.playerName,
            positionMs = item.positionMs,
            durationMs = item.durationMs,
            watchedEpisodesCount = item.watchedEpisodesCount,
            updatedAt = item.updatedAt,
            syncState = item.syncState.name
        )
    }
}