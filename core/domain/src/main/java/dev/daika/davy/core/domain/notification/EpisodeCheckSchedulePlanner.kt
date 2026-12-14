package dev.daika.davy.core.domain.notification

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.WatchHistoryItem
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class EpisodeCheckSchedulePlanner @Inject constructor() {

    fun computeNextCheckDelay(
        items: List<WatchHistoryItem>,
        nowMillis: Long = System.currentTimeMillis()
    ): Duration? {
        val ongoing = items.filter { it.status == AnimeStatus.ONGOING }
        if (ongoing.isEmpty()) return null

        val minDelay = ongoing.minOf { item ->
            delayForItem(item, nowMillis)
        }
        return minDelay.coerceIn(MIN_CHECK_DELAY, MAX_CHECK_DELAY)
    }

    private fun delayForItem(
        item: WatchHistoryItem,
        nowMillis: Long,
    ): Duration {
        val elapsedSinceUpdate = (nowMillis - item.updatedAt).coerceAtLeast(0L).milliseconds
        val nextEpisodeAtMillis = item.nextEpisodeAtMillis

        return when {
            item.isWaitingForUpload -> {
                (UPLOAD_POLL_INTERVAL - elapsedSinceUpdate).coerceAtLeast(MIN_CHECK_DELAY)
            }

            nextEpisodeAtMillis == null -> {
                (MISSING_SCHEDULE_POLL_INTERVAL - elapsedSinceUpdate).coerceAtLeast(MIN_CHECK_DELAY)
            }

            item.hasNextEpisodeAired(nowMillis) -> {
                if (elapsedSinceUpdate < UPLOAD_POLL_INTERVAL) {
                    UPLOAD_POLL_INTERVAL - elapsedSinceUpdate
                } else {
                    MIN_CHECK_DELAY
                }
            }

            else -> {
                val targetDelay = (nextEpisodeAtMillis - nowMillis).milliseconds + POST_AIR_BUFFER
                targetDelay.coerceAtLeast(MIN_CHECK_DELAY)
            }
        }
    }

    companion object {
        val MIN_CHECK_DELAY: Duration = 1.minutes
        val POST_AIR_BUFFER: Duration = 5.minutes
        val UPLOAD_POLL_INTERVAL: Duration = 90.minutes
        val MISSING_SCHEDULE_POLL_INTERVAL: Duration = 6.hours
        val MAX_CHECK_DELAY: Duration = 7.days
    }
}
