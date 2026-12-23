package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.domain.model.CategoryValidationError
import dev.daika.davy.core.domain.repository.BookmarkCategoryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

const val MAX_CATEGORY_NAME_LENGTH = 50

class ObserveBookmarkCategoriesUseCase @Inject constructor(
    private val repository: BookmarkCategoryRepository,
) {
    operator fun invoke(): Flow<List<BookmarkCategory>> = repository.observeCategories()
}

class ValidateCategoryNameUseCase @Inject constructor() {
    operator fun invoke(
        rawName: String,
        existingCategories: List<BookmarkCategory>,
        excludeCategoryId: Long? = null,
    ): CategoryValidationError? {
        val trimmed = rawName.trim()
        return when {
            trimmed.isEmpty() -> CategoryValidationError.EMPTY
            trimmed.length > MAX_CATEGORY_NAME_LENGTH -> CategoryValidationError.TOO_LONG
            existingCategories.any { category ->
                category.id != excludeCategoryId && category.name.equals(trimmed, ignoreCase = true)
            } -> CategoryValidationError.DUPLICATE

            else -> null
        }
    }
}

class CreateBookmarkCategoryUseCase @Inject constructor(
    private val repository: BookmarkCategoryRepository,
    private val validateCategoryName: ValidateCategoryNameUseCase,
) {
    suspend operator fun invoke(
        rawName: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): CategoryMutationResult {
        val trimmed = rawName.trim()
        val existing = repository.getCategories()
        val error = validateCategoryName(trimmed, existing)
        if (error != null) {
            return CategoryMutationResult.Error(error)
        }
        val id = repository.createCategory(trimmed, nowMillis)
        return CategoryMutationResult.Success(id)
    }
}

class RenameBookmarkCategoryUseCase @Inject constructor(
    private val repository: BookmarkCategoryRepository,
    private val validateCategoryName: ValidateCategoryNameUseCase,
) {
    suspend operator fun invoke(
        categoryId: Long,
        rawName: String,
    ): CategoryMutationResult {
        val trimmed = rawName.trim()
        val existing = repository.getCategories()
        val error = validateCategoryName(trimmed, existing, excludeCategoryId = categoryId)
        if (error != null) {
            return CategoryMutationResult.Error(error)
        }
        repository.renameCategory(categoryId, trimmed)
        return CategoryMutationResult.Success(categoryId)
    }
}

class CountExclusiveCategoryBookmarksUseCase @Inject constructor(
    private val repository: BookmarkCategoryRepository,
) {
    suspend operator fun invoke(categoryId: Long): Int =
        repository.countExclusiveBookmarks(categoryId)
}

class DeleteBookmarkCategoryUseCase @Inject constructor(
    private val repository: BookmarkCategoryRepository,
) {
    suspend operator fun invoke(categoryId: Long) {
        repository.deleteCategoryWithOrphans(categoryId)
    }
}

class BookmarkCategoryActions @Inject constructor(
    val create: CreateBookmarkCategoryUseCase,
    val rename: RenameBookmarkCategoryUseCase,
    val countExclusive: CountExclusiveCategoryBookmarksUseCase,
    val delete: DeleteBookmarkCategoryUseCase,
)
