package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.Bookmark
import kotlinx.coroutines.flow.Flow

interface BookmarkRepository {
    fun observeBookmarks(): Flow<List<Bookmark>>
    fun observeBookmark(animeId: Int): Flow<Bookmark?>
    suspend fun saveBookmark(bookmark: Bookmark)
    suspend fun updateBookmarkMetadata(
        animeId: Int,
        title: String,
        poster: String,
        status: AnimeStatus,
    )
    suspend fun removeBookmark(animeId: Int)
}
