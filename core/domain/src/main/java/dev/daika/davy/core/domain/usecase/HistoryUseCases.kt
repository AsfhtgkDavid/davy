package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.model.filterSupportedPlayers
import dev.daika.davy.core.domain.model.maxAvailableEpisode
import dev.daika.davy.core.domain.repository.HistoryRepository
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import dev.daika.davy.core.domain.repository.PlayerSupportChecker
import dev.daika.davy.core.domain.tracker.TrackingProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Qualifier
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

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
) {
    suspend operator fun invoke(animeId: Int) {
        repository.remove(animeId)
        notificationPreferencesRepository.clearAnimeNotificationState(animeId)
    }
}

class SaveWatchProgressUseCase @Inject constructor(
    private val repository: HistoryRepository,
    private val trackingProviders: Set<@JvmSuppressWildcards TrackingProvider>,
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

class SyncWatchHistoryItemUseCase @Inject constructor(
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val getAnimeVideosUseCase: GetAnimeVideosUseCase,
    private val supportChecker: PlayerSupportChecker,
    private val repository: HistoryRepository,
) {
    suspend operator fun invoke(
        animeId: Int,
        fetchDetails: Boolean,
        forceRefresh: Boolean = false,
        onlySupportedPlayers: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
    ): WatchHistoryItem? {
        val updatedItem = if (fetchDetails) {
            val anime = getAnimeDetailsUseCase(
                id = animeId,
                needVideos = true,
                onlySupportedPlayers = onlySupportedPlayers,
                forceRefresh = forceRefresh,
            )
            val latest = repository.getByAnimeId(animeId) ?: return null
            latest.copy(
                status = anime.status,
                totalEpisodes = anime.totalEpisodes,
                airedEpisodes = anime.airedEpisodes,
                nextEpisodeAtSec = anime.nextEpisodeDate,
                availableEpisodes = anime.translations.maxAvailableEpisode()
                    ?: latest.availableEpisodes,
                updatedAt = nowMillis,
            )
        } else {
            val rawTranslations = getAnimeVideosUseCase(
                id = animeId,
                forceRefresh = forceRefresh,
            )
            val translations = if (onlySupportedPlayers) {
                rawTranslations.filterSupportedPlayers(supportChecker)
            } else {
                rawTranslations
            }
            val latest = repository.getByAnimeId(animeId) ?: return null
            latest.copy(
                availableEpisodes = translations.maxAvailableEpisode()
                    ?: latest.availableEpisodes,
                updatedAt = nowMillis,
            )
        }
        repository.upsert(updatedItem)
        return updatedItem
    }
}

class RefreshWatchHistoryItemUseCase @Inject constructor(
    private val syncWatchHistoryItemUseCase: SyncWatchHistoryItemUseCase,
) {
    suspend operator fun invoke(
        item: WatchHistoryItem,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<WatchHistoryItem> {
        val nextEpisodePassed = item.hasNextEpisodeAired(nowMillis)
        val withinCooldown = (nowMillis - item.updatedAt).milliseconds < REFRESH_COOLDOWN

        if (withinCooldown || (!nextEpisodePassed && !item.isWaitingForUpload)) {
            return Result.success(item)
        }

        return try {
            val updatedItem = syncWatchHistoryItemUseCase(
                animeId = item.animeId,
                fetchDetails = nextEpisodePassed,
                forceRefresh = false,
                onlySupportedPlayers = false,
                nowMillis = nowMillis,
            )
            Result.success(updatedItem ?: item)
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        val REFRESH_COOLDOWN: Duration = 1.hours
    }
}
