package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.NewEpisodeRelease
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.model.filterSupportedPlayers
import dev.daika.davy.core.domain.model.maxAvailableEpisode
import dev.daika.davy.core.domain.notification.EpisodeCheckSchedulePlanner
import dev.daika.davy.core.domain.repository.HistoryRepository
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import dev.daika.davy.core.domain.repository.PlayerSupportChecker
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

data class OngoingEpisodesCheckResult(
    val newReleases: List<NewEpisodeRelease>,
    val nextCheckDelayMs: Long?,
    val hadErrors: Boolean,
)

class CheckOngoingEpisodesUseCase @Inject constructor(
    private val historyRepository: HistoryRepository,
    private val notificationPreferencesRepository: NotificationPreferencesRepository,
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val getAnimeVideosUseCase: GetAnimeVideosUseCase,
    private val supportChecker: PlayerSupportChecker,
    private val schedulePlanner: EpisodeCheckSchedulePlanner,
) {
    suspend operator fun invoke(
        nowMillis: Long = System.currentTimeMillis()
    ): OngoingEpisodesCheckResult {
        if (!notificationPreferencesRepository.settings.value.enabled) {
            return OngoingEpisodesCheckResult(
                newReleases = emptyList(),
                nextCheckDelayMs = null,
                hadErrors = false,
            )
        }

        val ongoingItems = historyRepository.getByStatus(AnimeStatus.ONGOING)
        val trackedItems = ongoingItems.filter {
            notificationPreferencesRepository.isAnimeNotificationEnabled(it.animeId)
        }
        if (trackedItems.isEmpty()) {
            return OngoingEpisodesCheckResult(
                newReleases = emptyList(),
                nextCheckDelayMs = null,
                hadErrors = false,
            )
        }

        val nowSec = nowMillis / 1000L
        val releases = mutableListOf<NewEpisodeRelease>()
        val updatedItems = mutableListOf<WatchHistoryItem>()
        var hadErrors = false

        for (item in trackedItems) {
            val nextEpisodePassed = item.nextEpisodeAtSec != null && item.nextEpisodeAtSec <= nowSec
            val waitingForUpload = item.availableEpisodes < item.airedEpisodes
            val missingScheduleDue = item.nextEpisodeAtSec == null &&
                (nowMillis - item.updatedAt) >= EpisodeCheckSchedulePlanner.MISSING_SCHEDULE_POLL_INTERVAL_MS
            val shouldCheck = nextEpisodePassed || waitingForUpload || missingScheduleDue

            if (!shouldCheck) {
                updatedItems.add(item)
                continue
            }

            try {
                val updated = refreshItem(item, nextEpisodePassed || missingScheduleDue, nowMillis)
                if (updated != null) {
                    val lastNotified =
                        notificationPreferencesRepository.getLastNotifiedEpisode(item.animeId)
                    val currentEpisodeNum =
                        updated.episodeNumber.filter(Char::isDigit).toIntOrNull() ?: 0
                    val baselineEpisode = maxOf(
                        item.availableEpisodes,
                        lastNotified,
                        updated.watchedEpisodesCount,
                        currentEpisodeNum
                    )
                    if (updated.availableEpisodes > baselineEpisode) {
                        notificationPreferencesRepository.setLastNotifiedEpisode(
                            item.animeId,
                            updated.availableEpisodes
                        )
                        releases.add(
                            NewEpisodeRelease(
                                animeId = updated.animeId,
                                title = updated.title,
                                poster = updated.poster,
                                previousEpisode = item.availableEpisodes,
                                newEpisode = updated.availableEpisodes,
                            )
                        )
                    }
                    updatedItems.add(updated)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                hadErrors = true
                updatedItems.add(item)
            }
        }

        val nextDelay = schedulePlanner.computeNextCheckDelayMs(updatedItems, nowMillis)
        return OngoingEpisodesCheckResult(
            newReleases = releases,
            nextCheckDelayMs = nextDelay,
            hadErrors = hadErrors,
        )
    }

    private suspend fun refreshItem(
        item: WatchHistoryItem,
        fetchDetails: Boolean,
        nowMillis: Long,
    ): WatchHistoryItem? {
        val updatedItem = if (fetchDetails) {
            val anime = getAnimeDetailsUseCase(
                id = item.animeId,
                needVideos = true,
                onlySupportedPlayers = true,
                forceRefresh = true
            )
            val latest = historyRepository.getByAnimeId(item.animeId) ?: return null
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
            val translations = getAnimeVideosUseCase(
                id = item.animeId,
                forceRefresh = true
            ).filterSupportedPlayers(supportChecker)
            val latest = historyRepository.getByAnimeId(item.animeId) ?: return null
            latest.copy(
                availableEpisodes = translations.maxAvailableEpisode()
                    ?: latest.availableEpisodes,
                updatedAt = nowMillis
            )
        }
        historyRepository.upsert(updatedItem)
        return updatedItem
    }
}
