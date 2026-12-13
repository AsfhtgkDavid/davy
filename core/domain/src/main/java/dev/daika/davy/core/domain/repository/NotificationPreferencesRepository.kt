package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.NotificationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface NotificationPreferencesRepository {
    val settings: StateFlow<NotificationSettings>

    fun setNotificationsEnabled(enabled: Boolean)
    fun setAutoNotifyAllOngoing(enabled: Boolean)

    fun observeAnimeNotificationEnabled(animeId: Int): Flow<Boolean>
    fun isAnimeNotificationEnabled(animeId: Int): Boolean
    fun setAnimeNotificationEnabled(animeId: Int, enabled: Boolean)

    fun getLastNotifiedEpisode(animeId: Int): Int
    fun setLastNotifiedEpisode(animeId: Int, episode: Int)
    fun clearAnimeNotificationState(animeId: Int)
}
