package dev.daika.davy.core.data.repository

import dev.daika.davy.core.data.local.WatchHistoryDao
import dev.daika.davy.core.data.local.WatchHistoryEntity
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalHistoryRepository @Inject constructor(
    private val dao: WatchHistoryDao
) : HistoryRepository {

    override fun observeHistory(limit: Int): Flow<List<WatchHistoryItem>> =
        dao.observeHistory(limit).map { list -> list.map { it.toDomain() } }

    override fun observeByAnimeId(animeId: Int): Flow<WatchHistoryItem?> =
        dao.observeByAnimeId(animeId).map { it?.toDomain() }

    override fun observeByStatus(status: AnimeStatus): Flow<List<WatchHistoryItem>> =
        dao.observeByStatus(status.id).map { list -> list.map { it.toDomain() } }

    override suspend fun getByAnimeId(animeId: Int): WatchHistoryItem? =
        dao.getByAnimeId(animeId)?.toDomain()

    override suspend fun getByStatus(status: AnimeStatus): List<WatchHistoryItem> =
        dao.getByStatus(status.id).map { it.toDomain() }

    override suspend fun upsert(item: WatchHistoryItem) =
        dao.upsert(WatchHistoryEntity.fromDomain(item))

    override suspend fun updateSyncState(animeId: Int, state: SyncState) =
        dao.updateSyncState(animeId, state.name)

    override suspend fun remove(animeId: Int) =
        dao.deleteByAnimeId(animeId)

    override suspend fun clear() =
        dao.clearAll()
}
