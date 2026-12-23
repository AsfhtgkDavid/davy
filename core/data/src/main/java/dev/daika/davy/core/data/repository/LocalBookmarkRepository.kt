package dev.daika.davy.core.data.repository

import dev.daika.davy.core.data.local.BookmarkDao
import dev.daika.davy.core.data.local.BookmarkEntity
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.repository.BookmarkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalBookmarkRepository @Inject constructor(
    private val bookmarkDao: BookmarkDao,
) : BookmarkRepository {

    override fun observeBookmarks(): Flow<List<Bookmark>> =
        combine(
            bookmarkDao.observeAllBookmarks(),
            bookmarkDao.observeAllCrossRefs(),
        ) { bookmarks, crossRefs ->
            val categoryMap = crossRefs.groupBy(
                keySelector = { it.animeId },
                valueTransform = { it.categoryId },
            )
            bookmarks.map { entity ->
                entity.toDomain(categoryIds = categoryMap[entity.animeId]?.toSet().orEmpty())
            }
        }

    override fun observeBookmark(animeId: Int): Flow<Bookmark?> =
        combine(
            bookmarkDao.observeBookmark(animeId),
            bookmarkDao.observeCategoryIdsForAnime(animeId),
        ) { bookmark, categoryIds ->
            bookmark?.toDomain(categoryIds = categoryIds.toSet())
        }

    override suspend fun saveBookmark(bookmark: Bookmark, categoryIds: Set<Long>) {
        bookmarkDao.saveBookmarkWithCategories(
            entity = BookmarkEntity.fromDomain(bookmark),
            categoryIds = categoryIds,
        )
    }

    override suspend fun updateBookmarkMetadata(
        animeId: Int,
        title: String,
        poster: String,
        status: AnimeStatus,
    ) {
        bookmarkDao.updateBookmarkMetadata(
            animeId = animeId,
            title = title,
            poster = poster,
            statusId = status.id,
        )
    }

    override suspend fun removeBookmark(animeId: Int) {
        bookmarkDao.deleteBookmark(animeId)
    }
}
