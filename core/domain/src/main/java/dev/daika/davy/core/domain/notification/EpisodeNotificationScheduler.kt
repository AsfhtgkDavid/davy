package dev.daika.davy.core.domain.notification

import kotlin.time.Duration

interface EpisodeNotificationScheduler {
    fun start()
    fun isSchedulingEnabled(): Boolean
    suspend fun <T> runWithoutRescheduling(block: suspend () -> T): T
    fun scheduleNext(delay: Duration)
    fun cancel()
}
