package dev.daika.davy.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.daika.davy.core.data.preference.ModePreferences
import dev.daika.davy.core.domain.model.AppMode
import dev.daika.davy.core.domain.repository.OnboardingPreferencesRepository
import dev.daika.davy.core.ui.component.MobileSupportWelcomeDialog
import dev.daika.davy.core.ui.component.TvSupportWelcomeDialog
import dev.daika.davy.core.ui.theme.DavyMobileTheme
import dev.daika.davy.core.ui.theme.DavyTvTheme
import dev.daika.davy.feature.details.AnimeDetailsScreenDestination
import dev.daika.davy.feature.details.ui.mobile.MobileAnimeDetailsScreen
import dev.daika.davy.feature.details.ui.tv.TvAnimeDetailsScreen
import dev.daika.davy.feature.history.HistoryScreenDestination
import dev.daika.davy.feature.history.ui.mobile.MobileHistoryScreen
import dev.daika.davy.feature.home.HomeScreenDestination
import dev.daika.davy.feature.home.ui.mobile.MobileHomeScreen
import dev.daika.davy.feature.home.ui.tv.TvHomeScreen
import dev.daika.davy.feature.modeselection.ui.ModeSelectionScreen
import dev.daika.davy.feature.player.PlayerScreenDestination
import dev.daika.davy.feature.player.ui.mobile.MobilePlayerScreen
import dev.daika.davy.feature.player.ui.tv.TvPlayerScreen
import dev.daika.davy.feature.search.SearchScreenDestination
import dev.daika.davy.feature.search.ui.mobile.MobileSearchScreen
import dev.daika.davy.feature.search.ui.tv.TvSearchScreen
import dev.daika.davy.feature.settings.SettingsScreenDestination
import dev.daika.davy.feature.settings.ui.mobile.MobileSettingsScreen
import dev.daika.davy.feature.settings.ui.tv.TvSettingsScreen

@Composable
fun AppNavigation(
    modePreferences: ModePreferences,
    onboardingPreferencesRepository: OnboardingPreferencesRepository,
    pendingAnimeId: Int? = null,
    onPendingAnimeConsumed: () -> Unit = {},
) {
    val activeMode by modePreferences.currentMode.collectAsStateWithLifecycle()
    val hasSeenSupportDialog by onboardingPreferencesRepository.hasSeenSupportDialog.collectAsStateWithLifecycle()
    var suppressWelcomeForDeepLink by remember { mutableStateOf(pendingAnimeId != null) }

    LaunchedEffect(pendingAnimeId) {
        if (pendingAnimeId != null) {
            suppressWelcomeForDeepLink = true
        }
    }

    when (activeMode) {
        AppMode.TV -> {
            DavyTvTheme {
                TvNavGraph(
                    onSwitchMode = {
                        modePreferences.setAppMode(AppMode.MOBILE)
                    }
                )
                if (!hasSeenSupportDialog && !suppressWelcomeForDeepLink) {
                    TvSupportWelcomeDialog(
                        onDismiss = {
                            onboardingPreferencesRepository.markSupportDialogSeen()
                        }
                    )
                }
            }
        }

        AppMode.MOBILE -> {
            DavyMobileTheme {
                MobileNavGraph(
                    pendingAnimeId = pendingAnimeId,
                    onPendingAnimeConsumed = onPendingAnimeConsumed,
                    onSwitchMode = {
                        modePreferences.setAppMode(AppMode.TV)
                    }
                )
                if (!hasSeenSupportDialog && !suppressWelcomeForDeepLink) {
                    MobileSupportWelcomeDialog(
                        onDismiss = {
                            onboardingPreferencesRepository.markSupportDialogSeen()
                        }
                    )
                }
            }
        }

        null -> {
            DavyMobileTheme {
                ModeSelectionScreen(
                    onModeConfirmed = { selectedMode ->
                        modePreferences.setAppMode(selectedMode)
                    }
                )
            }
        }
    }
}

@Composable
private fun TvNavGraph(
    onSwitchMode: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = HomeScreenDestination
    ) {
        composable<HomeScreenDestination> {
            TvHomeScreen(
                onAnimeSelected = { anime ->
                    navController.navigate(AnimeDetailsScreenDestination(anime.id))
                },
                onSearchClicked = {
                    navController.navigate(SearchScreenDestination)
                },
                onSwitchModeClicked = onSwitchMode,
                onSettingsClicked = {
                    navController.navigate(SettingsScreenDestination)
                }
            )
        }
        composable<AnimeDetailsScreenDestination> {
            TvAnimeDetailsScreen(
                onEpisodeSelected = { animeId, episodeId ->
                    navController.navigate(PlayerScreenDestination(animeId, episodeId))
                },
                onAnotherAnimeSelected = { anime ->
                    navController.navigate(AnimeDetailsScreenDestination(anime.id))
                }
            )
        }
        composable<PlayerScreenDestination> {
            TvPlayerScreen(
                onBackPressed = { navController.popBackStack() }
            )
        }
        composable<SearchScreenDestination> {
            TvSearchScreen(
                onAnimeSelected = { anime ->
                    navController.navigate(AnimeDetailsScreenDestination(anime.id))
                }
            )
        }
        composable<SettingsScreenDestination> {
            TvSettingsScreen(
                onSwitchModeClicked = onSwitchMode
            )
        }
    }
}

@Composable
private fun MobileNavGraph(
    pendingAnimeId: Int?,
    onPendingAnimeConsumed: () -> Unit,
    onSwitchMode: () -> Unit
) {
    val navController = rememberNavController()

    LaunchedEffect(pendingAnimeId) {
        if (pendingAnimeId != null) {
            navController.navigate(AnimeDetailsScreenDestination(pendingAnimeId))
            onPendingAnimeConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = HomeScreenDestination
    ) {
        composable<HomeScreenDestination> {
            MobileHomeScreen(
                onAnimeSelected = { anime ->
                    navController.navigate(AnimeDetailsScreenDestination(anime.id))
                },
                onSearchClicked = {
                    navController.navigate(SearchScreenDestination)
                },
                onSwitchModeClicked = onSwitchMode,
                onHistoryOpened = {
                    navController.navigate(HistoryScreenDestination)
                },
                onSettingsClicked = {
                    navController.navigate(SettingsScreenDestination)
                }
            )
        }
        composable<AnimeDetailsScreenDestination> {
            MobileAnimeDetailsScreen(
                onBackPressed = { navController.popBackStack() },
                onEpisodeSelected = { animeId, episodeId ->
                    navController.navigate(PlayerScreenDestination(animeId, episodeId))
                },
                onAnotherAnimeSelected = { anime ->
                    navController.navigate(AnimeDetailsScreenDestination(anime.id))
                }
            )
        }
        composable<PlayerScreenDestination> {
            MobilePlayerScreen(
                onBackPressed = { navController.popBackStack() }
            )
        }
        composable<SearchScreenDestination> {
            MobileSearchScreen(
                onBackPressed = { navController.popBackStack() },
                onAnimeSelected = { anime ->
                    navController.navigate(AnimeDetailsScreenDestination(anime.id))
                }
            )
        }
        composable<HistoryScreenDestination> {
            MobileHistoryScreen(
                onBackPressed = { navController.popBackStack() },
                onAnimeSelected = { anime ->
                    navController.navigate(AnimeDetailsScreenDestination(anime.id))
                }
            )
        }
        composable<SettingsScreenDestination> {
            MobileSettingsScreen(
                onBackPressed = { navController.popBackStack() },
                onSwitchModeClicked = onSwitchMode
            )
        }
    }
}
