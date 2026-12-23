package dev.daika.davy.feature.details

import androidx.lifecycle.SavedStateHandle
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeRating
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.CreateBookmarkCategoryUseCase
import dev.daika.davy.core.domain.usecase.DetailsBookmarkUseCases
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.ObserveAnimeHistoryUseCase
import dev.daika.davy.core.domain.usecase.ObserveAnimeNotificationEnabledUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarkCategoriesUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.RemoveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.RemoveHistoryItemUseCase
import dev.daika.davy.core.domain.usecase.SaveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.SetAnimeNotificationEnabledUseCase
import dev.daika.davy.core.domain.usecase.SyncBookmarkMetadataUseCase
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
    private val observeBookmarkUseCase: ObserveBookmarkUseCase = mockk()
    private val observeBookmarkCategoriesUseCase: ObserveBookmarkCategoriesUseCase = mockk()
    private val saveBookmarkUseCase: SaveBookmarkUseCase = mockk(relaxed = true)
    private val removeBookmarkUseCase: RemoveBookmarkUseCase = mockk(relaxed = true)
    private val createBookmarkCategoryUseCase: CreateBookmarkCategoryUseCase = mockk()
    private val syncBookmarkMetadataUseCase: SyncBookmarkMetadataUseCase = mockk(relaxed = true)

    private val historyFlow = MutableStateFlow<WatchHistoryItem?>(null)
    private val notificationEnabledFlow = MutableStateFlow(true)
    private val bookmarkFlow = MutableStateFlow<Bookmark?>(null)
    private val categoriesFlow = MutableStateFlow<List<BookmarkCategory>>(emptyList())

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

    private val sampleBookmark = Bookmark(
        animeId = 123,
        title = "Frieren",
        poster = "poster.jpg",
        status = AnimeStatus.RELEASED,
        addedAt = 5000L,
        categoryIds = setOf(1L),
    )

    @Before
    fun setup() {
        every { observeAnimeHistoryUseCase(any()) } returns historyFlow
        every { observeAnimeNotificationEnabledUseCase(any()) } returns notificationEnabledFlow
        every { observeBookmarkUseCase(any()) } returns bookmarkFlow
        every { observeBookmarkCategoriesUseCase() } returns categoriesFlow
    }

    private fun createViewModel(animeId: Int = 123) = AnimeDetailsScreenViewModel(
        savedStateHandle = SavedStateHandle(mapOf("animeId" to animeId)),
        observeAnimeHistoryUseCase = observeAnimeHistoryUseCase,
        getAnimeDetailsUseCase = getAnimeDetailsUseCase,
        removeHistoryItemUseCase = removeHistoryItemUseCase,
        notificationUseCases = DetailsNotificationUseCases(
            observeEnabled = observeAnimeNotificationEnabledUseCase,
            setEnabled = setAnimeNotificationEnabledUseCase,
        ),
        bookmarkUseCases = DetailsBookmarkUseCases(
            observeBookmark = observeBookmarkUseCase,
            observeCategories = observeBookmarkCategoriesUseCase,
            saveBookmark = saveBookmarkUseCase,
            removeBookmark = removeBookmarkUseCase,
            createCategory = createBookmarkCategoryUseCase,
            syncMetadata = syncBookmarkMetadataUseCase,
        ),
    )

    @Test
    fun `init loads anime details, combines history and bookmark, and syncs metadata`() = runTest {
        coEvery { getAnimeDetailsUseCase(123, true) } returns sampleAnime
        historyFlow.value = sampleHistory
        bookmarkFlow.value = sampleBookmark
        val categories = listOf(BookmarkCategory(1L, "Watching", 10L, 0, 1))
        categoriesFlow.value = categories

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
        assertEquals(sampleBookmark, success.bookmark)
        assertTrue(success.isBookmarked)
        assertEquals(categories, success.bookmarkCategories)
        coVerify(exactly = 1) { syncBookmarkMetadataUseCase(sampleAnime) }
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

    @Test
    fun `saveBookmark, removeBookmark, and createBookmarkCategory delegate to use cases`() = runTest {
        coEvery { getAnimeDetailsUseCase(123, true) } returns sampleAnime
        coEvery { createBookmarkCategoryUseCase("Favorites", any()) } returns CategoryMutationResult.Success(5L)

        val viewModel = createViewModel(123)
        viewModel.saveBookmark(setOf(1L, 2L))
        viewModel.removeBookmark()
        val createResult = viewModel.createBookmarkCategory("Favorites")

        assertEquals(CategoryMutationResult.Success(5L), createResult)
        coVerify(exactly = 1) {
            saveBookmarkUseCase(sampleAnime, setOf(1L, 2L), any())
            removeBookmarkUseCase(123)
        }
    }
}
