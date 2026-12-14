package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.NotificationSettings
import dev.daika.davy.core.domain.model.NotificationTrackingConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class FakeNotificationPreferencesRepository : NotificationPreferencesRepository {

    private val _settings = MutableStateFlow(NotificationSettings())
    override val settings: StateFlow<NotificationSettings> = _settings.asStateFlow()

    private val _trackingConfig = MutableStateFlow(NotificationTrackingConfig())
    override val trackingConfig: StateFlow<NotificationTrackingConfig> = _trackingConfig.asStateFlow()

    private val lastNotified = mutableMapOf<Int, Int>()

    override fun setNotificationsEnabled(enabled: Boolean) {
        updateSettings(_settings.value.copy(enabled = enabled))
    }

    override fun setAutoNotifyAllOngoing(enabled: Boolean) {
        updateSettings(_settings.value.copy(autoNotifyAllOngoing = enabled))
    }

    override fun observeAnimeNotificationEnabled(animeId: Int): Flow<Boolean> =
        trackingConfig.map { it.isAnimeEnabled(animeId) }.distinctUntilChanged()

    override fun isAnimeNotificationEnabled(animeId: Int): Boolean =
        trackingConfig.value.isAnimeEnabled(animeId)

    override fun setAnimeNotificationEnabled(animeId: Int, enabled: Boolean) {
        val current = _trackingConfig.value
        _trackingConfig.value = current.copy(
            mutedAnimeIds = if (enabled) current.mutedAnimeIds - animeId else current.mutedAnimeIds + animeId,
            enabledAnimeIds = if (enabled) current.enabledAnimeIds + animeId else current.enabledAnimeIds - animeId,
        )
    }

    override fun getLastNotifiedEpisode(animeId: Int): Int = lastNotified[animeId] ?: 0

    override fun setLastNotifiedEpisode(animeId: Int, episode: Int) {
        lastNotified[animeId] = episode
    }

    override fun clearAnimeNotificationState(animeId: Int) {
        val current = _trackingConfig.value
        _trackingConfig.value = current.copy(
            mutedAnimeIds = current.mutedAnimeIds - animeId,
            enabledAnimeIds = current.enabledAnimeIds - animeId,
        )
        lastNotified.remove(animeId)
    }

    private fun updateSettings(updated: NotificationSettings) {
        _settings.value = updated
        _trackingConfig.value = _trackingConfig.value.copy(settings = updated)
    }
}
