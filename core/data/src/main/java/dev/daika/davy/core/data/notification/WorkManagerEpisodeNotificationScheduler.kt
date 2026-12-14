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
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.notification.EpisodeCheckSchedulePlanner
import dev.daika.davy.core.domain.notification.EpisodeNotificationScheduler
import dev.daika.davy.core.domain.repository.HistoryRepository
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import dev.daika.davy.core.domain.usecase.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration

@Singleton
class WorkManagerEpisodeNotificationScheduler internal constructor(
    private val modePreferences: ModePreferences,
    private val notificationPreferencesRepository: NotificationPreferencesRepository,
    private val historyRepository: HistoryRepository,
    private val schedulePlanner: EpisodeCheckSchedulePlanner,
    @ApplicationScope private val appScope: CoroutineScope,
    private val workManagerProvider: () -> WorkManager,
    private val nowProvider: () -> Long,
) : EpisodeNotificationScheduler {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        modePreferences: ModePreferences,
        notificationPreferencesRepository: NotificationPreferencesRepository,
        historyRepository: HistoryRepository,
        schedulePlanner: EpisodeCheckSchedulePlanner,
        @ApplicationScope appScope: CoroutineScope,
    ) : this(
        modePreferences = modePreferences,
        notificationPreferencesRepository = notificationPreferencesRepository,
        historyRepository = historyRepository,
        schedulePlanner = schedulePlanner,
        appScope = appScope,
        workManagerProvider = { WorkManager.getInstance(context) },
        nowProvider = System::currentTimeMillis,
    )

    private val started = AtomicBoolean(false)
    private val activeWorkerRuns = AtomicInteger(0)

    override fun start() {
        if (!started.compareAndSet(false, true)) return

        appScope.launch {
            var isInitialEmission = true
            combine(
                modePreferences.currentMode,
                notificationPreferencesRepository.trackingConfig,
                historyRepository.observeByStatus(AnimeStatus.ONGOING),
            ) { mode, config, ongoingItems ->
                val shouldSchedule = mode == AppMode.MOBILE && config.settings.enabled
                val trackedItems = if (shouldSchedule) {
                    ongoingItems.filter { config.isAnimeEnabled(it.animeId) }
                } else {
                    emptyList()
                }
                ScheduleSnapshot(
                    shouldSchedule = shouldSchedule,
                    trackedKeys = trackedItems.map { item ->
                        TrackedScheduleKey(
                            animeId = item.animeId,
                            nextEpisodeAtSec = item.nextEpisodeAtSec,
                            availableEpisodes = item.availableEpisodes,
                            airedEpisodes = item.airedEpisodes,
                        )
                    },
                    trackedItems = trackedItems,
                )
            }
                .distinctUntilChangedBy { it.shouldSchedule to it.trackedKeys }
                .collect { snapshot ->
                    val policy = if (isInitialEmission) {
                        isInitialEmission = false
                        ExistingWorkPolicy.KEEP
                    } else {
                        ExistingWorkPolicy.REPLACE
                    }
                    applySnapshot(snapshot, policy)
                }
        }
    }

    override fun isSchedulingEnabled(): Boolean =
        modePreferences.currentMode.value == AppMode.MOBILE &&
            notificationPreferencesRepository.settings.value.enabled

    override suspend fun <T> runWithoutRescheduling(block: suspend () -> T): T {
        activeWorkerRuns.incrementAndGet()
        return try {
            block()
        } finally {
            activeWorkerRuns.decrementAndGet()
        }
    }

    override fun scheduleNext(delay: Duration) {
        if (!isSchedulingEnabled()) {
            cancel()
            return
        }
        enqueueWork(delay, ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    override fun cancel() {
        workManagerProvider().cancelUniqueWork(WORK_NAME)
    }

    private fun applySnapshot(snapshot: ScheduleSnapshot, policy: ExistingWorkPolicy) {
        if (!snapshot.shouldSchedule) {
            cancel()
            return
        }
        if (activeWorkerRuns.get() > 0) return

        val delay = schedulePlanner.computeNextCheckDelay(snapshot.trackedItems, nowProvider())
        if (delay == null) {
            cancel()
        } else {
            enqueueWork(delay, policy)
        }
    }

    private fun enqueueWork(delay: Duration, policy: ExistingWorkPolicy) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<OngoingEpisodeCheckWorker>()
            .setInitialDelay(delay.inWholeMilliseconds, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                BACKOFF_DELAY_MINUTES,
                TimeUnit.MINUTES
            )
            .build()

        workManagerProvider().enqueueUniqueWork(
            WORK_NAME,
            policy,
            request
        )
    }

    private data class TrackedScheduleKey(
        val animeId: Int,
        val nextEpisodeAtSec: Long?,
        val availableEpisodes: Int,
        val airedEpisodes: Int,
    )

    private data class ScheduleSnapshot(
        val shouldSchedule: Boolean,
        val trackedKeys: List<TrackedScheduleKey>,
        val trackedItems: List<WatchHistoryItem>,
    )

    companion object {
        const val WORK_NAME = "davy_ongoing_episode_check"
        private const val BACKOFF_DELAY_MINUTES = 15L
    }
}
