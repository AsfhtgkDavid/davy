package dev.daika.davy.feature.details

import androidx.lifecycle.SavedStateHandle
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeRating
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.ObserveAnimeHistoryUseCase
import dev.daika.davy.core.domain.usecase.ObserveAnimeNotificationEnabledUseCase
import dev.daika.davy.core.domain.usecase.RemoveHistoryItemUseCase
import dev.daika.davy.core.domain.usecase.SetAnimeNotificationEnabledUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AnimeDetailsScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase = mockk()
    private val observeAnimeHistoryUseCase: ObserveAnimeHistoryUseCase = mockk()
    private val observeAnimeNotificationEnabledUseCase: ObserveAnimeNotificationEnabledUseCase = mockk()
    private val removeHistoryItemUseCase: RemoveHistoryItemUseCase = mockk(relaxed = true)
    private val setAnimeNotificationEnabledUseCase: SetAnimeNotificationEnabledUseCase = mockk(relaxed = true)
    private val historyFlow = MutableStateFlow<WatchHistoryItem?>(null)
    private val notificationEnabledFlow = MutableStateFlow(true)

    private val sampleAnime = Anime(
        id = 123,
        title = "Frieren",
        description = "Beyond Journey's End",
        url = "frieren",
        poster = "poster.jpg",
        rating = AnimeRating(9.3, 1500),
        status = AnimeStatus.RELEASED,
        translations = emptyList()
    )

    private val sampleHistory = WatchHistoryItem(
        animeId = 123,
        title = "Frieren",
        poster = "poster.jpg",
        status = AnimeStatus.RELEASED,
        episodeId = 10,
        episodeNumber = "3",
        translationTitle = "AniLibria",
        positionMs = 60_000L,
        durationMs = 1_440_000L,
        availableEpisodes = 28,
        totalEpisodes = 28,
        airedEpisodes = 28,
        nextEpisodeAtSec = null,
        updatedAt = 1000L,
        watchedAt = 1000L
    )

    @Before
    fun setup() {
        every { observeAnimeHistoryUseCase(any()) } returns historyFlow
        every { observeAnimeNotificationEnabledUseCase(any()) } returns notificationEnabledFlow
    }

    private fun createViewModel(animeId: Int = 123) = AnimeDetailsScreenViewModel(
        savedStateHandle = SavedStateHandle(mapOf("animeId" to animeId)),
        observeAnimeHistoryUseCase = observeAnimeHistoryUseCase,
        observeAnimeNotificationEnabledUseCase = observeAnimeNotificationEnabledUseCase,
        getAnimeDetailsUseCase = getAnimeDetailsUseCase,
        removeHistoryItemUseCase = removeHistoryItemUseCase,
        setAnimeNotificationEnabledUseCase = setAnimeNotificationEnabledUseCase
    )

    @Test
    fun `init loads anime details and combines history into Success state`() = runTest {
        coEvery { getAnimeDetailsUseCase(123, true) } returns sampleAnime
        historyFlow.value = sampleHistory

        val viewModel = createViewModel(123)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is AnimeDetailsScreenUiState.Success)
        val success = state as AnimeDetailsScreenUiState.Success
        assertEquals(sampleAnime, success.anime)
        assertEquals(sampleHistory, success.history)
        assertTrue(success.isNotificationEnabled)
    }

    @Test
    fun `init sets Error state when usecase throws exception`() = runTest {
        val errorMessage = "Anime not found"
        coEvery { getAnimeDetailsUseCase(404, true) } throws RuntimeException(errorMessage)

        val viewModel = createViewModel(404)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is AnimeDetailsScreenUiState.Error)
        assertEquals(errorMessage, (state as AnimeDetailsScreenUiState.Error).message)
    }

    @Test
    fun `getAnimeDetails can reload after error`() = runTest {
        coEvery { getAnimeDetailsUseCase(123, true) } throws RuntimeException("First error")
        val viewModel = createViewModel(123)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        assertTrue(viewModel.uiState.value is AnimeDetailsScreenUiState.Error)

        coEvery { getAnimeDetailsUseCase(123, true) } returns sampleAnime
        viewModel.getAnimeDetails()

        val state = viewModel.uiState.value
        assertTrue(state is AnimeDetailsScreenUiState.Success)
        assertEquals(sampleAnime, (state as AnimeDetailsScreenUiState.Success).anime)
    }

    @Test
    fun `removeHistoryItem invokes use case when state is Success`() = runTest {
        coEvery { getAnimeDetailsUseCase(123, true) } returns sampleAnime
        val viewModel = createViewModel(123)

        viewModel.removeHistoryItem()

        coVerify(exactly = 1) { removeHistoryItemUseCase(123) }
    }

    @Test
    fun `removeHistoryItem does nothing when state is not Success`() = runTest {
        coEvery { getAnimeDetailsUseCase(123, true) } throws RuntimeException("Error")
        val viewModel = createViewModel(123)

        viewModel.removeHistoryItem()

        coVerify(exactly = 0) { removeHistoryItemUseCase(any()) }
    }

    @Test
    fun `toggleAnimeNotification flips current notification enabled state`() = runTest {
        coEvery { getAnimeDetailsUseCase(123, true) } returns sampleAnime
        notificationEnabledFlow.value = true
        val viewModel = createViewModel(123)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.toggleAnimeNotification()
        verify(exactly = 1) { setAnimeNotificationEnabledUseCase(123, false) }

        notificationEnabledFlow.value = false
        assertFalse((viewModel.uiState.value as AnimeDetailsScreenUiState.Success).isNotificationEnabled)

        viewModel.toggleAnimeNotification()
        verify(exactly = 1) { setAnimeNotificationEnabledUseCase(123, true) }
    }
}
