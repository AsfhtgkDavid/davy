package dev.daika.davy.core.data.notification

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors
import dev.daika.davy.core.domain.model.NewEpisodeRelease
import dev.daika.davy.core.domain.notification.EpisodeNotificationScheduler
import dev.daika.davy.core.domain.notification.EpisodeNotifier
import dev.daika.davy.core.domain.usecase.CheckOngoingEpisodesUseCase
import dev.daika.davy.core.domain.usecase.OngoingEpisodesCheckResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class OngoingEpisodeCheckWorkerTest {

    private val context: Context = mockk(relaxed = true)
    private val workerParams: WorkerParameters = mockk(relaxed = true)
    private val entryPoint: OngoingEpisodeCheckWorker.WorkerEntryPoint = mockk()
    private val checkOngoingEpisodesUseCase: CheckOngoingEpisodesUseCase = mockk()
    private val episodeNotifier: EpisodeNotifier = mockk(relaxed = true)
    private val scheduler: EpisodeNotificationScheduler = mockk(relaxed = true)

    @Before
    fun setup() {
        mockkStatic(EntryPointAccessors::class)
        every {
            EntryPointAccessors.fromApplication(
                any<Context>(),
                OngoingEpisodeCheckWorker.WorkerEntryPoint::class.java,
            )
        } returns entryPoint
        every { entryPoint.checkOngoingEpisodesUseCase() } returns checkOngoingEpisodesUseCase
        every { entryPoint.episodeNotifier() } returns episodeNotifier
        every { entryPoint.scheduler() } returns scheduler
        every { scheduler.isSchedulingEnabled() } returns true
        coEvery { scheduler.runWithoutRescheduling(any<suspend () -> OngoingEpisodesCheckResult>()) } coAnswers {
            val block = firstArg<suspend () -> OngoingEpisodesCheckResult>()
            block()
        }
        every { workerParams.runAttemptCount } returns 0
    }

    @After
    fun tearDown() {
        unmockkStatic(EntryPointAccessors::class)
    }

    private fun createWorker() = OngoingEpisodeCheckWorker(context, workerParams)

    @Test
    fun `cancels and returns success when scheduling is disabled`() = runTest {
        every { scheduler.isSchedulingEnabled() } returns false

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        verify(exactly = 1) { scheduler.cancel() }
        coVerify(exactly = 0) { checkOngoingEpisodesUseCase.invoke(any()) }
    }

    @Test
    fun `notifies all releases and schedules next delay`() = runTest {
        val release1 = NewEpisodeRelease(1, "Frieren", "p1.jpg", 5, 6)
        val release2 = NewEpisodeRelease(2, "Dandadan", "p2.jpg", 2, 3)
        coEvery { checkOngoingEpisodesUseCase.invoke(any()) } returns OngoingEpisodesCheckResult(
            newReleases = listOf(release1, release2),
            nextCheckDelay = 30.minutes,
            hadErrors = false,
        )

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        coVerify(exactly = 1) { episodeNotifier.notifyNewEpisode(release1) }
        coVerify(exactly = 1) { episodeNotifier.notifyNewEpisode(release2) }
        verify(exactly = 1) { scheduler.scheduleNext(30.minutes) }
    }

    @Test
    fun `continues notifying remaining releases if one notification throws`() = runTest {
        val release1 = NewEpisodeRelease(1, "Frieren", "p1.jpg", 5, 6)
        val release2 = NewEpisodeRelease(2, "Dandadan", "p2.jpg", 2, 3)
        coEvery { checkOngoingEpisodesUseCase.invoke(any()) } returns OngoingEpisodesCheckResult(
            newReleases = listOf(release1, release2),
            nextCheckDelay = 15.minutes,
            hadErrors = false,
        )
        coEvery { episodeNotifier.notifyNewEpisode(release1) } throws RuntimeException("notify failed")

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        coVerify(exactly = 1) { episodeNotifier.notifyNewEpisode(release2) }
        verify(exactly = 1) { scheduler.scheduleNext(15.minutes) }
    }

    @Test
    fun `retries when check had errors, no releases, and under retry limit`() = runTest {
        every { workerParams.runAttemptCount } returns 1
        coEvery { checkOngoingEpisodesUseCase.invoke(any()) } returns OngoingEpisodesCheckResult(
            newReleases = emptyList(),
            nextCheckDelay = 10.minutes,
            hadErrors = true,
        )

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        verify(exactly = 0) { scheduler.scheduleNext(any()) }
    }

    @Test
    fun `does not retry once retry limit reached and schedules next delay`() = runTest {
        every { workerParams.runAttemptCount } returns OngoingEpisodeCheckWorker.MAX_RETRY_ATTEMPTS
        coEvery { checkOngoingEpisodesUseCase.invoke(any()) } returns OngoingEpisodesCheckResult(
            newReleases = emptyList(),
            nextCheckDelay = 60.minutes,
            hadErrors = true,
        )

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        verify(exactly = 1) { scheduler.scheduleNext(60.minutes) }
    }

    @Test
    fun `does not schedule next when nextCheckDelay is null`() = runTest {
        coEvery { checkOngoingEpisodesUseCase.invoke(any()) } returns OngoingEpisodesCheckResult(
            newReleases = emptyList(),
            nextCheckDelay = null,
            hadErrors = false,
        )

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        verify(exactly = 0) { scheduler.scheduleNext(any()) }
    }
}
