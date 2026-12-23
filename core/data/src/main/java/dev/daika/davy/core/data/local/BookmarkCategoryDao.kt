package dev.daika.davy.core.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkCategoryDao {
    @Query(
        "SELECT c.*, COUNT(r.animeId) AS bookmarkCount " +
            "FROM bookmark_categories c " +
            "LEFT JOIN bookmark_category_cross_ref r ON c.id = r.categoryId " +
            "GROUP BY c.id " +
            "ORDER BY c.sortOrder ASC, c.createdAt ASC"
    )
    fun observeCategoriesWithCount(): Flow<List<BookmarkCategoryWithCount>>

    @Query(
        "SELECT c.*, COUNT(r.animeId) AS bookmarkCount " +
            "FROM bookmark_categories c " +
            "LEFT JOIN bookmark_category_cross_ref r ON c.id = r.categoryId " +
            "GROUP BY c.id " +
            "ORDER BY c.sortOrder ASC, c.createdAt ASC"
    )
    suspend fun getCategoriesWithCount(): List<BookmarkCategoryWithCount>

    @Query("SELECT MAX(sortOrder) FROM bookmark_categories")
    suspend fun getMaxSortOrder(): Int?

    @Insert
    suspend fun insertCategory(entity: BookmarkCategoryEntity): Long

    @Query("UPDATE bookmark_categories SET name = :newName WHERE id = :categoryId")
    suspend fun renameCategory(categoryId: Long, newName: String)

    @Query(
        "SELECT r.animeId FROM bookmark_category_cross_ref r " +
            "WHERE r.categoryId = :categoryId " +
            "AND NOT EXISTS (" +
            "SELECT 1 FROM bookmark_category_cross_ref r2 " +
            "WHERE r2.animeId = r.animeId AND r2.categoryId != :categoryId" +
            ")"
    )
    suspend fun getExclusiveBookmarkIds(categoryId: Long): List<Int>

    @Query(
        "SELECT COUNT(r.animeId) FROM bookmark_category_cross_ref r " +
            "WHERE r.categoryId = :categoryId " +
            "AND NOT EXISTS (" +
            "SELECT 1 FROM bookmark_category_cross_ref r2 " +
            "WHERE r2.animeId = r.animeId AND r2.categoryId != :categoryId" +
            ")"
    )
    suspend fun countExclusiveBookmarks(categoryId: Long): Int

    @Query("DELETE FROM bookmark_categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: Long)

    @Query("DELETE FROM bookmarks WHERE animeId IN (:animeIds)")
    suspend fun deleteBookmarksByIds(animeIds: List<Int>)

    @Transaction
    suspend fun deleteCategoryWithOrphans(categoryId: Long) {
        val exclusiveIds = getExclusiveBookmarkIds(categoryId)
        deleteCategory(categoryId)
        if (exclusiveIds.isNotEmpty()) {
            deleteBookmarksByIds(exclusiveIds)
        }
    }
}
