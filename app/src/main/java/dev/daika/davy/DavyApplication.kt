package dev.daika.davy

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import dev.daika.davy.core.domain.notification.EpisodeNotificationScheduler
import dev.daika.davy.core.domain.notification.EpisodeNotifier
import javax.inject.Inject

@HiltAndroidApp
class DavyApplication : Application() {

    @Inject
    lateinit var episodeNotifier: EpisodeNotifier

    @Inject
    lateinit var episodeNotificationScheduler: EpisodeNotificationScheduler

    override fun onCreate() {
        super.onCreate()
        episodeNotifier.ensureChannel()
        episodeNotificationScheduler.reschedule()
    }
}