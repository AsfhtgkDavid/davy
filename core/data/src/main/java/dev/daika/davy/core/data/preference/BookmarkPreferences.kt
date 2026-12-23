package dev.daika.davy.core.data.preference

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import dev.daika.davy.core.domain.repository.BookmarkPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookmarkPreferences @Inject constructor(
    @ApplicationContext context: Context,
) : BookmarkPreferencesRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _sortOrder = MutableStateFlow(readSortOrder())
    override val sortOrder: StateFlow<BookmarkSortOrder> = _sortOrder.asStateFlow()

    override fun setSortOrder(sortOrder: BookmarkSortOrder) {
        prefs.edit { putString(KEY_SORT_ORDER, sortOrder.name) }
        _sortOrder.value = sortOrder
    }

    private fun readSortOrder(): BookmarkSortOrder {
        val saved = prefs.getString(KEY_SORT_ORDER, null) ?: return BookmarkSortOrder.DATE_DESC
        return BookmarkSortOrder.entries.firstOrNull { it.name == saved }
            ?: BookmarkSortOrder.DATE_DESC
    }

    companion object {
        internal const val PREFS_NAME = "davy_bookmark_prefs"
        internal const val KEY_SORT_ORDER = "key_bookmark_sort_order"
    }
}
