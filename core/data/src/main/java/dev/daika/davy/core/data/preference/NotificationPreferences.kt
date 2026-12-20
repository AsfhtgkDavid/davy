package dev.daika.davy.core.data.preference

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.daika.davy.core.domain.model.NotificationSettings
import dev.daika.davy.core.domain.model.NotificationTrackingConfig
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationPreferences @Inject constructor(
    @ApplicationContext context: Context
) : NotificationPreferencesRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    override val settings: StateFlow<NotificationSettings> = _settings.asStateFlow()

    private val _trackingConfig = MutableStateFlow(
        NotificationTrackingConfig(
            settings = _settings.value,
            mutedAnimeIds = readIdSet(KEY_MUTED_ANIME_IDS),
            enabledAnimeIds = readIdSet(KEY_ENABLED_ANIME_IDS),
        )
    )
    override val trackingConfig: StateFlow<NotificationTrackingConfig> = _trackingConfig.asStateFlow()

    override fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled) }
        updateSettings(_settings.value.copy(enabled = enabled))
    }

    override fun setAutoNotifyAllOngoing(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_AUTO_NOTIFY_ALL, enabled) }
        updateSettings(_settings.value.copy(autoNotifyAllOngoing = enabled))
    }

    override fun observeAnimeNotificationEnabled(animeId: Int): Flow<Boolean> =
        trackingConfig.map { it.isAnimeEnabled(animeId) }.distinctUntilChanged()

    override fun isAnimeNotificationEnabled(animeId: Int): Boolean =
        trackingConfig.value.isAnimeEnabled(animeId)

    override fun setAnimeNotificationEnabled(animeId: Int, enabled: Boolean) {
        val current = _trackingConfig.value
        val newMuted = if (enabled) current.mutedAnimeIds - animeId else current.mutedAnimeIds + animeId
        val newEnabled = if (enabled) current.enabledAnimeIds + animeId else current.enabledAnimeIds - animeId
        updateAnimeNotificationSets(newMuted, newEnabled)
    }

    override fun getLastNotifiedEpisode(animeId: Int): Int =
        prefs.getInt(lastNotifiedKey(animeId), 0)

    override fun setLastNotifiedEpisode(animeId: Int, episode: Int) {
        prefs.edit { putInt(lastNotifiedKey(animeId), episode) }
    }

    override fun clearAnimeNotificationState(animeId: Int) {
        val current = _trackingConfig.value
        val newMuted = current.mutedAnimeIds - animeId
        val newEnabled = current.enabledAnimeIds - animeId
        updateAnimeNotificationSets(newMuted, newEnabled) {
            remove(lastNotifiedKey(animeId))
        }
    }

    private fun updateSettings(updated: NotificationSettings) {
        _settings.value = updated
        _trackingConfig.value = _trackingConfig.value.copy(settings = updated)
    }

    private fun updateAnimeNotificationSets(
        newMuted: Set<Int>,
        newEnabled: Set<Int>,
        extraEdits: SharedPreferences.Editor.() -> Unit = {},
    ) {
        prefs.edit {
            extraEdits()
            putStringSet(KEY_MUTED_ANIME_IDS, newMuted.map(Int::toString).toSet())
            putStringSet(KEY_ENABLED_ANIME_IDS, newEnabled.map(Int::toString).toSet())
        }
        _trackingConfig.value = _trackingConfig.value.copy(
            mutedAnimeIds = newMuted,
            enabledAnimeIds = newEnabled,
        )
    }

    private fun readSettings(): NotificationSettings = NotificationSettings(
        enabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, false),
        autoNotifyAllOngoing = prefs.getBoolean(KEY_AUTO_NOTIFY_ALL, true)
    )

    private fun readIdSet(key: String): Set<Int> =
        prefs.getStringSet(key, emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()

    private fun lastNotifiedKey(animeId: Int): String = "$KEY_LAST_NOTIFIED_PREFIX$animeId"

    companion object {
        internal const val PREFS_NAME = "davy_notification_prefs"
        internal const val KEY_NOTIFICATIONS_ENABLED = "key_notifications_enabled"
        internal const val KEY_AUTO_NOTIFY_ALL = "key_auto_notify_all"
        internal const val KEY_MUTED_ANIME_IDS = "key_muted_anime_ids"
        internal const val KEY_ENABLED_ANIME_IDS = "key_enabled_anime_ids"
        internal const val KEY_LAST_NOTIFIED_PREFIX = "key_last_notified_"
    }
}
