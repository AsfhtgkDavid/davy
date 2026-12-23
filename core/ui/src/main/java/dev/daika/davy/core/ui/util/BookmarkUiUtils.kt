package dev.daika.davy.core.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.daika.davy.core.domain.model.CategoryValidationError
import dev.daika.davy.core.domain.usecase.MAX_CATEGORY_NAME_LENGTH
import dev.daika.davy.core.ui.R

@Composable
fun CategoryValidationError.toDisplayMessage(): String = when (this) {
    CategoryValidationError.EMPTY -> stringResource(R.string.bookmarks_error_category_empty)
    CategoryValidationError.TOO_LONG -> stringResource(
        R.string.bookmarks_error_category_too_long,
        MAX_CATEGORY_NAME_LENGTH,
    )
    CategoryValidationError.DUPLICATE -> stringResource(R.string.bookmarks_error_category_duplicate)
}
