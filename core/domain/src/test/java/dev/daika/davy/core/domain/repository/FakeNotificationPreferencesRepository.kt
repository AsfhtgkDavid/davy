package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.NotificationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

class FakeNotificationPreferencesRepository : NotificationPreferencesRepository {

    private val _settings = MutableStateFlow(NotificationSettings())
    override val settings: StateFlow<NotificationSettings> = _settings.asStateFlow()

    private val muted = MutableStateFlow<Set<Int>>(emptySet())
    private val enabled = MutableStateFlow<Set<Int>>(emptySet())
    private val lastNotified = mutableMapOf<Int, Int>()

    override fun setNotificationsEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(enabled = enabled)
    }

    override fun setAutoNotifyAllOngoing(enabled: Boolean) {
        _settings.value = _settings.value.copy(autoNotifyAllOngoing = enabled)
    }

    override fun observeAnimeNotificationEnabled(animeId: Int): Flow<Boolean> =
        combine(_settings, muted, enabled) { s, m, e ->
            if (s.autoNotifyAllOngoing) animeId !in m else animeId in e
        }.distinctUntilChanged()

    override fun isAnimeNotificationEnabled(animeId: Int): Boolean =
        if (_settings.value.autoNotifyAllOngoing) animeId !in muted.value else animeId in enabled.value

    override fun setAnimeNotificationEnabled(animeId: Int, enabled: Boolean) {
        muted.value = if (enabled) muted.value - animeId else muted.value + animeId
        this.enabled.value = if (enabled) this.enabled.value + animeId else this.enabled.value - animeId
    }

    override fun getLastNotifiedEpisode(animeId: Int): Int = lastNotified[animeId] ?: 0

    override fun setLastNotifiedEpisode(animeId: Int, episode: Int) {
        lastNotified[animeId] = episode
    }

    override fun clearAnimeNotificationState(animeId: Int) {
        muted.value = muted.value - animeId
        enabled.value = enabled.value - animeId
        lastNotified.remove(animeId)
    }
}
