package dev.daika.davy.core.data.notification

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.daika.davy.core.data.preference.ModePreferences
import dev.daika.davy.core.domain.model.AppMode
import dev.daika.davy.core.domain.notification.EpisodeNotifier
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import dev.daika.davy.core.domain.usecase.CheckOngoingEpisodesUseCase

class OngoingEpisodeCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WorkerEntryPoint {
        fun modePreferences(): ModePreferences
        fun notificationPreferencesRepository(): NotificationPreferencesRepository
        fun checkOngoingEpisodesUseCase(): CheckOngoingEpisodesUseCase
        fun episodeNotifier(): EpisodeNotifier
        fun scheduler(): WorkManagerEpisodeNotificationScheduler
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            WorkerEntryPoint::class.java
        )

        val isMobile = entryPoint.modePreferences().getSavedMode() == AppMode.MOBILE
        val isEnabled = entryPoint.notificationPreferencesRepository().settings.value.enabled
        if (!isMobile || !isEnabled) {
            entryPoint.scheduler().cancel()
            return Result.success()
        }

        val checkResult = entryPoint.checkOngoingEpisodesUseCase().invoke()
        val notifier = entryPoint.episodeNotifier()
        for (release in checkResult.newReleases) {
            try {
                notifier.notifyNewEpisode(release)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to post notification for anime ${release.animeId}", e)
            }
        }

        if (checkResult.hadErrors && checkResult.newReleases.isEmpty() && runAttemptCount < MAX_RETRY_ATTEMPTS) {
            return Result.retry()
        }

        val nextDelay = checkResult.nextCheckDelayMs
        if (nextDelay != null) {
            entryPoint.scheduler().scheduleNextFromWorker(nextDelay)
        }

        return Result.success()
    }

    companion object {
        private const val TAG = "OngoingEpisodeWorker"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
