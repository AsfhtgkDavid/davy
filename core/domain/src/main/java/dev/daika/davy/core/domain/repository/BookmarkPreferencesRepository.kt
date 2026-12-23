package dev.daika.davy.core.domain.repository

import dev.daika.davy.core.domain.model.BookmarkSortOrder
import kotlinx.coroutines.flow.StateFlow

interface BookmarkPreferencesRepository {
    val sortOrder: StateFlow<BookmarkSortOrder>
    fun setSortOrder(sortOrder: BookmarkSortOrder)
}
