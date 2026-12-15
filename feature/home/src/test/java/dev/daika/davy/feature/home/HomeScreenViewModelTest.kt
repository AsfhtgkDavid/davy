package dev.daika.davy.feature.home

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.Feed
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.repository.OnboardingPreferencesRepository
import dev.daika.davy.core.domain.usecase.GetFeedUseCase
import dev.daika.davy.core.domain.usecase.ObserveHistoryUseCase
import dev.daika.davy.core.domain.usecase.RefreshWatchHistoryItemUseCase
import dev.daika.davy.core.domain.usecase.RemoveHistoryItemUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getFeedUseCase: GetFeedUseCase = mockk()
    private val refreshWatchHistoryItemUseCase: RefreshWatchHistoryItemUseCase = mockk()
    private val removeHistoryItemUseCase: RemoveHistoryItemUseCase = mockk(relaxed = true)
    private val observeHistoryUseCase: ObserveHistoryUseCase = mockk {
        every { this@mockk.invoke(any()) } returns flowOf(emptyList())
    }
    private val hasSeenSupportDialogFlow = MutableStateFlow(true)
    private val onboardingPreferencesRepository: OnboardingPreferencesRepository = mockk {
        every { hasSeenSupportDialog } returns hasSeenSupportDialogFlow
        every { markSupportDialogSeen() } answers { hasSeenSupportDialogFlow.value = true }
    }

    private fun createViewModel() = HomeScreenViewModel(
        getFeedUseCase = getFeedUseCase,
        refreshWatchHistoryItemUseCase = refreshWatchHistoryItemUseCase,
        removeHistoryItemUseCase = removeHistoryItemUseCase,
        observeHistoryUseCase = observeHistoryUseCase,
        onboardingPreferencesRepository = onboardingPreferencesRepository,
    )

    @Test
    fun `init loads feed and sets Success state on successful fetch`() = runTest {
        val expectedFeed = Feed(season = 1, year = 2026, items = emptyList())
        coEvery { getFeedUseCase() } returns expectedFeed

        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertTrue(state is HomeScreenUiState.Success)
        assertEquals(expectedFeed, (state as HomeScreenUiState.Success).feed)
    }

    @Test
    fun `init sets Error state when fetch throws exception`() = runTest {
        val errorMessage = "Network timeout"
        coEvery { getFeedUseCase() } throws RuntimeException(errorMessage)

        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertTrue(state is HomeScreenUiState.Error)
        assertEquals(errorMessage, (state as HomeScreenUiState.Error).message)
    }

    @Test
    fun `loadFeed updates state to Success after a previous Error`() = runTest {
        coEvery { getFeedUseCase() } throws RuntimeException("Initial failure")
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value is HomeScreenUiState.Error)

        val recoveredFeed = Feed(season = 2, year = 2026, items = emptyList())
        coEvery { getFeedUseCase() } returns recoveredFeed

        viewModel.loadFeed()

        val state = viewModel.uiState.value
        assertTrue(state is HomeScreenUiState.Success)
        assertEquals(recoveredFeed, (state as HomeScreenUiState.Success).feed)
    }

    @Test
    fun `history emits items from observeHistoryUseCase`() = runTest {
        val item = WatchHistoryItem(
            animeId = 1, title = "Anime", poster = "", status = AnimeStatus.ONGOING,
            episodeId = 10, episodeNumber = "1", translationTitle = "Dub",
            positionMs = 0L, durationMs = 1000L, availableEpisodes = 1,
            totalEpisodes = 12, airedEpisodes = 1, nextEpisodeAtSec = null,
            updatedAt = 0L, watchedAt = 0L
        )
        coEvery { getFeedUseCase() } returns Feed(1, 2026, emptyList())
        every { observeHistoryUseCase(any()) } returns flowOf(listOf(item))

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.history.collect()
        }

        assertEquals(listOf(item), viewModel.history.value)
    }

    @Test
    fun `removeHistoryItem delegates to removeHistoryItemUseCase`() = runTest {
        coEvery { getFeedUseCase() } returns Feed(1, 2026, emptyList())
        val viewModel = createViewModel()

        viewModel.removeHistoryItem(42)

        coVerify(exactly = 1) { removeHistoryItemUseCase(42) }
    }

    @Test
    fun `refreshHistoryItem delegates to refreshWatchHistoryItemUseCase`() = runTest {
        val item = WatchHistoryItem(
            animeId = 1, title = "Anime", poster = "", status = AnimeStatus.ONGOING,
            episodeId = 10, episodeNumber = "1", translationTitle = "Dub",
            positionMs = 0L, durationMs = 1000L, availableEpisodes = 1,
            totalEpisodes = 12, airedEpisodes = 1, nextEpisodeAtSec = null,
            updatedAt = 0L, watchedAt = 0L
        )
        coEvery { getFeedUseCase() } returns Feed(1, 2026, emptyList())
        coEvery { refreshWatchHistoryItemUseCase(item, any()) } returns Result.success(item)
        val viewModel = createViewModel()

        viewModel.refreshHistoryItem(item)

        coVerify(exactly = 1) { refreshWatchHistoryItemUseCase(item, any()) }
    }

    @Test
    fun `shouldShowSupportWelcomeDialog is true when unseen and becomes false on dismiss`() = runTest {
        hasSeenSupportDialogFlow.value = false
        coEvery { getFeedUseCase() } returns Feed(1, 2026, emptyList())
        val viewModel = createViewModel()

        assertTrue(viewModel.shouldShowSupportWelcomeDialog.value)

        viewModel.dismissSupportWelcomeDialog()

        verify(exactly = 1) { onboardingPreferencesRepository.markSupportDialogSeen() }
        assertFalse(viewModel.shouldShowSupportWelcomeDialog.value)
    }

    @Test
    fun `suppressSupportWelcomeDialog hides dialog without marking it seen`() = runTest {
        hasSeenSupportDialogFlow.value = false
        coEvery { getFeedUseCase() } returns Feed(1, 2026, emptyList())
        val viewModel = createViewModel()

        assertTrue(viewModel.shouldShowSupportWelcomeDialog.value)

        viewModel.suppressSupportWelcomeDialog()

        assertFalse(viewModel.shouldShowSupportWelcomeDialog.value)
        verify(exactly = 0) { onboardingPreferencesRepository.markSupportDialogSeen() }
    }
}
