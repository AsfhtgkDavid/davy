package dev.daika.davy.core.data.preference

import android.content.Context
import android.content.SharedPreferences
import dev.daika.davy.core.domain.model.BookmarkSortOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class BookmarkPreferencesTest {

    private val context: Context = mockk()
    private val sharedPreferences: SharedPreferences = mockk()
    private val editor: SharedPreferences.Editor = mockk(relaxed = true)

    @Before
    fun setup() {
        every {
            context.getSharedPreferences(
                BookmarkPreferences.PREFS_NAME,
                Context.MODE_PRIVATE,
            )
        } returns sharedPreferences
        every { sharedPreferences.edit() } returns editor
    }

    @Test
    fun `sortOrder defaults to DATE_DESC when nothing is saved`() {
        every { sharedPreferences.getString(BookmarkPreferences.KEY_SORT_ORDER, null) } returns null

        val preferences = BookmarkPreferences(context)

        assertEquals(BookmarkSortOrder.DATE_DESC, preferences.sortOrder.value)
    }

    @Test
    fun `sortOrder restores saved enum value`() {
        every {
            sharedPreferences.getString(BookmarkPreferences.KEY_SORT_ORDER, null)
        } returns BookmarkSortOrder.TITLE_ASC.name

        val preferences = BookmarkPreferences(context)

        assertEquals(BookmarkSortOrder.TITLE_ASC, preferences.sortOrder.value)
    }

    @Test
    fun `sortOrder falls back to DATE_DESC when corrupted value is saved`() {
        every {
            sharedPreferences.getString(BookmarkPreferences.KEY_SORT_ORDER, null)
        } returns "CORRUPTED_VALUE"

        val preferences = BookmarkPreferences(context)

        assertEquals(BookmarkSortOrder.DATE_DESC, preferences.sortOrder.value)
    }

    @Test
    fun `setSortOrder persists value and updates StateFlow`() {
        every { sharedPreferences.getString(BookmarkPreferences.KEY_SORT_ORDER, null) } returns null
        val preferences = BookmarkPreferences(context)

        preferences.setSortOrder(BookmarkSortOrder.TITLE_DESC)

        verify { editor.putString(BookmarkPreferences.KEY_SORT_ORDER, BookmarkSortOrder.TITLE_DESC.name) }
        verify { editor.apply() }
        assertEquals(BookmarkSortOrder.TITLE_DESC, preferences.sortOrder.value)
    }
}
