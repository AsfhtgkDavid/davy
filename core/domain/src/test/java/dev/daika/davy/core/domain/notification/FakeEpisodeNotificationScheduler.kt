package dev.daika.davy.core.domain.notification

class FakeEpisodeNotificationScheduler : EpisodeNotificationScheduler {
    var rescheduleCount = 0
    var cancelCount = 0

    override fun reschedule() {
        rescheduleCount++
    }

    override fun cancel() {
        cancelCount++
    }
}
