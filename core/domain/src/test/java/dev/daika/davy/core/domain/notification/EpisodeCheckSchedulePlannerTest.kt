package dev.daika.davy.core.domain.notification

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.WatchHistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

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
        assertNull(planner.computeNextCheckDelay(listOf(released), nowMillis = 10_000L))
        assertNull(planner.computeNextCheckDelay(emptyList(), nowMillis = 10_000L))
    }

    @Test
    fun `schedules 5 minutes after future nextEpisodeAtSec`() {
        val nowMillis = 1_000_000_000L
        val nextSec = (nowMillis / 1000L) + 1.hours.inWholeSeconds
        val item = sampleItem(nextEpisodeAtSec = nextSec, updatedAt = nowMillis)

        val delay = planner.computeNextCheckDelay(listOf(item), nowMillis = nowMillis)
        assertEquals(1.hours + EpisodeCheckSchedulePlanner.POST_AIR_BUFFER, delay)
    }

    @Test
    fun `schedules upload poll interval when waiting for upload`() {
        val nowMillis = 10_000_000L
        val item = sampleItem(
            availableEpisodes = 5,
            airedEpisodes = 6,
            nextEpisodeAtSec = (nowMillis / 1000L) + 24.hours.inWholeSeconds,
            updatedAt = nowMillis
        )

        val delay = planner.computeNextCheckDelay(listOf(item), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.UPLOAD_POLL_INTERVAL, delay)
    }

    @Test
    fun `schedules remaining poll interval when partially elapsed`() {
        val nowMillis = 10_000_000L
        val elapsed = 30.minutes
        val item = sampleItem(
            availableEpisodes = 5,
            airedEpisodes = 6,
            updatedAt = nowMillis - elapsed.inWholeMilliseconds
        )

        val delay = planner.computeNextCheckDelay(listOf(item), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.UPLOAD_POLL_INTERVAL - elapsed, delay)
    }

    @Test
    fun `schedules min delay when overdue and stale`() {
        val nowMillis = 10_000_000_000L
        val item = sampleItem(
            nextEpisodeAtSec = (nowMillis / 1000L) - 10.minutes.inWholeSeconds,
            updatedAt = 0L
        )

        val delay = planner.computeNextCheckDelay(listOf(item), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.MIN_CHECK_DELAY, delay)
    }

    @Test
    fun `schedules missing schedule fallback interval when nextEpisodeAtSec is null`() {
        val nowMillis = 10_000_000L
        val item = sampleItem(nextEpisodeAtSec = null, updatedAt = nowMillis)

        val delay = planner.computeNextCheckDelay(listOf(item), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.MISSING_SCHEDULE_POLL_INTERVAL, delay)
    }

    @Test
    fun `picks minimum delay across multiple ongoing items`() {
        val nowMillis = 1_000_000_000L
        val farItem = sampleItem(
            animeId = 1,
            nextEpisodeAtSec = (nowMillis / 1000L) + 24.hours.inWholeSeconds,
            updatedAt = nowMillis
        )
        val waitingItem = sampleItem(
            animeId = 2,
            availableEpisodes = 3,
            airedEpisodes = 4,
            updatedAt = nowMillis
        )

        val delay = planner.computeNextCheckDelay(listOf(farItem, waitingItem), nowMillis = nowMillis)
        assertEquals(EpisodeCheckSchedulePlanner.UPLOAD_POLL_INTERVAL, delay)
    }

    @Test
    fun `determineCheckType returns FULL_DETAILS when next episode aired or missing schedule is due`() {
        val nowMillis = 10_000_000_000L
        val airedItem = sampleItem(
            nextEpisodeAtSec = (nowMillis / 1000L) - 60L,
            updatedAt = nowMillis
        )
        val missingScheduleDueItem = sampleItem(
            nextEpisodeAtSec = null,
            updatedAt = nowMillis - EpisodeCheckSchedulePlanner.MISSING_SCHEDULE_POLL_INTERVAL.inWholeMilliseconds
        )

        assertEquals(
            EpisodeCheckSchedulePlanner.CheckType.FULL_DETAILS,
            planner.determineCheckType(airedItem, nowMillis)
        )
        assertEquals(
            EpisodeCheckSchedulePlanner.CheckType.FULL_DETAILS,
            planner.determineCheckType(missingScheduleDueItem, nowMillis)
        )
    }

    @Test
    fun `determineCheckType returns VIDEOS_ONLY when waiting for upload and NONE otherwise`() {
        val nowMillis = 10_000_000_000L
        val futureSec = (nowMillis / 1000L) + 1.hours.inWholeSeconds
        val waitingItem = sampleItem(
            availableEpisodes = 5,
            airedEpisodes = 6,
            nextEpisodeAtSec = futureSec,
            updatedAt = nowMillis
        )
        val upToDateItem = sampleItem(
            availableEpisodes = 5,
            airedEpisodes = 5,
            nextEpisodeAtSec = futureSec,
            updatedAt = nowMillis
        )
        val freshMissingScheduleItem = sampleItem(
            nextEpisodeAtSec = null,
            updatedAt = nowMillis - 1.hours.inWholeMilliseconds
        )

        assertEquals(
            EpisodeCheckSchedulePlanner.CheckType.VIDEOS_ONLY,
            planner.determineCheckType(waitingItem, nowMillis)
        )
        assertEquals(
            EpisodeCheckSchedulePlanner.CheckType.NONE,
            planner.determineCheckType(upToDateItem, nowMillis)
        )
        assertEquals(
            EpisodeCheckSchedulePlanner.CheckType.NONE,
            planner.determineCheckType(freshMissingScheduleItem, nowMillis)
        )
    }
}
