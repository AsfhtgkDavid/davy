package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.repository.FakeNotificationPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationUseCasesTest {

    private lateinit var prefs: FakeNotificationPreferencesRepository

    @Before
    fun setup() {
        prefs = FakeNotificationPreferencesRepository()
    }

    @Test
    fun `SetNotificationsEnabledUseCase updates enabled setting`() {
        val useCase = SetNotificationsEnabledUseCase(prefs)

        useCase(true)
        assertTrue(prefs.settings.value.enabled)

        useCase(false)
        assertFalse(prefs.settings.value.enabled)
    }

    @Test
    fun `SetAutoNotifyAllOngoingUseCase updates autoNotifyAllOngoing setting`() {
        val useCase = SetAutoNotifyAllOngoingUseCase(prefs)

        useCase(false)
        assertFalse(prefs.settings.value.autoNotifyAllOngoing)

        useCase(true)
        assertTrue(prefs.settings.value.autoNotifyAllOngoing)
    }

    @Test
    fun `ObserveAndSetAnimeNotificationEnabledUseCase toggle per-anime preference`() = runTest {
        val observe = ObserveAnimeNotificationEnabledUseCase(prefs)
        val set = SetAnimeNotificationEnabledUseCase(prefs)

        assertTrue(observe(42).first())

        set(42, false)
        assertFalse(observe(42).first())

        set(42, true)
        assertTrue(observe(42).first())
    }
}
