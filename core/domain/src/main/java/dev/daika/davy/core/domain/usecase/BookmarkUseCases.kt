package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import dev.daika.davy.core.domain.repository.BookmarkPreferencesRepository
import dev.daika.davy.core.domain.repository.BookmarkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObserveBookmarksUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    operator fun invoke(): Flow<List<Bookmark>> = repository.observeBookmarks()
}

class ObserveBookmarkUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    operator fun invoke(animeId: Int): Flow<Bookmark?> = repository.observeBookmark(animeId)
}

class SaveBookmarkUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(
        anime: Anime,
        categoryIds: Set<Long>,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val bookmark = Bookmark(
            animeId = anime.id,
            title = anime.title,
            poster = anime.poster,
            status = anime.status,
            addedAt = nowMillis,
            categoryIds = categoryIds,
        )
        repository.saveBookmark(bookmark, categoryIds)
    }

    suspend operator fun invoke(bookmark: Bookmark, categoryIds: Set<Long>) {
        repository.saveBookmark(bookmark, categoryIds)
    }
}

class RemoveBookmarkUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(animeId: Int) {
        repository.removeBookmark(animeId)
    }
}

class SyncBookmarkMetadataUseCase @Inject constructor(
    private val repository: BookmarkRepository,
) {
    suspend operator fun invoke(anime: Anime) {
        repository.updateBookmarkMetadata(
            animeId = anime.id,
            title = anime.title,
            poster = anime.poster,
            status = anime.status,
        )
    }
}

class ObserveBookmarkSortOrderUseCase @Inject constructor(
    private val preferencesRepository: BookmarkPreferencesRepository,
) {
    operator fun invoke(): StateFlow<BookmarkSortOrder> = preferencesRepository.sortOrder
}

class SetBookmarkSortOrderUseCase @Inject constructor(
    private val preferencesRepository: BookmarkPreferencesRepository,
) {
    operator fun invoke(sortOrder: BookmarkSortOrder) {
        preferencesRepository.setSortOrder(sortOrder)
    }
}

class DetailsBookmarkUseCases @Inject constructor(
    val observeBookmark: ObserveBookmarkUseCase,
    val observeCategories: ObserveBookmarkCategoriesUseCase,
    val saveBookmark: SaveBookmarkUseCase,
    val removeBookmark: RemoveBookmarkUseCase,
    val createCategory: CreateBookmarkCategoryUseCase,
    val syncMetadata: SyncBookmarkMetadataUseCase,
)

class BookmarksScreenUseCases @Inject constructor(
    val observeBookmarks: ObserveBookmarksUseCase,
    val observeCategories: ObserveBookmarkCategoriesUseCase,
    val observeSortOrder: ObserveBookmarkSortOrderUseCase,
    val setSortOrder: SetBookmarkSortOrderUseCase,
    val saveBookmark: SaveBookmarkUseCase,
    val removeBookmark: RemoveBookmarkUseCase,
)
