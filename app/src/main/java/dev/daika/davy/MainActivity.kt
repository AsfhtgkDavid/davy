package dev.daika.davy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.daika.davy.core.data.preference.ModePreferences
import dev.daika.davy.core.domain.repository.OnboardingPreferencesRepository
import dev.daika.davy.navigation.AppNavigation
import dev.daika.davy.notification.AndroidEpisodeNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var modePreferences: ModePreferences

    @Inject
    lateinit var onboardingPreferencesRepository: OnboardingPreferencesRepository

    private val pendingAnimeId = MutableStateFlow<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractAnimeId(intent)?.let { pendingAnimeId.value = it }

        setContent {
            val targetAnimeId by pendingAnimeId.collectAsStateWithLifecycle()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF111318))
            ) {
                AppNavigation(
                    modePreferences = modePreferences,
                    onboardingPreferencesRepository = onboardingPreferencesRepository,
                    pendingAnimeId = targetAnimeId,
                    onPendingAnimeConsumed = { pendingAnimeId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractAnimeId(intent)?.let { pendingAnimeId.value = it }
    }

    private fun extractAnimeId(intent: Intent?): Int? {
        val animeId = intent?.getIntExtra(AndroidEpisodeNotifier.EXTRA_ANIME_ID, -1) ?: -1
        return animeId.takeIf { it > 0 }
    }
}