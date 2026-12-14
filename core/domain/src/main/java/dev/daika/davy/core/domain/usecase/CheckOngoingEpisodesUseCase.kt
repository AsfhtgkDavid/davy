package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.NewEpisodeRelease
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.notification.EpisodeCheckSchedulePlanner
import dev.daika.davy.core.domain.repository.HistoryRepository
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class OngoingEpisodesCheckResult(
    val newReleases: List<NewEpisodeRelease>,
    val nextCheckDelay: Duration?,
    val hadErrors: Boolean,
)

class CheckOngoingEpisodesUseCase @Inject constructor(
    private val historyRepository: HistoryRepository,
    private val notificationPreferencesRepository: NotificationPreferencesRepository,
    private val syncWatchHistoryItemUseCase: SyncWatchHistoryItemUseCase,
    private val schedulePlanner: EpisodeCheckSchedulePlanner,
) {
    suspend operator fun invoke(
        nowMillis: Long = System.currentTimeMillis()
    ): OngoingEpisodesCheckResult {
        if (!notificationPreferencesRepository.settings.value.enabled) {
            return emptyResult()
        }

        val trackedItems = historyRepository.getByStatus(AnimeStatus.ONGOING)
            .filter { notificationPreferencesRepository.isAnimeNotificationEnabled(it.animeId) }
        if (trackedItems.isEmpty()) {
            return emptyResult()
        }

        val releases = mutableListOf<NewEpisodeRelease>()
        val updatedItems = mutableListOf<WatchHistoryItem>()
        var hadErrors = false

        for (item in trackedItems) {
            val nextEpisodePassed = item.hasNextEpisodeAired(nowMillis)
            val missingScheduleDue = isMissingScheduleDue(item, nowMillis)
            val shouldCheck = nextEpisodePassed || item.isWaitingForUpload || missingScheduleDue

            if (!shouldCheck) {
                updatedItems.add(item)
                continue
            }

            try {
                val updated = syncWatchHistoryItemUseCase(
                    animeId = item.animeId,
                    fetchDetails = nextEpisodePassed || missingScheduleDue,
                    forceRefresh = true,
                    onlySupportedPlayers = true,
                    nowMillis = nowMillis,
                )
                if (updated != null) {
                    detectNewRelease(previous = item, updated = updated)?.let(releases::add)
                    updatedItems.add(updated)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                hadErrors = true
                updatedItems.add(item)
            }
        }

        return OngoingEpisodesCheckResult(
            newReleases = releases,
            nextCheckDelay = schedulePlanner.computeNextCheckDelay(updatedItems, nowMillis),
            hadErrors = hadErrors,
        )
    }

    private fun isMissingScheduleDue(item: WatchHistoryItem, nowMillis: Long): Boolean =
        item.nextEpisodeAtSec == null &&
            (nowMillis - item.updatedAt).milliseconds >= EpisodeCheckSchedulePlanner.MISSING_SCHEDULE_POLL_INTERVAL

    private fun detectNewRelease(
        previous: WatchHistoryItem,
        updated: WatchHistoryItem,
    ): NewEpisodeRelease? {
        val lastNotified = notificationPreferencesRepository.getLastNotifiedEpisode(previous.animeId)
        val currentEpisodeNum = updated.episodeNumber.filter(Char::isDigit).toIntOrNull() ?: 0
        val baselineEpisode = maxOf(
            previous.availableEpisodes,
            lastNotified,
            updated.watchedEpisodesCount,
            currentEpisodeNum,
        )
        if (updated.availableEpisodes <= baselineEpisode) return null

        notificationPreferencesRepository.setLastNotifiedEpisode(
            previous.animeId,
            updated.availableEpisodes,
        )
        return NewEpisodeRelease(
            animeId = updated.animeId,
            title = updated.title,
            poster = updated.poster,
            previousEpisode = previous.availableEpisodes,
            newEpisode = updated.availableEpisodes,
        )
    }

    private fun emptyResult() = OngoingEpisodesCheckResult(
        newReleases = emptyList(),
        nextCheckDelay = null,
        hadErrors = false,
    )
}
