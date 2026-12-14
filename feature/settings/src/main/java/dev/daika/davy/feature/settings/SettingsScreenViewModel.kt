package dev.daika.davy.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.NotificationSettings
import dev.daika.davy.core.domain.usecase.ObserveNotificationSettingsUseCase
import dev.daika.davy.core.domain.usecase.SetAutoNotifyAllOngoingUseCase
import dev.daika.davy.core.domain.usecase.SetNotificationsEnabledUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
object SettingsScreenDestination

data class SettingsUiState(
    val notificationsEnabled: Boolean = false,
    val autoNotifyAllOngoing: Boolean = true,
)

@HiltViewModel
class SettingsScreenViewModel @Inject constructor(
    observeNotificationSettingsUseCase: ObserveNotificationSettingsUseCase,
    private val setNotificationsEnabledUseCase: SetNotificationsEnabledUseCase,
    private val setAutoNotifyAllOngoingUseCase: SetAutoNotifyAllOngoingUseCase,
) : ViewModel() {

    private val settingsFlow = observeNotificationSettingsUseCase()

    val uiState: StateFlow<SettingsUiState> = settingsFlow
        .map { it.toUiState() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = settingsFlow.value.toUiState(),
        )

    fun setNotificationsEnabled(enabled: Boolean) {
        setNotificationsEnabledUseCase(enabled)
    }

    fun setAutoNotifyAllOngoing(enabled: Boolean) {
        setAutoNotifyAllOngoingUseCase(enabled)
    }

    private fun NotificationSettings.toUiState() = SettingsUiState(
        notificationsEnabled = enabled,
        autoNotifyAllOngoing = autoNotifyAllOngoing,
    )
}
