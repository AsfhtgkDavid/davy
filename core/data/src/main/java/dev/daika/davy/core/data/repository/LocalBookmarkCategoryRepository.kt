package dev.daika.davy.core.data.repository

import dev.daika.davy.core.data.local.BookmarkCategoryDao
import dev.daika.davy.core.data.local.BookmarkCategoryEntity
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.repository.BookmarkCategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalBookmarkCategoryRepository @Inject constructor(
    private val categoryDao: BookmarkCategoryDao,
) : BookmarkCategoryRepository {

    override fun observeCategories(): Flow<List<BookmarkCategory>> =
        categoryDao.observeCategoriesWithCount().map { list -> list.map { it.toDomain() } }

    override suspend fun getCategories(): List<BookmarkCategory> =
        categoryDao.getCategoriesWithCount().map { it.toDomain() }

    override suspend fun createCategory(name: String, createdAt: Long): Long {
        val nextSortOrder = (categoryDao.getMaxSortOrder() ?: -1) + 1
        return categoryDao.insertCategory(
            BookmarkCategoryEntity(
                name = name,
                createdAt = createdAt,
                sortOrder = nextSortOrder,
            )
        )
    }

    override suspend fun renameCategory(categoryId: Long, newName: String) {
        categoryDao.renameCategory(categoryId, newName)
    }

    override suspend fun countExclusiveBookmarks(categoryId: Long): Int =
        categoryDao.countExclusiveBookmarks(categoryId)

    override suspend fun deleteCategoryWithOrphans(categoryId: Long) {
        categoryDao.deleteCategoryWithOrphans(categoryId)
    }
}
