package dev.daika.davy.core.data.preference

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationPreferencesTest {

    private val context: Context = mockk()
    private val sharedPreferences: SharedPreferences = mockk()
    private val editor: SharedPreferences.Editor = mockk(relaxed = true)

    @Before
    fun setup() {
        every {
            context.getSharedPreferences(NotificationPreferences.PREFS_NAME, Context.MODE_PRIVATE)
        } returns sharedPreferences
        every { sharedPreferences.edit() } returns editor
        every { editor.putBoolean(any(), any()) } returns editor
        every { editor.putStringSet(any(), any()) } returns editor
        every { editor.putInt(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every {
            sharedPreferences.getBoolean(NotificationPreferences.KEY_NOTIFICATIONS_ENABLED, false)
        } returns false
        every {
            sharedPreferences.getBoolean(NotificationPreferences.KEY_AUTO_NOTIFY_ALL, true)
        } returns true
        every {
            sharedPreferences.getStringSet(NotificationPreferences.KEY_MUTED_ANIME_IDS, emptySet())
        } returns emptySet()
        every {
            sharedPreferences.getStringSet(NotificationPreferences.KEY_ENABLED_ANIME_IDS, emptySet())
        } returns emptySet()
    }

    @Test
    fun `defaults have notifications disabled and autoNotifyAllOngoing enabled`() {
        val prefs = NotificationPreferences(context)
        assertFalse(prefs.settings.value.enabled)
        assertTrue(prefs.settings.value.autoNotifyAllOngoing)
        assertTrue(prefs.isAnimeNotificationEnabled(10))
    }

    @Test
    fun `setNotificationsEnabled and setAutoNotifyAllOngoing update state and persist`() {
        val prefs = NotificationPreferences(context)

        prefs.setNotificationsEnabled(true)
        assertTrue(prefs.settings.value.enabled)
        verify { editor.putBoolean(NotificationPreferences.KEY_NOTIFICATIONS_ENABLED, true) }

        prefs.setAutoNotifyAllOngoing(false)
        assertFalse(prefs.settings.value.autoNotifyAllOngoing)
        verify { editor.putBoolean(NotificationPreferences.KEY_AUTO_NOTIFY_ALL, false) }
    }

    @Test
    fun `per-anime toggle respects autoNotifyAllOngoing mode`() = runTest {
        val prefs = NotificationPreferences(context)

        // auto = true: enabled by default, can mute
        assertTrue(prefs.observeAnimeNotificationEnabled(7).first())
        prefs.setAnimeNotificationEnabled(7, false)
        assertFalse(prefs.isAnimeNotificationEnabled(7))
        assertFalse(prefs.observeAnimeNotificationEnabled(7).first())

        // auto = false: disabled by default, can explicitly enable
        prefs.setAutoNotifyAllOngoing(false)
        assertFalse(prefs.isAnimeNotificationEnabled(99))
        prefs.setAnimeNotificationEnabled(99, true)
        assertTrue(prefs.isAnimeNotificationEnabled(99))
        assertTrue(prefs.observeAnimeNotificationEnabled(99).first())
    }

    @Test
    fun `lastNotifiedEpisode and clearAnimeNotificationState delegate to SharedPreferences`() {
        every { sharedPreferences.getInt("key_last_notified_5", 0) } returns 8
        val prefs = NotificationPreferences(context)

        assertEquals(8, prefs.getLastNotifiedEpisode(5))

        prefs.setLastNotifiedEpisode(5, 9)
        verify { editor.putInt("key_last_notified_5", 9) }

        prefs.setAnimeNotificationEnabled(5, false)
        prefs.clearAnimeNotificationState(5)
        verify { editor.remove("key_last_notified_5") }
        assertTrue(prefs.isAnimeNotificationEnabled(5))
        assertTrue(prefs.trackingConfig.value.mutedAnimeIds.isEmpty())
        assertTrue(prefs.trackingConfig.value.enabledAnimeIds.isEmpty())
    }
}
