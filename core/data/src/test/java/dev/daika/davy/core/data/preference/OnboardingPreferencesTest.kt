package dev.daika.davy.core.data.preference

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OnboardingPreferencesTest {

    private val context: Context = mockk()
    private val sharedPreferences: SharedPreferences = mockk()
    private val editor: SharedPreferences.Editor = mockk(relaxed = true)

    @Before
    fun setup() {
        every {
            context.getSharedPreferences(OnboardingPreferences.PREFS_NAME, Context.MODE_PRIVATE)
        } returns sharedPreferences
        every { sharedPreferences.edit() } returns editor
        every { editor.putBoolean(any(), any()) } returns editor
        every {
            sharedPreferences.getBoolean(OnboardingPreferences.KEY_SUPPORT_DIALOG_SEEN, false)
        } returns false
    }

    @Test
    fun `defaults to support dialog not seen`() {
        val prefs = OnboardingPreferences(context)
        assertFalse(prefs.hasSeenSupportDialog.value)
    }

    @Test
    fun `reads persisted seen flag on initialization`() {
        every {
            sharedPreferences.getBoolean(OnboardingPreferences.KEY_SUPPORT_DIALOG_SEEN, false)
        } returns true

        val prefs = OnboardingPreferences(context)
        assertTrue(prefs.hasSeenSupportDialog.value)
    }

    @Test
    fun `markSupportDialogSeen updates state and persists`() {
        val prefs = OnboardingPreferences(context)

        prefs.markSupportDialogSeen()

        assertTrue(prefs.hasSeenSupportDialog.value)
        verify { editor.putBoolean(OnboardingPreferences.KEY_SUPPORT_DIALOG_SEEN, true) }
        verify { editor.apply() }
    }
}
