package dev.daika.davy.feature.bookmarks.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import dev.daika.davy.core.ui.R

@Composable
internal fun BookmarkSortOrder.toDisplayTitle(): String = when (this) {
    BookmarkSortOrder.DATE_DESC -> stringResource(R.string.bookmarks_sort_date_desc)
    BookmarkSortOrder.DATE_ASC -> stringResource(R.string.bookmarks_sort_date_asc)
    BookmarkSortOrder.TITLE_ASC -> stringResource(R.string.bookmarks_sort_title_asc)
    BookmarkSortOrder.TITLE_DESC -> stringResource(R.string.bookmarks_sort_title_desc)
}
