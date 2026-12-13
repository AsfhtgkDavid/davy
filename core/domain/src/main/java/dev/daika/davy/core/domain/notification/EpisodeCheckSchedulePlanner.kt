package dev.daika.davy.core.domain.notification

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.WatchHistoryItem
import javax.inject.Inject

class EpisodeCheckSchedulePlanner @Inject constructor() {

    fun computeNextCheckDelayMs(
        items: List<WatchHistoryItem>,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val ongoing = items.filter { it.status == AnimeStatus.ONGOING }
        if (ongoing.isEmpty()) return null

        val nowSec = nowMillis / 1000L
        val minDelay = ongoing.minOf { item ->
            delayForItem(item, nowMillis, nowSec)
        }
        return minDelay.coerceIn(MIN_CHECK_DELAY_MS, MAX_CHECK_DELAY_MS)
    }

    private fun delayForItem(
        item: WatchHistoryItem,
        nowMillis: Long,
        nowSec: Long
    ): Long {
        val elapsedSinceUpdate = (nowMillis - item.updatedAt).coerceAtLeast(0L)
        val waitingForUpload = item.availableEpisodes < item.airedEpisodes
        val nextSec = item.nextEpisodeAtSec

        return when {
            waitingForUpload -> {
                (UPLOAD_POLL_INTERVAL_MS - elapsedSinceUpdate).coerceAtLeast(MIN_CHECK_DELAY_MS)
            }

            nextSec == null -> {
                (MISSING_SCHEDULE_POLL_INTERVAL_MS - elapsedSinceUpdate).coerceAtLeast(
                    MIN_CHECK_DELAY_MS
                )
            }

            nextSec <= nowSec -> {
                if (elapsedSinceUpdate < UPLOAD_POLL_INTERVAL_MS) {
                    UPLOAD_POLL_INTERVAL_MS - elapsedSinceUpdate
                } else {
                    MIN_CHECK_DELAY_MS
                }
            }

            else -> {
                val targetMillis = nextSec * 1000L + POST_AIR_BUFFER_MS
                (targetMillis - nowMillis).coerceAtLeast(MIN_CHECK_DELAY_MS)
            }
        }
    }

    companion object {
        const val MIN_CHECK_DELAY_MS = 60L * 1000L
        const val POST_AIR_BUFFER_MS = 5L * 60L * 1000L
        const val UPLOAD_POLL_INTERVAL_MS = 90L * 60L * 1000L
        const val MISSING_SCHEDULE_POLL_INTERVAL_MS = 6L * 60L * 60L * 1000L
        const val MAX_CHECK_DELAY_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
