package dev.daika.davy.feature.history

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.ObserveHistoryUseCase
import dev.daika.davy.core.domain.usecase.RefreshWatchHistoryItemUseCase
import dev.daika.davy.core.domain.usecase.RemoveHistoryItemUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val observeHistoryUseCase: ObserveHistoryUseCase = mockk()
    private val removeHistoryItemUseCase: RemoveHistoryItemUseCase = mockk(relaxed = true)
    private val refreshWatchHistoryItemUseCase: RefreshWatchHistoryItemUseCase = mockk()

    private val sampleItem = WatchHistoryItem(
        animeId = 1, title = "Frieren", poster = "p.jpg", status = AnimeStatus.RELEASED,
        episodeId = 10, episodeNumber = "1", translationTitle = "Dub",
        positionMs = 100L, durationMs = 1000L, availableEpisodes = 28,
        totalEpisodes = 28, airedEpisodes = 28, nextEpisodeAtSec = null,
        updatedAt = 0L, watchedAt = 0L
    )

    @Test
    fun `history emits items from observeHistoryUseCase`() = runTest {
        every { observeHistoryUseCase(any()) } returns flowOf(listOf(sampleItem))

        val viewModel = HistoryScreenViewModel(
            observeHistoryUseCase,
            removeHistoryItemUseCase,
            refreshWatchHistoryItemUseCase
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.history.collect()
        }

        assertEquals(listOf(sampleItem), viewModel.history.value)
    }

    @Test
    fun `removeItem delegates to removeHistoryItemUseCase`() = runTest {
        every { observeHistoryUseCase(any()) } returns flowOf(emptyList())
        val viewModel = HistoryScreenViewModel(
            observeHistoryUseCase,
            removeHistoryItemUseCase,
            refreshWatchHistoryItemUseCase
        )

        viewModel.removeItem(1)

        coVerify(exactly = 1) { removeHistoryItemUseCase(1) }
    }

    @Test
    fun `refreshHistoryItem delegates to refreshWatchHistoryItemUseCase`() = runTest {
        every { observeHistoryUseCase(any()) } returns flowOf(emptyList())
        coEvery { refreshWatchHistoryItemUseCase(sampleItem, any()) } returns Result.success(
            sampleItem
        )
        val viewModel = HistoryScreenViewModel(
            observeHistoryUseCase,
            removeHistoryItemUseCase,
            refreshWatchHistoryItemUseCase
        )

        viewModel.refreshHistoryItem(sampleItem)

        coVerify(exactly = 1) { refreshWatchHistoryItemUseCase(sampleItem, any()) }
    }
}
