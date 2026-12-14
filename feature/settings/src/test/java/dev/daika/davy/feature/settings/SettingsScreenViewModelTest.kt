package dev.daika.davy.feature.settings

import dev.daika.davy.core.domain.model.NotificationSettings
import dev.daika.davy.core.domain.usecase.ObserveNotificationSettingsUseCase
import dev.daika.davy.core.domain.usecase.SetAutoNotifyAllOngoingUseCase
import dev.daika.davy.core.domain.usecase.SetNotificationsEnabledUseCase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settingsFlow = MutableStateFlow(NotificationSettings())
    private val observeNotificationSettingsUseCase: ObserveNotificationSettingsUseCase = mockk()
    private val setNotificationsEnabledUseCase: SetNotificationsEnabledUseCase = mockk(relaxed = true)
    private val setAutoNotifyAllOngoingUseCase: SetAutoNotifyAllOngoingUseCase = mockk(relaxed = true)

    @Before
    fun setup() {
        every { observeNotificationSettingsUseCase() } returns settingsFlow
    }

    private fun createViewModel() = SettingsScreenViewModel(
        observeNotificationSettingsUseCase = observeNotificationSettingsUseCase,
        setNotificationsEnabledUseCase = setNotificationsEnabledUseCase,
        setAutoNotifyAllOngoingUseCase = setAutoNotifyAllOngoingUseCase,
    )

    @Test
    fun `uiState reflects notification settings updates`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertFalse(viewModel.uiState.value.notificationsEnabled)
        assertTrue(viewModel.uiState.value.autoNotifyAllOngoing)

        settingsFlow.value = NotificationSettings(enabled = true, autoNotifyAllOngoing = false)
        assertTrue(viewModel.uiState.value.notificationsEnabled)
        assertFalse(viewModel.uiState.value.autoNotifyAllOngoing)
        verify(exactly = 1) { observeNotificationSettingsUseCase() }
    }

    @Test
    fun `setNotificationsEnabled and setAutoNotifyAllOngoing delegate to use cases`() {
        val viewModel = createViewModel()

        viewModel.setNotificationsEnabled(true)
        viewModel.setAutoNotifyAllOngoing(false)

        verify(exactly = 1) { setNotificationsEnabledUseCase(true) }
        verify(exactly = 1) { setAutoNotifyAllOngoingUseCase(false) }
    }
}
