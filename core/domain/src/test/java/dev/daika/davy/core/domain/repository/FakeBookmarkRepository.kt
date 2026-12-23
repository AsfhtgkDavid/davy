package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class FakeBookmarkRepository : BookmarkRepository, BookmarkCategoryRepository {
    private val bookmarksFlow = MutableStateFlow<List<Bookmark>>(emptyList())
    private val categoriesFlow = MutableStateFlow<List<BookmarkCategory>>(emptyList())
    private var nextCategoryId = 1L

    override fun observeBookmarks(): Flow<List<Bookmark>> = bookmarksFlow

    override fun observeBookmark(animeId: Int): Flow<Bookmark?> =
        bookmarksFlow.map { list -> list.firstOrNull { it.animeId == animeId } }

    override suspend fun saveBookmark(bookmark: Bookmark, categoryIds: Set<Long>) {
        val current = bookmarksFlow.value.toMutableList()
        val index = current.indexOfFirst { it.animeId == bookmark.animeId }
        val updated = if (index >= 0) {
            bookmark.copy(addedAt = current[index].addedAt, categoryIds = categoryIds)
        } else {
            bookmark.copy(categoryIds = categoryIds)
        }
        if (index >= 0) {
            current[index] = updated
        } else {
            current.add(updated)
        }
        bookmarksFlow.value = current
        refreshCategoryCounts()
    }

    override suspend fun updateBookmarkMetadata(
        animeId: Int,
        title: String,
        poster: String,
        status: AnimeStatus,
    ) {
        bookmarksFlow.value = bookmarksFlow.value.map { item ->
            if (item.animeId == animeId) {
                item.copy(title = title, poster = poster, status = status)
            } else {
                item
            }
        }
    }

    override suspend fun removeBookmark(animeId: Int) {
        bookmarksFlow.value = bookmarksFlow.value.filterNot { it.animeId == animeId }
        refreshCategoryCounts()
    }

    override fun observeCategories(): Flow<List<BookmarkCategory>> = categoriesFlow

    override suspend fun getCategories(): List<BookmarkCategory> = categoriesFlow.value

    override suspend fun createCategory(name: String, createdAt: Long): Long {
        val id = nextCategoryId++
        val nextOrder = (categoriesFlow.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
        categoriesFlow.value = categoriesFlow.value + BookmarkCategory(
            id = id,
            name = name,
            createdAt = createdAt,
            sortOrder = nextOrder,
            bookmarkCount = 0,
        )
        return id
    }

    override suspend fun renameCategory(categoryId: Long, newName: String) {
        categoriesFlow.value = categoriesFlow.value.map { category ->
            if (category.id == categoryId) category.copy(name = newName) else category
        }
    }

    override suspend fun countExclusiveBookmarks(categoryId: Long): Int =
        bookmarksFlow.value.count { it.categoryIds == setOf(categoryId) }

    override suspend fun deleteCategoryWithOrphans(categoryId: Long) {
        bookmarksFlow.value = bookmarksFlow.value.mapNotNull { bookmark ->
            when {
                bookmark.categoryIds == setOf(categoryId) -> null
                categoryId in bookmark.categoryIds -> bookmark.copy(
                    categoryIds = bookmark.categoryIds - categoryId
                )
                else -> bookmark
            }
        }
        categoriesFlow.value = categoriesFlow.value.filterNot { it.id == categoryId }
        refreshCategoryCounts()
    }

    private fun refreshCategoryCounts() {
        val bookmarks = bookmarksFlow.value
        categoriesFlow.value = categoriesFlow.value.map { category ->
            category.copy(bookmarkCount = bookmarks.count { category.id in it.categoryIds })
        }
    }
}

class FakeBookmarkPreferencesRepository(
    initial: BookmarkSortOrder = BookmarkSortOrder.DATE_DESC,
) : BookmarkPreferencesRepository {
    private val _sortOrder = MutableStateFlow(initial)
    override val sortOrder: StateFlow<BookmarkSortOrder> = _sortOrder.asStateFlow()

    override fun setSortOrder(sortOrder: BookmarkSortOrder) {
        _sortOrder.value = sortOrder
    }
}
