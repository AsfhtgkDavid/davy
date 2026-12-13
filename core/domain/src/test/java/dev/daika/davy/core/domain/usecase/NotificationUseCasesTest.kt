package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.notification.FakeEpisodeNotificationScheduler
import dev.daika.davy.core.domain.repository.FakeNotificationPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationUseCasesTest {

    private lateinit var prefs: FakeNotificationPreferencesRepository
    private lateinit var scheduler: FakeEpisodeNotificationScheduler

    @Before
    fun setup() {
        prefs = FakeNotificationPreferencesRepository()
        scheduler = FakeEpisodeNotificationScheduler()
    }

    @Test
    fun `SetNotificationsEnabledUseCase updates setting and schedules or cancels`() {
        val useCase = SetNotificationsEnabledUseCase(prefs, scheduler)

        useCase(true)
        assertTrue(prefs.settings.value.enabled)
        assertEquals(1, scheduler.rescheduleCount)
        assertEquals(0, scheduler.cancelCount)

        useCase(false)
        assertFalse(prefs.settings.value.enabled)
        assertEquals(1, scheduler.rescheduleCount)
        assertEquals(1, scheduler.cancelCount)
    }

    @Test
    fun `SetAutoNotifyAllOngoingUseCase updates setting and reschedules`() {
        val useCase = SetAutoNotifyAllOngoingUseCase(prefs, scheduler)

        useCase(false)
        assertFalse(prefs.settings.value.autoNotifyAllOngoing)
        assertEquals(1, scheduler.rescheduleCount)
    }

    @Test
    fun `ObserveAndSetAnimeNotificationEnabledUseCase toggle per-anime preference and reschedule`() = runTest {
        val observe = ObserveAnimeNotificationEnabledUseCase(prefs)
        val set = SetAnimeNotificationEnabledUseCase(prefs, scheduler)

        assertTrue(observe(42).first())

        set(42, false)
        assertFalse(observe(42).first())
        assertEquals(1, scheduler.rescheduleCount)

        set(42, true)
        assertTrue(observe(42).first())
        assertEquals(2, scheduler.rescheduleCount)
    }
}
