package dev.daika.davy.core.data.notification

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.daika.davy.core.data.preference.ModePreferences
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AppMode
import dev.daika.davy.core.domain.notification.EpisodeCheckSchedulePlanner
import dev.daika.davy.core.domain.notification.EpisodeNotificationScheduler
import dev.daika.davy.core.domain.repository.HistoryRepository
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import dev.daika.davy.core.domain.usecase.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerEpisodeNotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modePreferences: ModePreferences,
    private val notificationPreferencesRepository: NotificationPreferencesRepository,
    private val historyRepository: HistoryRepository,
    private val schedulePlanner: EpisodeCheckSchedulePlanner,
    @ApplicationScope private val appScope: CoroutineScope,
) : EpisodeNotificationScheduler {

    override fun reschedule() {
        appScope.launch {
            if (!shouldSchedule()) {
                cancel()
                return@launch
            }

            val ongoing = historyRepository.getByStatus(AnimeStatus.ONGOING)
                .filter { notificationPreferencesRepository.isAnimeNotificationEnabled(it.animeId) }
            val delayMs = schedulePlanner.computeNextCheckDelayMs(ongoing)
            if (delayMs == null) {
                cancel()
            } else {
                enqueueWork(delayMs, ExistingWorkPolicy.REPLACE)
            }
        }
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    internal fun scheduleNextFromWorker(delayMs: Long) {
        enqueueWork(delayMs, ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    private fun shouldSchedule(): Boolean {
        return modePreferences.getSavedMode() == AppMode.MOBILE &&
            notificationPreferencesRepository.settings.value.enabled
    }

    private fun enqueueWork(delayMs: Long, policy: ExistingWorkPolicy) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<OngoingEpisodeCheckWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                BACKOFF_DELAY_MINUTES,
                TimeUnit.MINUTES
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            policy,
            request
        )
    }

    companion object {
        const val WORK_NAME = "davy_ongoing_episode_check"
        private const val BACKOFF_DELAY_MINUTES = 15L
    }
}
