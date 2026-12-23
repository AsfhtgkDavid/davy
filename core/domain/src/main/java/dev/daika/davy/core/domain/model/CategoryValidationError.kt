package dev.daika.davy.core.domain.model

enum class CategoryValidationError {
    EMPTY,
    TOO_LONG,
    DUPLICATE,
}

sealed interface CategoryMutationResult {
    data class Success(val categoryId: Long) : CategoryMutationResult
    data class Error(val error: CategoryValidationError) : CategoryMutationResult
}
