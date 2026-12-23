package dev.daika.davy.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.daika.davy.core.domain.model.BookmarkSortOrder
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

@Composable
fun BookmarkSortOrder.toDisplayTitle(): String = when (this) {
    BookmarkSortOrder.DATE_DESC -> stringResource(R.string.bookmarks_sort_date_desc)
    BookmarkSortOrder.DATE_ASC -> stringResource(R.string.bookmarks_sort_date_asc)
    BookmarkSortOrder.TITLE_ASC -> stringResource(R.string.bookmarks_sort_title_asc)
    BookmarkSortOrder.TITLE_DESC -> stringResource(R.string.bookmarks_sort_title_desc)
}
