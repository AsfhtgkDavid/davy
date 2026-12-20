package dev.daika.davy.core.data.notification

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.daika.davy.core.domain.notification.EpisodeNotificationScheduler
import dev.daika.davy.core.domain.notification.EpisodeNotifier
import dev.daika.davy.core.domain.usecase.CheckOngoingEpisodesUseCase
import kotlin.coroutines.cancellation.CancellationException

class OngoingEpisodeCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WorkerEntryPoint {
        fun checkOngoingEpisodesUseCase(): CheckOngoingEpisodesUseCase
        fun episodeNotifier(): EpisodeNotifier
        fun scheduler(): EpisodeNotificationScheduler
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            WorkerEntryPoint::class.java
        )
        val scheduler = entryPoint.scheduler()

        if (!scheduler.isSchedulingEnabled()) {
            scheduler.cancel()
            return Result.success()
        }

        val checkResult = scheduler.runWithoutRescheduling {
            entryPoint.checkOngoingEpisodesUseCase().invoke()
        }

        val notifier = entryPoint.episodeNotifier()
        for (release in checkResult.newReleases) {
            try {
                notifier.notifyNewEpisode(release)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Log.w(TAG, "Failed to post notification for anime ${release.animeId}", e)
            }
        }

        if (checkResult.hadErrors && checkResult.newReleases.isEmpty() && runAttemptCount < MAX_RETRY_ATTEMPTS) {
            return Result.retry()
        }

        checkResult.nextCheckDelay?.let(scheduler::scheduleNext)

        return Result.success()
    }

    companion object {
        private const val TAG = "OngoingEpisodeWorker"
        internal const val MAX_RETRY_ATTEMPTS = 3
    }
}
