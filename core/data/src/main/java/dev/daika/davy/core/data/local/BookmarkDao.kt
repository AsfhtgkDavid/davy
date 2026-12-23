package dev.daika.davy.core.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY addedAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE animeId = :animeId LIMIT 1")
    fun observeBookmark(animeId: Int): Flow<BookmarkEntity?>

    @Query("SELECT * FROM bookmark_category_cross_ref")
    fun observeAllCrossRefs(): Flow<List<BookmarkCategoryCrossRef>>

    @Query("SELECT categoryId FROM bookmark_category_cross_ref WHERE animeId = :animeId")
    fun observeCategoryIdsForAnime(animeId: Int): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmarkIfAbsent(entity: BookmarkEntity): Long

    @Query(
        "UPDATE bookmarks SET title = :title, poster = :poster, statusId = :statusId " +
            "WHERE animeId = :animeId"
    )
    suspend fun updateBookmarkMetadata(animeId: Int, title: String, poster: String, statusId: Int)

    @Query("DELETE FROM bookmarks WHERE animeId = :animeId")
    suspend fun deleteBookmark(animeId: Int)

    @Query("DELETE FROM bookmark_category_cross_ref WHERE animeId = :animeId")
    suspend fun deleteCrossRefsForAnime(animeId: Int)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(refs: List<BookmarkCategoryCrossRef>)

    @Transaction
    suspend fun saveBookmarkWithCategories(entity: BookmarkEntity, categoryIds: Set<Long>) {
        if (insertBookmarkIfAbsent(entity) == -1L) {
            updateBookmarkMetadata(
                animeId = entity.animeId,
                title = entity.title,
                poster = entity.poster,
                statusId = entity.statusId,
            )
        }
        deleteCrossRefsForAnime(entity.animeId)
        if (categoryIds.isNotEmpty()) {
            insertCrossRefs(
                categoryIds.map { categoryId ->
                    BookmarkCategoryCrossRef(animeId = entity.animeId, categoryId = categoryId)
                }
            )
        }
    }
}
