package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeHistoryRepository : HistoryRepository {

    private val items = MutableStateFlow<Map<Int, WatchHistoryItem>>(emptyMap())

    override fun observeHistory(limit: Int): Flow<List<WatchHistoryItem>> =
        items.map { map ->
            map.values.sortedByDescending { it.watchedAt }.take(limit)
        }

    override fun observeByAnimeId(animeId: Int): Flow<WatchHistoryItem?> =
        items.map { it[animeId] }

    override fun observeByStatus(status: AnimeStatus): Flow<List<WatchHistoryItem>> =
        items.map { map ->
            map.values.filter { it.status == status }.sortedByDescending { it.watchedAt }
        }

    override suspend fun getByAnimeId(animeId: Int): WatchHistoryItem? =
        items.value[animeId]

    override suspend fun getByStatus(status: AnimeStatus): List<WatchHistoryItem> =
        items.value.values.filter { it.status == status }.sortedByDescending { it.watchedAt }

    override suspend fun upsert(item: WatchHistoryItem) {
        items.update { it + (item.animeId to item) }
    }

    override suspend fun updateSyncState(animeId: Int, state: SyncState) {
        items.update { map ->
            val existing = map[animeId] ?: return@update map
            map + (animeId to existing.copy(syncState = state))
        }
    }

    override suspend fun remove(animeId: Int) {
        items.update { it - animeId }
    }

    override suspend fun clear() {
        items.value = emptyMap()
    }
}
