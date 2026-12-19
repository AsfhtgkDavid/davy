package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun observeHistory(limit: Int = 50): Flow<List<WatchHistoryItem>>
    fun observeByAnimeId(animeId: Int): Flow<WatchHistoryItem?>
    fun observeByStatus(status: AnimeStatus): Flow<List<WatchHistoryItem>>
    suspend fun getByAnimeId(animeId: Int): WatchHistoryItem?
    suspend fun getByStatus(status: AnimeStatus): List<WatchHistoryItem>
    suspend fun upsert(item: WatchHistoryItem)
    suspend fun updateSyncState(animeId: Int, state: SyncState)
    suspend fun remove(animeId: Int)
    suspend fun clear()
}
