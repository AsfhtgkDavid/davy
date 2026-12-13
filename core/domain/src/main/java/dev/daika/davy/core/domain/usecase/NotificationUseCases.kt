package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.NotificationSettings
import dev.daika.davy.core.domain.notification.EpisodeNotificationScheduler
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObserveNotificationSettingsUseCase @Inject constructor(
    private val repository: NotificationPreferencesRepository
) {
    operator fun invoke(): StateFlow<NotificationSettings> = repository.settings
}

class SetNotificationsEnabledUseCase @Inject constructor(
    private val repository: NotificationPreferencesRepository,
    private val scheduler: EpisodeNotificationScheduler
) {
    operator fun invoke(enabled: Boolean) {
        repository.setNotificationsEnabled(enabled)
        if (enabled) {
            scheduler.reschedule()
        } else {
            scheduler.cancel()
        }
    }
}

class SetAutoNotifyAllOngoingUseCase @Inject constructor(
    private val repository: NotificationPreferencesRepository,
    private val scheduler: EpisodeNotificationScheduler
) {
    operator fun invoke(enabled: Boolean) {
        repository.setAutoNotifyAllOngoing(enabled)
        scheduler.reschedule()
    }
}

class ObserveAnimeNotificationEnabledUseCase @Inject constructor(
    private val repository: NotificationPreferencesRepository
) {
    operator fun invoke(animeId: Int): Flow<Boolean> =
        repository.observeAnimeNotificationEnabled(animeId)
}

class SetAnimeNotificationEnabledUseCase @Inject constructor(
    private val repository: NotificationPreferencesRepository,
    private val scheduler: EpisodeNotificationScheduler
) {
    operator fun invoke(animeId: Int, enabled: Boolean) {
        repository.setAnimeNotificationEnabled(animeId, enabled)
        scheduler.reschedule()
    }
}
