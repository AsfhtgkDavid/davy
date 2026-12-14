package dev.daika.davy.core.data.notification

import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import dev.daika.davy.core.data.preference.ModePreferences
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AppMode
import dev.daika.davy.core.domain.model.NotificationSettings
import dev.daika.davy.core.domain.model.NotificationTrackingConfig
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.notification.EpisodeCheckSchedulePlanner
import dev.daika.davy.core.domain.repository.HistoryRepository
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class WorkManagerEpisodeNotificationSchedulerTest {

    private val modeFlow = MutableStateFlow<AppMode?>(AppMode.MOBILE)
    private val settingsFlow = MutableStateFlow(NotificationSettings(enabled = true, autoNotifyAllOngoing = true))
    private val trackingConfigFlow = MutableStateFlow(
        NotificationTrackingConfig(settings = settingsFlow.value)
    )
    private val ongoingHistoryFlow = MutableStateFlow<List<WatchHistoryItem>>(emptyList())

    private val modePreferences: ModePreferences = mockk()
    private val notificationPreferencesRepository: NotificationPreferencesRepository = mockk()
    private val historyRepository: HistoryRepository = mockk()
    private val workManager: WorkManager = mockk(relaxed = true)
    private val planner = EpisodeCheckSchedulePlanner()
    private val nowMillis = 1_000_000_000L

    @Before
    fun setup() {
        every { modePreferences.currentMode } returns modeFlow
        every { notificationPreferencesRepository.settings } returns settingsFlow
        every { notificationPreferencesRepository.trackingConfig } returns trackingConfigFlow
        every { historyRepository.observeByStatus(AnimeStatus.ONGOING) } returns ongoingHistoryFlow
    }

    private fun createScheduler(scope: TestScope) = WorkManagerEpisodeNotificationScheduler(
        modePreferences = modePreferences,
        notificationPreferencesRepository = notificationPreferencesRepository,
        historyRepository = historyRepository,
        schedulePlanner = planner,
        appScope = scope.backgroundScope + UnconfinedTestDispatcher(scope.testScheduler),
        workManagerProvider = { workManager },
        nowProvider = { nowMillis },
    )

    private fun sampleOngoingItem(
        animeId: Int = 1,
        availableEpisodes: Int = 5,
        airedEpisodes: Int = 5,
        nextEpisodeAtSec: Long? = (nowMillis / 1000L) + 1.hours.inWholeSeconds,
        positionMs: Long = 0L,
        updatedAt: Long = nowMillis,
    ) = WatchHistoryItem(
        animeId = animeId,
        title = "Frieren",
        poster = "poster.jpg",
        status = AnimeStatus.ONGOING,
        episodeId = 50,
        episodeNumber = "5",
        translationTitle = "AniLibria",
        positionMs = positionMs,
        durationMs = 1_000L,
        availableEpisodes = availableEpisodes,
        totalEpisodes = 28,
        airedEpisodes = airedEpisodes,
        nextEpisodeAtSec = nextEpisodeAtSec,
        updatedAt = updatedAt,
        watchedAt = nowMillis,
    )

    private fun updateSettings(enabled: Boolean, autoNotifyAllOngoing: Boolean = true) {
        val updated = NotificationSettings(enabled = enabled, autoNotifyAllOngoing = autoNotifyAllOngoing)
        settingsFlow.value = updated
        trackingConfigFlow.value = trackingConfigFlow.value.copy(settings = updated)
    }

    @Test
    fun `isSchedulingEnabled is true only in mobile mode with notifications enabled`() = runTest {
        val scheduler = createScheduler(this)
        assertTrue(scheduler.isSchedulingEnabled())

        modeFlow.value = AppMode.TV
        assertFalse(scheduler.isSchedulingEnabled())

        modeFlow.value = AppMode.MOBILE
        updateSettings(enabled = false)
        assertFalse(scheduler.isSchedulingEnabled())
    }

    @Test
    fun `start enqueues initial work with KEEP and subsequent changes with REPLACE`() = runTest {
        ongoingHistoryFlow.value = listOf(sampleOngoingItem(animeId = 1))
        val scheduler = createScheduler(this)

        scheduler.start()
        scheduler.start() // idempotent
        advanceUntilIdle()

        val initialRequest = slot<OneTimeWorkRequest>()
        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                WorkManagerEpisodeNotificationScheduler.WORK_NAME,
                ExistingWorkPolicy.KEEP,
                capture(initialRequest),
            )
        }
        assertEquals(
            (1.hours + EpisodeCheckSchedulePlanner.POST_AIR_BUFFER).inWholeMilliseconds,
            initialRequest.captured.workSpec.initialDelay,
        )
        assertEquals(NetworkType.CONNECTED, initialRequest.captured.workSpec.constraints.requiredNetworkType)

        // Unrelated playback progress update does not trigger reschedule
        ongoingHistoryFlow.value = listOf(sampleOngoingItem(animeId = 1, positionMs = 500L))
        advanceUntilIdle()
        verify(exactly = 0) {
            workManager.enqueueUniqueWork(
                WorkManagerEpisodeNotificationScheduler.WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                any<OneTimeWorkRequest>(),
            )
        }

        // Schedule-relevant change triggers REPLACE
        ongoingHistoryFlow.value = listOf(sampleOngoingItem(animeId = 1, availableEpisodes = 5, airedEpisodes = 6))
        advanceUntilIdle()

        val updatedRequest = slot<OneTimeWorkRequest>()
        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                WorkManagerEpisodeNotificationScheduler.WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                capture(updatedRequest),
            )
        }
        assertEquals(
            EpisodeCheckSchedulePlanner.UPLOAD_POLL_INTERVAL.inWholeMilliseconds,
            updatedRequest.captured.workSpec.initialDelay,
        )
    }

    @Test
    fun `cancels unique work when switching to TV, disabling notifications, or muting all ongoing`() = runTest {
        ongoingHistoryFlow.value = listOf(sampleOngoingItem(animeId = 1))
        val scheduler = createScheduler(this)
        scheduler.start()
        advanceUntilIdle()

        // Mute only tracked anime -> cancels
        trackingConfigFlow.value = trackingConfigFlow.value.copy(mutedAnimeIds = setOf(1))
        advanceUntilIdle()
        verify(exactly = 1) {
            workManager.cancelUniqueWork(WorkManagerEpisodeNotificationScheduler.WORK_NAME)
        }

        // Unmute -> reschedules
        trackingConfigFlow.value = trackingConfigFlow.value.copy(mutedAnimeIds = emptySet())
        advanceUntilIdle()
        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                WorkManagerEpisodeNotificationScheduler.WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                any<OneTimeWorkRequest>(),
            )
        }

        // Switch to TV -> cancels
        modeFlow.value = AppMode.TV
        advanceUntilIdle()
        verify(exactly = 2) {
            workManager.cancelUniqueWork(WorkManagerEpisodeNotificationScheduler.WORK_NAME)
        }
    }

    @Test
    fun `suppresses reactive REPLACE while runWithoutRescheduling is active`() = runTest {
        ongoingHistoryFlow.value = listOf(sampleOngoingItem(animeId = 1))
        val scheduler = createScheduler(this)
        scheduler.start()
        advanceUntilIdle()
        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                WorkManagerEpisodeNotificationScheduler.WORK_NAME,
                ExistingWorkPolicy.KEEP,
                any<OneTimeWorkRequest>(),
            )
        }

        scheduler.runWithoutRescheduling {
            ongoingHistoryFlow.value = listOf(sampleOngoingItem(animeId = 1, availableEpisodes = 6, airedEpisodes = 6))
            advanceUntilIdle()
        }

        verify(exactly = 0) {
            workManager.enqueueUniqueWork(
                WorkManagerEpisodeNotificationScheduler.WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                any<OneTimeWorkRequest>(),
            )
        }
    }

    @Test
    fun `scheduleNext uses APPEND_OR_REPLACE when enabled and cancels when disabled`() = runTest {
        val scheduler = createScheduler(this)

        scheduler.scheduleNext(15.minutes)
        val requestSlot = slot<OneTimeWorkRequest>()
        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                WorkManagerEpisodeNotificationScheduler.WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                capture(requestSlot),
            )
        }
        assertEquals(15.minutes.inWholeMilliseconds, requestSlot.captured.workSpec.initialDelay)

        updateSettings(enabled = false)
        scheduler.scheduleNext(15.minutes)
        verify(exactly = 1) {
            workManager.cancelUniqueWork(WorkManagerEpisodeNotificationScheduler.WORK_NAME)
        }
    }
}
