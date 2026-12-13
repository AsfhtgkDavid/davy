package dev.daika.davy.core.domain.notification

interface EpisodeNotificationScheduler {
    fun reschedule()
    fun cancel()
}
