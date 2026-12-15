package dev.daika.davy.core.domain.repository

import kotlinx.coroutines.flow.StateFlow

interface OnboardingPreferencesRepository {
    val hasSeenSupportDialog: StateFlow<Boolean>
    fun markSupportDialogSeen()
}
