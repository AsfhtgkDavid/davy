package dev.daika.davy.core.domain.notification

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.WatchHistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpisodeCheckSchedulePlannerTest {

    private val planner = EpisodeCheckSchedulePlanner()

    private fun sampleItem(
        animeId: Int = 1,
        status: AnimeStatus = AnimeStatus.ONGOING,
        availableEpisodes: Int = 5,
        airedEpisodes: Int = 5,
        nextEpisodeAtSec: Long? = null,
        updatedAt: Long = 0L,
    ) = WatchHistoryItem(
        animeId = animeId,
        title = "Test",
        poster = "p.jpg",
        status = status,
        episodeId = 1,
        episodeNumber = "5",
        translationTitle = "Dub",
        positionMs = 0L,
        durationMs = 1000L,
        availableEpisodes = availableEpisodes,
        totalEpisodes = 12,
        airedEpisodes = airedEpisodes,
        nextEpisodeAtSec = nextEpisodeAtSec,
        updatedAt = updatedAt,
        watchedAt = 1000L,
    )

    @Test
    fun `returns null when no ongoing items exist`() {
        val released = sampleItem(status = AnimeStatus.RELEASED)
        assertNull(planner.computeNextCheckDelayMs(listOf(released), nowMillis = 10_000L))
        assertNull(planner.computeNextCheckDelayMs(emptyList(), nowMillis = 10_000L))
    }

    @Test
    fun `schedules 5 minutes after future nextEpisodeAtSec`() {
        val nowMillis = 1_000_000_000L
        val nextSec = (nowMillis / 1000L) + 3_600L // 1 hour from now
        val item = sampleItem(nextEpisodeAtSec = nextSec, updatedAt = nowMillis)

        val delay = planner.computeNextCheckDelayMs(listOf(item), nowMillis = nowMillis)
        assertEquals(3_600_000L + EpisodeCheckSchedulePlanner.POST_AIR_BUFFER_MS, delay)
    }

    @Test
    fun `schedules upload poll interval when waiting for upload`() {
        val nowMillis = 10_000_000L
        val item = sampleItem(
            availableEpisodes = 5,
            airedEpisodes = 6,
            nextEpisodeAtSec = (nowMillis / 1000L) + 86_400L,
            updatedAt = nowMillis
        )

        val delay = planner.computeNextCheckDelayMs(listOf(item), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.UPLOAD_POLL_INTERVAL_MS, delay)
    }

    @Test
    fun `schedules remaining poll interval when partially elapsed`() {
        val nowMillis = 10_000_000L
        val elapsed = 30L * 60L * 1000L
        val item = sampleItem(
            availableEpisodes = 5,
            airedEpisodes = 6,
            updatedAt = nowMillis - elapsed
        )

        val delay = planner.computeNextCheckDelayMs(listOf(item), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.UPLOAD_POLL_INTERVAL_MS - elapsed, delay)
    }

    @Test
    fun `schedules min delay when overdue and stale`() {
        val nowMillis = 10_000_000_000L
        val item = sampleItem(
            nextEpisodeAtSec = (nowMillis / 1000L) - 600L,
            updatedAt = 0L
        )

        val delay = planner.computeNextCheckDelayMs(listOf(item), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.MIN_CHECK_DELAY_MS, delay)
    }

    @Test
    fun `schedules missing schedule fallback interval when nextEpisodeAtSec is null`() {
        val nowMillis = 10_000_000L
        val item = sampleItem(nextEpisodeAtSec = null, updatedAt = nowMillis)

        val delay = planner.computeNextCheckDelayMs(listOf(item), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.MISSING_SCHEDULE_POLL_INTERVAL_MS, delay)
    }

    @Test
    fun `picks minimum delay across multiple ongoing items`() {
        val nowMillis = 1_000_000_000L
        val farItem = sampleItem(
            animeId = 1,
            nextEpisodeAtSec = (nowMillis / 1000L) + 86_400L,
            updatedAt = nowMillis
        )
        val waitingItem = sampleItem(
            animeId = 2,
            availableEpisodes = 3,
            airedEpisodes = 4,
            updatedAt = nowMillis
        )

        val delay = planner.computeNextCheckDelayMs(listOf(farItem, waitingItem), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.UPLOAD_POLL_INTERVAL_MS, delay)
    }
}
