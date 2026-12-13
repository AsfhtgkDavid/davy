package dev.daika.davy.core.data.preference

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.daika.davy.core.domain.model.NotificationSettings
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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

    private val _mutedAnimeIds = MutableStateFlow(readIdSet(KEY_MUTED_ANIME_IDS))
    private val _enabledAnimeIds = MutableStateFlow(readIdSet(KEY_ENABLED_ANIME_IDS))

    override fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(enabled = enabled)
    }

    override fun setAutoNotifyAllOngoing(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_NOTIFY_ALL, enabled).apply()
        _settings.value = _settings.value.copy(autoNotifyAllOngoing = enabled)
    }

    override fun observeAnimeNotificationEnabled(animeId: Int): Flow<Boolean> =
        combine(_settings, _mutedAnimeIds, _enabledAnimeIds) { currentSettings, muted, enabled ->
            if (currentSettings.autoNotifyAllOngoing) {
                animeId !in muted
            } else {
                animeId in enabled
            }
        }.distinctUntilChanged()

    override fun isAnimeNotificationEnabled(animeId: Int): Boolean {
        return if (_settings.value.autoNotifyAllOngoing) {
            animeId !in _mutedAnimeIds.value
        } else {
            animeId in _enabledAnimeIds.value
        }
    }

    override fun setAnimeNotificationEnabled(animeId: Int, enabled: Boolean) {
        val newMuted = if (enabled) _mutedAnimeIds.value - animeId else _mutedAnimeIds.value + animeId
        val newEnabled = if (enabled) _enabledAnimeIds.value + animeId else _enabledAnimeIds.value - animeId
        prefs.edit()
            .putStringSet(KEY_MUTED_ANIME_IDS, newMuted.map { it.toString() }.toSet())
            .putStringSet(KEY_ENABLED_ANIME_IDS, newEnabled.map { it.toString() }.toSet())
            .apply()
        _mutedAnimeIds.value = newMuted
        _enabledAnimeIds.value = newEnabled
    }

    override fun getLastNotifiedEpisode(animeId: Int): Int =
        prefs.getInt(lastNotifiedKey(animeId), 0)

    override fun setLastNotifiedEpisode(animeId: Int, episode: Int) {
        prefs.edit().putInt(lastNotifiedKey(animeId), episode).apply()
    }

    override fun clearAnimeNotificationState(animeId: Int) {
        val newMuted = _mutedAnimeIds.value - animeId
        val newEnabled = _enabledAnimeIds.value - animeId
        prefs.edit()
            .remove(lastNotifiedKey(animeId))
            .putStringSet(KEY_MUTED_ANIME_IDS, newMuted.map { it.toString() }.toSet())
            .putStringSet(KEY_ENABLED_ANIME_IDS, newEnabled.map { it.toString() }.toSet())
            .apply()
        _mutedAnimeIds.value = newMuted
        _enabledAnimeIds.value = newEnabled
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
