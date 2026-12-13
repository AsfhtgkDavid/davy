package dev.daika.davy.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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

    val uiState: StateFlow<SettingsUiState> = observeNotificationSettingsUseCase()
        .map { settings ->
            SettingsUiState(
                notificationsEnabled = settings.enabled,
                autoNotifyAllOngoing = settings.autoNotifyAllOngoing,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SettingsUiState(
                notificationsEnabled = observeNotificationSettingsUseCase().value.enabled,
                autoNotifyAllOngoing = observeNotificationSettingsUseCase().value.autoNotifyAllOngoing,
            )
        )

    fun setNotificationsEnabled(enabled: Boolean) {
        setNotificationsEnabledUseCase(enabled)
    }

    fun setAutoNotifyAllOngoing(enabled: Boolean) {
        setAutoNotifyAllOngoingUseCase(enabled)
    }
}
