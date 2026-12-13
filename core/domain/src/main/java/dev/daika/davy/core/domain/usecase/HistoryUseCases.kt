package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.model.maxAvailableEpisode
import dev.daika.davy.core.domain.notification.EpisodeNotificationScheduler
import dev.daika.davy.core.domain.repository.HistoryRepository
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import dev.daika.davy.core.domain.tracker.TrackingProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Qualifier
import kotlin.coroutines.cancellation.CancellationException

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

class ObserveHistoryUseCase @Inject constructor(
    private val repository: HistoryRepository
) {
    operator fun invoke(limit: Int = 50): Flow<List<WatchHistoryItem>> =
        repository.observeHistory(limit)
}

class ObserveAnimeHistoryUseCase @Inject constructor(
    private val repository: HistoryRepository
) {
    operator fun invoke(animeId: Int): Flow<WatchHistoryItem?> =
        repository.observeByAnimeId(animeId)
}

class GetAnimeHistoryUseCase @Inject constructor(
    private val repository: HistoryRepository
) {
    suspend operator fun invoke(animeId: Int): WatchHistoryItem? =
        repository.getByAnimeId(animeId)
}

class RemoveHistoryItemUseCase @Inject constructor(
    private val repository: HistoryRepository,
    private val notificationPreferencesRepository: NotificationPreferencesRepository,
    private val episodeNotificationScheduler: EpisodeNotificationScheduler
) {
    suspend operator fun invoke(animeId: Int) {
        repository.remove(animeId)
        notificationPreferencesRepository.clearAnimeNotificationState(animeId)
        episodeNotificationScheduler.reschedule()
    }
}

class SaveWatchProgressUseCase @Inject constructor(
    private val repository: HistoryRepository,
    private val trackingProviders: Set<@JvmSuppressWildcards TrackingProvider>,
    private val episodeNotificationScheduler: EpisodeNotificationScheduler,
    @ApplicationScope private val appScope: CoroutineScope
) {
    private val writeMutex = Mutex()
    operator fun invoke(item: WatchHistoryItem) {
        appScope.launch {
            writeMutex.withLock {
                val existing = repository.getByAnimeId(item.animeId)
                val parsedEp = item.episodeNumber.filter(Char::isDigit).toIntOrNull()
                val newWatchedCount = maxOf(
                    existing?.watchedEpisodesCount ?: 0,
                    if (item.isEpisodeCompleted && parsedEp != null) parsedEp else 0
                )
                val toSave = item.copy(
                    malId = item.malId ?: existing?.malId,
                    watchedEpisodesCount = newWatchedCount,
                    syncState = if (trackingProviders.isNotEmpty()) {
                        SyncState.PENDING_SYNC
                    } else {
                        SyncState.LOCAL_ONLY
                    }
                )
                repository.upsert(toSave)

                val scheduleChanged = toSave.status == AnimeStatus.ONGOING && (
                    existing == null ||
                        existing.status != toSave.status ||
                        existing.nextEpisodeAtSec != toSave.nextEpisodeAtSec ||
                        existing.availableEpisodes != toSave.availableEpisodes ||
                        existing.airedEpisodes != toSave.airedEpisodes
                    )
                if (scheduleChanged || existing?.status == AnimeStatus.ONGOING && toSave.status != AnimeStatus.ONGOING) {
                    episodeNotificationScheduler.reschedule()
                }

                if (toSave.isEpisodeCompleted && trackingProviders.isNotEmpty()) {
                    var allSynced = true
                    for (provider in trackingProviders) {
                        if (provider.isAuthorized()) {
                            val res = provider.syncProgress(toSave)
                            if (res.isFailure) allSynced = false
                        }
                    }
                    if (allSynced) {
                        repository.updateSyncState(toSave.animeId, SyncState.SYNCED)
                    }
                }
            }
        }
    }
}

class RefreshWatchHistoryItemUseCase @Inject constructor(
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val getAnimeVideosUseCase: GetAnimeVideosUseCase,
    private val repository: HistoryRepository
) {
    suspend operator fun invoke(
        item: WatchHistoryItem,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<WatchHistoryItem> {
        val nowSec = nowMillis / 1000
        val nextEpisodePassed = item.nextEpisodeAtSec != null && item.nextEpisodeAtSec <= nowSec
        val waitingForUpload = item.availableEpisodes < item.airedEpisodes

        if (nowMillis - item.updatedAt < REFRESH_COOLDOWN_MS || (!nextEpisodePassed && !waitingForUpload)) {
            return Result.success(item)
        }

        return try {
            val updatedItem = if (nextEpisodePassed) {
                val anime = getAnimeDetailsUseCase(item.animeId, needVideos = true)
                val latest = repository.getByAnimeId(item.animeId) ?: return Result.success(item)
                latest.copy(
                    status = anime.status,
                    totalEpisodes = anime.totalEpisodes,
                    airedEpisodes = anime.airedEpisodes,
                    nextEpisodeAtSec = anime.nextEpisodeDate,
                    availableEpisodes = anime.translations.maxAvailableEpisode()
                        ?: latest.availableEpisodes,
                    updatedAt = nowMillis
                )
            } else {
                val translations = getAnimeVideosUseCase(item.animeId)
                val latest = repository.getByAnimeId(item.animeId) ?: return Result.success(item)
                latest.copy(
                    availableEpisodes = translations.maxAvailableEpisode()
                        ?: latest.availableEpisodes,
                    updatedAt = nowMillis
                )
            }
            repository.upsert(updatedItem)
            Result.success(updatedItem)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val REFRESH_COOLDOWN_MS = 3_600_000L
    }
}