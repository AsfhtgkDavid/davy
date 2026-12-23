package dev.daika.davy.feature.bookmarks

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.domain.usecase.BookmarkCategoryActions
import dev.daika.davy.core.domain.usecase.BookmarksScreenUseCases
import dev.daika.davy.core.domain.usecase.CountExclusiveCategoryBookmarksUseCase
import dev.daika.davy.core.domain.usecase.CreateBookmarkCategoryUseCase
import dev.daika.davy.core.domain.usecase.DeleteBookmarkCategoryUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarkCategoriesUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarkSortOrderUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarksUseCase
import dev.daika.davy.core.domain.usecase.RemoveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.RenameBookmarkCategoryUseCase
import dev.daika.davy.core.domain.usecase.SaveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.SetBookmarkSortOrderUseCase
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookmarksScreenViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val observeBookmarksUseCase: ObserveBookmarksUseCase = mockk()
    private val observeCategoriesUseCase: ObserveBookmarkCategoriesUseCase = mockk()
    private val observeSortOrderUseCase: ObserveBookmarkSortOrderUseCase = mockk()
    private val setSortOrderUseCase: SetBookmarkSortOrderUseCase = mockk(relaxed = true)
    private val saveBookmarkUseCase: SaveBookmarkUseCase = mockk(relaxed = true)
    private val removeBookmarkUseCase: RemoveBookmarkUseCase = mockk(relaxed = true)
    private val createCategoryUseCase: CreateBookmarkCategoryUseCase = mockk()
    private val renameCategoryUseCase: RenameBookmarkCategoryUseCase = mockk()
    private val countExclusiveUseCase: CountExclusiveCategoryBookmarksUseCase = mockk()
    private val deleteCategoryUseCase: DeleteBookmarkCategoryUseCase = mockk(relaxed = true)

    private val bookmarksFlow = MutableStateFlow<List<Bookmark>>(emptyList())
    private val categoriesFlow = MutableStateFlow<List<BookmarkCategory>>(emptyList())
    private val sortOrderFlow = MutableStateFlow(BookmarkSortOrder.DATE_DESC)

    private val catWatching = BookmarkCategory(1L, "Watching", 10L, 0, bookmarkCount = 2)
    private val catRewatch = BookmarkCategory(2L, "Rewatch", 20L, 1, bookmarkCount = 1)

    private val bookmarkAlpha = Bookmark(
        animeId = 1,
        title = "Attack on Titan",
        poster = "a.jpg",
        status = AnimeStatus.RELEASED,
        addedAt = 100L,
        categoryIds = setOf(1L, 2L),
    )
    private val bookmarkBeta = Bookmark(
        animeId = 2,
        title = "bleach",
        poster = "b.jpg",
        status = AnimeStatus.RELEASED,
        addedAt = 300L,
        categoryIds = setOf(1L),
    )
    private val bookmarkUncategorized = Bookmark(
        animeId = 3,
        title = "Cowboy Bebop",
        poster = "c.jpg",
        status = AnimeStatus.RELEASED,
        addedAt = 200L,
        categoryIds = emptySet(),
    )

    @Before
    fun setup() {
        every { observeBookmarksUseCase() } returns bookmarksFlow
        every { observeCategoriesUseCase() } returns categoriesFlow
        every { observeSortOrderUseCase() } returns sortOrderFlow
    }

    private fun createViewModel() = BookmarksScreenViewModel(
        bookmarkUseCases = BookmarksScreenUseCases(
            observeBookmarks = observeBookmarksUseCase,
            observeCategories = observeCategoriesUseCase,
            observeSortOrder = observeSortOrderUseCase,
            setSortOrder = setSortOrderUseCase,
            saveBookmark = saveBookmarkUseCase,
            removeBookmark = removeBookmarkUseCase,
        ),
        categoryActions = BookmarkCategoryActions(
            create = createCategoryUseCase,
            rename = renameCategoryUseCase,
            countExclusive = countExclusiveUseCase,
            delete = deleteCategoryUseCase,
        ),
    )

    @Test
    fun `All tab includes all bookmarks and supports all 4 sort orders`() = runTest {
        bookmarksFlow.value = listOf(bookmarkAlpha, bookmarkBeta, bookmarkUncategorized)
        categoriesFlow.value = listOf(catWatching, catRewatch)

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // DATE_DESC (default)
        assertEquals(listOf(2, 3, 1), viewModel.uiState.value.bookmarks.map { it.animeId })

        sortOrderFlow.value = BookmarkSortOrder.DATE_ASC
        assertEquals(listOf(1, 3, 2), viewModel.uiState.value.bookmarks.map { it.animeId })

        sortOrderFlow.value = BookmarkSortOrder.TITLE_ASC
        assertEquals(listOf(1, 2, 3), viewModel.uiState.value.bookmarks.map { it.animeId })

        sortOrderFlow.value = BookmarkSortOrder.TITLE_DESC
        assertEquals(listOf(3, 2, 1), viewModel.uiState.value.bookmarks.map { it.animeId })
    }

    @Test
    fun `selecting a category filters many-to-many bookmarks`() = runTest {
        bookmarksFlow.value = listOf(bookmarkAlpha, bookmarkBeta, bookmarkUncategorized)
        categoriesFlow.value = listOf(catWatching, catRewatch)

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.selectCategory(1L)
        assertEquals(1L, viewModel.uiState.value.selectedCategoryId)
        assertEquals(listOf(2, 1), viewModel.uiState.value.bookmarks.map { it.animeId })

        viewModel.selectCategory(2L)
        assertEquals(2L, viewModel.uiState.value.selectedCategoryId)
        assertEquals(listOf(1), viewModel.uiState.value.bookmarks.map { it.animeId })
    }

    @Test
    fun `deleting active category resets selectedCategoryId to All`() = runTest {
        bookmarksFlow.value = listOf(bookmarkAlpha, bookmarkBeta)
        categoriesFlow.value = listOf(catWatching, catRewatch)

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.selectCategory(2L)
        assertEquals(2L, viewModel.uiState.value.selectedCategoryId)

        viewModel.deleteCategory(2L)
        assertNull(viewModel.uiState.value.selectedCategoryId)
        coVerify(exactly = 1) { deleteCategoryUseCase(2L) }
    }

    @Test
    fun `removing active category externally also resets selectedCategoryId to All`() = runTest {
        bookmarksFlow.value = listOf(bookmarkAlpha)
        categoriesFlow.value = listOf(catWatching, catRewatch)

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.selectCategory(2L)
        assertEquals(2L, viewModel.uiState.value.selectedCategoryId)

        categoriesFlow.value = listOf(catWatching)
        assertNull(viewModel.uiState.value.selectedCategoryId)
    }

    @Test
    fun `bookmark and category actions delegate to use cases`() = runTest {
        coEvery { createCategoryUseCase("New", any()) } returns CategoryMutationResult.Success(10L)
        coEvery { renameCategoryUseCase(1L, "Renamed") } returns CategoryMutationResult.Success(1L)
        coEvery { countExclusiveUseCase(1L) } returns 2

        val viewModel = createViewModel()
        viewModel.setSortOrder(BookmarkSortOrder.TITLE_ASC)
        viewModel.saveBookmarkCategories(bookmarkAlpha, setOf(1L))
        viewModel.removeBookmark(1)

        assertEquals(CategoryMutationResult.Success(10L), viewModel.createCategory("New"))
        assertEquals(CategoryMutationResult.Success(1L), viewModel.renameCategory(1L, "Renamed"))
        assertEquals(2, viewModel.countExclusiveBookmarks(1L))

        verify(exactly = 1) { setSortOrderUseCase(BookmarkSortOrder.TITLE_ASC) }
        coVerify(exactly = 1) {
            saveBookmarkUseCase(bookmarkAlpha, setOf(1L))
            removeBookmarkUseCase(1)
        }
    }
}
