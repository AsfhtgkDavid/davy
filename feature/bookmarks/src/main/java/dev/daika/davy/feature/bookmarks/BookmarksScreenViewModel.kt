package dev.daika.davy.feature.bookmarks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.Bookmark
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.domain.usecase.CountExclusiveCategoryBookmarksUseCase
import dev.daika.davy.core.domain.usecase.CreateBookmarkCategoryUseCase
import dev.daika.davy.core.domain.usecase.DeleteBookmarkCategoryUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarkCategoriesUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarkSortOrderUseCase
import dev.daika.davy.core.domain.usecase.ObserveBookmarksUseCase
import dev.daika.davy.core.domain.usecase.RemoveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.RenameBookmarkCategoryUseCase
import dev.daika.davy.core.domain.usecase.SaveBookmarkUseCase
import dev.daika.davy.core.domain.usecase.SetBookmarkSortOrderUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
object BookmarksScreenDestination

data class BookmarksUiState(
    val categories: List<BookmarkCategory> = emptyList(),
    val selectedCategoryId: Long? = null,
    val sortOrder: BookmarkSortOrder = BookmarkSortOrder.DATE_DESC,
    val bookmarks: List<Bookmark> = emptyList(),
)

class BookmarksScreenUseCases @Inject constructor(
    val observeBookmarks: ObserveBookmarksUseCase,
    val observeCategories: ObserveBookmarkCategoriesUseCase,
    val observeSortOrder: ObserveBookmarkSortOrderUseCase,
    val setSortOrder: SetBookmarkSortOrderUseCase,
    val saveBookmark: SaveBookmarkUseCase,
    val removeBookmark: RemoveBookmarkUseCase,
)

class BookmarkCategoryActions @Inject constructor(
    val create: CreateBookmarkCategoryUseCase,
    val rename: RenameBookmarkCategoryUseCase,
    val countExclusive: CountExclusiveCategoryBookmarksUseCase,
    val delete: DeleteBookmarkCategoryUseCase,
)

@HiltViewModel
class BookmarksScreenViewModel @Inject constructor(
    private val bookmarkUseCases: BookmarksScreenUseCases,
    private val categoryActions: BookmarkCategoryActions,
) : ViewModel() {

    private val _selectedCategoryId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<BookmarksUiState> = combine(
        bookmarkUseCases.observeBookmarks(),
        bookmarkUseCases.observeCategories(),
        bookmarkUseCases.observeSortOrder(),
        _selectedCategoryId,
    ) { bookmarks, categories, sortOrder, selectedCategoryId ->
        val validCategoryId = selectedCategoryId?.takeIf { id ->
            categories.any { it.id == id }
        }
        val filtered = if (validCategoryId == null) {
            bookmarks
        } else {
            bookmarks.filter { validCategoryId in it.categoryIds }
        }
        val sorted = when (sortOrder) {
            BookmarkSortOrder.DATE_DESC -> filtered.sortedByDescending { it.addedAt }
            BookmarkSortOrder.DATE_ASC -> filtered.sortedBy { it.addedAt }
            BookmarkSortOrder.TITLE_ASC -> filtered.sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
            BookmarkSortOrder.TITLE_DESC -> filtered.sortedWith(
                compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
        }
        BookmarksUiState(
            categories = categories,
            selectedCategoryId = validCategoryId,
            sortOrder = sortOrder,
            bookmarks = sorted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = BookmarksUiState(),
    )

    fun selectCategory(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
    }

    fun setSortOrder(sortOrder: BookmarkSortOrder) {
        bookmarkUseCases.setSortOrder(sortOrder)
    }

    fun saveBookmarkCategories(bookmark: Bookmark, categoryIds: Set<Long>) {
        viewModelScope.launch {
            bookmarkUseCases.saveBookmark(bookmark, categoryIds)
        }
    }

    fun removeBookmark(animeId: Int) {
        viewModelScope.launch {
            bookmarkUseCases.removeBookmark(animeId)
        }
    }

    suspend fun createCategory(name: String): CategoryMutationResult =
        viewModelScope.async { categoryActions.create(name) }.await()

    suspend fun renameCategory(categoryId: Long, newName: String): CategoryMutationResult =
        viewModelScope.async { categoryActions.rename(categoryId, newName) }.await()

    suspend fun countExclusiveBookmarks(categoryId: Long): Int =
        categoryActions.countExclusive(categoryId)

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            if (_selectedCategoryId.value == categoryId) {
                _selectedCategoryId.value = null
            }
            categoryActions.delete(categoryId)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
