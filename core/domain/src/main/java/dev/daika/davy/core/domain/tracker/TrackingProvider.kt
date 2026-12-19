package dev.daika.davy.core.domain.tracker

import dev.daika.davy.core.domain.model.WatchHistoryItem

interface TrackingProvider {
    val id: String
    suspend fun isAuthorized(): Boolean
    suspend fun syncProgress(item: WatchHistoryItem): Result<Unit>
    suspend fun pullRemoteHistory(): Result<List<WatchHistoryItem>>
}
