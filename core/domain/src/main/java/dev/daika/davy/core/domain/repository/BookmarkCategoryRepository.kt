package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.BookmarkCategory
import kotlinx.coroutines.flow.Flow

interface BookmarkCategoryRepository {
    fun observeCategories(): Flow<List<BookmarkCategory>>
    suspend fun getCategories(): List<BookmarkCategory>
    suspend fun createCategory(name: String, createdAt: Long): Long
    suspend fun renameCategory(categoryId: Long, newName: String)
    suspend fun countExclusiveBookmarks(categoryId: Long): Int
    suspend fun deleteCategoryWithOrphans(categoryId: Long)
}
