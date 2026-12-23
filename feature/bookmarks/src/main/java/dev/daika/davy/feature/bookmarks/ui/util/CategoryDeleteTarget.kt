package dev.daika.davy.feature.bookmarks.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.daika.davy.core.domain.model.BookmarkCategory
import dev.daika.davy.core.ui.R

internal data class CategoryDeleteTarget(
    val category: BookmarkCategory,
    val exclusiveCount: Int,
)

@Composable
internal fun deleteCategoryConfirmationText(
    category: BookmarkCategory,
    exclusiveCount: Int,
): String = when {
    category.bookmarkCount == 0 -> stringResource(
        R.string.bookmarks_delete_category_message_empty,
        category.name,
    )

    exclusiveCount == 0 -> stringResource(
        R.string.bookmarks_delete_category_message_shared,
        category.name,
    )

    else -> pluralStringResource(
        R.plurals.bookmarks_delete_category_message_orphans,
        exclusiveCount,
        category.name,
        exclusiveCount,
    )
}
