package dev.daika.davy.core.data.repository

import dev.daika.davy.core.data.local.BookmarkCategoryCrossRef
import dev.daika.davy.core.data.local.BookmarkCategoryDao
import dev.daika.davy.core.data.local.BookmarkCategoryEntity
import dev.daika.davy.core.data.local.BookmarkCategoryWithCount
import dev.daika.davy.core.data.local.BookmarkDao
import dev.daika.davy.core.data.local.BookmarkEntity
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.Bookmark
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalBookmarkRepositoryTest {

    private val bookmarkDao: BookmarkDao = mockk(relaxed = true)
    private val categoryDao: BookmarkCategoryDao = mockk(relaxed = true)
    private val bookmarkRepository = LocalBookmarkRepository(bookmarkDao)
    private val categoryRepository = LocalBookmarkCategoryRepository(categoryDao)

    @Test
    fun `observeBookmarks combines bookmark entities with their category ids`() = runTest {
        every { bookmarkDao.observeAllBookmarks() } returns flowOf(
            listOf(
                BookmarkEntity(1, "Frieren", "p1.jpg", AnimeStatus.RELEASED.id, 200L),
                BookmarkEntity(2, "Dandadan", "p2.jpg", AnimeStatus.ONGOING.id, 100L),
            )
        )
        every { bookmarkDao.observeAllCrossRefs() } returns flowOf(
            listOf(
                BookmarkCategoryCrossRef(animeId = 1, categoryId = 10L),
                BookmarkCategoryCrossRef(animeId = 1, categoryId = 20L),
            )
        )

        val result = bookmarkRepository.observeBookmarks().first()

        assertEquals(2, result.size)
        assertEquals(setOf(10L, 20L), result[0].categoryIds)
        assertEquals(AnimeStatus.RELEASED, result[0].status)
        assertEquals(emptySet<Long>(), result[1].categoryIds)
        assertEquals(AnimeStatus.ONGOING, result[1].status)
    }

    @Test
    fun `observeBookmark returns null when absent and mapped bookmark when present`() = runTest {
        every { bookmarkDao.observeBookmark(99) } returns flowOf(null)
        every { bookmarkDao.observeCategoryIdsForAnime(99) } returns flowOf(emptyList())
        assertNull(bookmarkRepository.observeBookmark(99).first())

        every { bookmarkDao.observeBookmark(1) } returns flowOf(
            BookmarkEntity(1, "Frieren", "p1.jpg", AnimeStatus.RELEASED.id, 500L)
        )
        every { bookmarkDao.observeCategoryIdsForAnime(1) } returns flowOf(listOf(10L, 30L))

        val bookmark = bookmarkRepository.observeBookmark(1).first()
        assertEquals(setOf(10L, 30L), bookmark?.categoryIds)
        assertEquals("Frieren", bookmark?.title)
    }

    @Test
    fun `observeCategories maps categories with bookmark counts`() = runTest {
        every { categoryDao.observeCategoriesWithCount() } returns flowOf(
            listOf(
                BookmarkCategoryWithCount(
                    category = BookmarkCategoryEntity(id = 1L, name = "Watching", createdAt = 10L, sortOrder = 0),
                    bookmarkCount = 4,
                )
            )
        )

        val categories = categoryRepository.observeCategories().first()

        assertEquals(1, categories.size)
        assertEquals("Watching", categories[0].name)
        assertEquals(4, categories[0].bookmarkCount)
    }

    @Test
    fun `createCategory assigns sequential sortOrder starting from 0`() = runTest {
        coEvery { categoryDao.getMaxSortOrder() } returns null
        coEvery { categoryDao.insertCategory(any()) } returns 1L

        val firstId = categoryRepository.createCategory("Watching", createdAt = 100L)
        assertEquals(1L, firstId)
        coVerify {
            categoryDao.insertCategory(
                BookmarkCategoryEntity(name = "Watching", createdAt = 100L, sortOrder = 0)
            )
        }

        coEvery { categoryDao.getMaxSortOrder() } returns 3
        coEvery { categoryDao.insertCategory(any()) } returns 2L

        val secondId = categoryRepository.createCategory("Rewatch", createdAt = 200L)
        assertEquals(2L, secondId)
        coVerify {
            categoryDao.insertCategory(
                BookmarkCategoryEntity(name = "Rewatch", createdAt = 200L, sortOrder = 4)
            )
        }
    }

    @Test
    fun `mutations delegate cleanly to bookmark and category DAOs`() = runTest {
        val bookmark = Bookmark(
            animeId = 5,
            title = "Gintama",
            poster = "g.jpg",
            status = AnimeStatus.RELEASED,
            addedAt = 1000L,
            categoryIds = setOf(1L, 2L),
        )
        coEvery { categoryDao.countExclusiveBookmarks(1L) } returns 2

        bookmarkRepository.saveBookmark(bookmark)
        bookmarkRepository.updateBookmarkMetadata(5, "Gintama!", "g2.jpg", AnimeStatus.ONGOING)
        bookmarkRepository.removeBookmark(5)
        categoryRepository.renameCategory(1L, "Favorites")
        val exclusive = categoryRepository.countExclusiveBookmarks(1L)
        categoryRepository.deleteCategoryWithOrphans(1L)

        assertEquals(2, exclusive)
        coVerify(exactly = 1) {
            bookmarkDao.saveBookmarkWithCategories(BookmarkEntity.fromDomain(bookmark), setOf(1L, 2L))
            bookmarkDao.updateBookmarkMetadata(5, "Gintama!", "g2.jpg", AnimeStatus.ONGOING.id)
            bookmarkDao.deleteBookmark(5)
            categoryDao.renameCategory(1L, "Favorites")
            categoryDao.deleteCategoryWithOrphans(1L)
        }
    }

    @Test
    fun `BookmarkEntity toDomain falls back to RELEASED for unknown statusId`() {
        val entity = BookmarkEntity(
            animeId = 7,
            title = "Unknown Status",
            poster = "u.jpg",
            statusId = -999,
            addedAt = 42L,
        )

        val domain = entity.toDomain(categoryIds = setOf(3L))

        assertEquals(AnimeStatus.RELEASED, domain.status)
        assertEquals(setOf(3L), domain.categoryIds)
    }
}
