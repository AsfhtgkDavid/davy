package dev.daika.davy.core.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY watchedAt DESC LIMIT :limit")
    fun observeHistory(limit: Int): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE animeId = :animeId LIMIT 1")
    fun observeByAnimeId(animeId: Int): Flow<WatchHistoryEntity?>

    @Query("SELECT * FROM watch_history WHERE animeId = :animeId LIMIT 1")
    suspend fun getByAnimeId(animeId: Int): WatchHistoryEntity?

    @Query("SELECT * FROM watch_history WHERE statusId = :statusId ORDER BY watchedAt DESC")
    fun observeByStatus(statusId: Int): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE statusId = :statusId ORDER BY watchedAt DESC")
    suspend fun getByStatus(statusId: Int): List<WatchHistoryEntity>

    @Upsert
    suspend fun upsert(entity: WatchHistoryEntity)

    @Query("UPDATE watch_history SET syncState = :state WHERE animeId = :animeId")
    suspend fun updateSyncState(animeId: Int, state: String)

    @Query("DELETE FROM watch_history WHERE animeId = :animeId")
    suspend fun deleteByAnimeId(animeId: Int)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}
