package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.domain.model.CategoryValidationError
import dev.daika.davy.core.domain.repository.FakeBookmarkPreferencesRepository
import dev.daika.davy.core.domain.repository.FakeBookmarkRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarkUseCasesTest {

    private val repository = FakeBookmarkRepository()
    private val preferencesRepository = FakeBookmarkPreferencesRepository()
    private val validateCategoryName = ValidateCategoryNameUseCase()

    private val existingCategories = listOf(
        BookmarkCategory(id = 1L, name = "Watching", createdAt = 100L, sortOrder = 0),
        BookmarkCategory(id = 2L, name = "Смотреть", createdAt = 200L, sortOrder = 1),
        BookmarkCategory(id = 3L, name = "Історія", createdAt = 300L, sortOrder = 2),
    )

    @Test
    fun `validateCategoryName rejects empty and blank names`() {
        assertEquals(CategoryValidationError.EMPTY, validateCategoryName("", existingCategories))
        assertEquals(CategoryValidationError.EMPTY, validateCategoryName("   \t ", existingCategories))
    }

    @Test
    fun `validateCategoryName enforces max length after trimming`() {
        val exactMax = "a".repeat(MAX_CATEGORY_NAME_LENGTH)
        val tooLong = "a".repeat(MAX_CATEGORY_NAME_LENGTH + 1)

        assertNull(validateCategoryName("  $exactMax  ", existingCategories))
        assertEquals(CategoryValidationError.TOO_LONG, validateCategoryName(tooLong, existingCategories))
    }

    @Test
    fun `validateCategoryName rejects case-insensitive duplicates including Cyrillic and Ukrainian`() {
        assertEquals(
            CategoryValidationError.DUPLICATE,
            validateCategoryName("  watching ", existingCategories),
        )
        assertEquals(
            CategoryValidationError.DUPLICATE,
            validateCategoryName("смотреть", existingCategories),
        )
        assertEquals(
            CategoryValidationError.DUPLICATE,
            validateCategoryName("СМОТРЕТЬ", existingCategories),
        )
        assertEquals(
            CategoryValidationError.DUPLICATE,
            validateCategoryName("історія", existingCategories),
        )
    }

    @Test
    fun `validateCategoryName allows renaming same category with different casing`() {
        assertNull(
            validateCategoryName(
                rawName = "WATCHING",
                existingCategories = existingCategories,
                excludeCategoryId = 1L,
            )
        )
        assertEquals(
            CategoryValidationError.DUPLICATE,
            validateCategoryName(
                rawName = "смотреть",
                existingCategories = existingCategories,
                excludeCategoryId = 1L,
            )
        )
    }

    @Test
    fun `createCategory trims name and prevents case-insensitive duplicates`() = runTest {
        val createUseCase = CreateBookmarkCategoryUseCase(repository, validateCategoryName)

        val first = createUseCase("  Смотреть  ", nowMillis = 500L)
        assertTrue(first is CategoryMutationResult.Success)
        val firstId = (first as CategoryMutationResult.Success).categoryId

        val duplicate = createUseCase("смотреть")
        assertEquals(CategoryMutationResult.Error(CategoryValidationError.DUPLICATE), duplicate)

        val categories = ObserveBookmarkCategoriesUseCase(repository)().first()
        assertEquals(1, categories.size)
        assertEquals(firstId, categories[0].id)
        assertEquals("Смотреть", categories[0].name)
    }

    @Test
    fun `renameCategory validates against other categories and trims new name`() = runTest {
        val createUseCase = CreateBookmarkCategoryUseCase(repository, validateCategoryName)
        val renameUseCase = RenameBookmarkCategoryUseCase(repository, validateCategoryName)

        val id1 = (createUseCase("Watching") as CategoryMutationResult.Success).categoryId
        createUseCase("Смотреть")

        assertEquals(
            CategoryMutationResult.Error(CategoryValidationError.DUPLICATE),
            renameUseCase(id1, "смотреть"),
        )
        assertEquals(
            CategoryMutationResult.Success(id1),
            renameUseCase(id1, "  Rewatch  "),
        )
        assertEquals("Rewatch", repository.getCategories().first { it.id == id1 }.name)
    }

    @Test
    fun `saveBookmark, syncMetadata, removeBookmark, and deleteCategoryWithOrphans work end-to-end`() = runTest {
        val createCategory = CreateBookmarkCategoryUseCase(repository, validateCategoryName)
        val saveBookmark = SaveBookmarkUseCase(repository)
        val syncMetadata = SyncBookmarkMetadataUseCase(repository)
        val countExclusive = CountExclusiveCategoryBookmarksUseCase(repository)
        val deleteCategory = DeleteBookmarkCategoryUseCase(repository)
        val removeBookmark = RemoveBookmarkUseCase(repository)

        val catA = (createCategory("A") as CategoryMutationResult.Success).categoryId
        val catB = (createCategory("B") as CategoryMutationResult.Success).categoryId

        val animeExclusive = Anime(1, "Exclusive", "", "", "p1.jpg", AnimeStatus.ONGOING)
        val animeShared = Anime(2, "Shared", "", "", "p2.jpg", AnimeStatus.RELEASED)
        val animeNoCat = Anime(3, "NoCat", "", "", "p3.jpg", AnimeStatus.RELEASED)

        saveBookmark(animeExclusive, setOf(catA), nowMillis = 100L)
        saveBookmark(animeShared, setOf(catA, catB), nowMillis = 200L)
        saveBookmark(animeNoCat, emptySet(), nowMillis = 300L)

        // Metadata sync updates fields while preserving addedAt
        syncMetadata(animeExclusive.copy(title = "Exclusive Updated", status = AnimeStatus.RELEASED))
        val synced = ObserveBookmarkUseCase(repository)(1).first()
        assertEquals("Exclusive Updated", synced?.title)
        assertEquals(AnimeStatus.RELEASED, synced?.status)
        assertEquals(100L, synced?.addedAt)

        // Only animeExclusive belongs exclusively to catA
        assertEquals(1, countExclusive(catA))

        // Deleting catA removes animeExclusive, keeps animeShared (in catB) and animeNoCat (0 categories)
        deleteCategory(catA)
        val remaining = ObserveBookmarksUseCase(repository)().first()
        assertEquals(listOf(2, 3), remaining.map { it.animeId })
        assertEquals(setOf(catB), remaining.first { it.animeId == 2 }.categoryIds)
        assertEquals(emptySet<Long>(), remaining.first { it.animeId == 3 }.categoryIds)

        removeBookmark(3)
        assertEquals(listOf(2), ObserveBookmarksUseCase(repository)().first().map { it.animeId })
    }

    @Test
    fun `sort order use cases read and update preferences`() {
        val observeSort = ObserveBookmarkSortOrderUseCase(preferencesRepository)
        val setSort = SetBookmarkSortOrderUseCase(preferencesRepository)

        assertEquals(BookmarkSortOrder.DATE_DESC, observeSort().value)
        setSort(BookmarkSortOrder.TITLE_DESC)
        assertEquals(BookmarkSortOrder.TITLE_DESC, observeSort().value)
    }
}
