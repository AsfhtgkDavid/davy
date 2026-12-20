package dev.daika.davy.core.data.preference

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.daika.davy.core.domain.repository.OnboardingPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OnboardingPreferences @Inject constructor(
    @ApplicationContext context: Context,
) : OnboardingPreferencesRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _hasSeenSupportDialog = MutableStateFlow(
        prefs.getBoolean(KEY_SUPPORT_DIALOG_SEEN, false)
    )
    override val hasSeenSupportDialog: StateFlow<Boolean> = _hasSeenSupportDialog.asStateFlow()

    override fun markSupportDialogSeen() {
        prefs.edit { putBoolean(KEY_SUPPORT_DIALOG_SEEN, true) }
        _hasSeenSupportDialog.value = true
    }

    companion object {
        internal const val PREFS_NAME = "davy_onboarding_prefs"
        internal const val KEY_SUPPORT_DIALOG_SEEN = "key_support_dialog_seen"
    }
}
