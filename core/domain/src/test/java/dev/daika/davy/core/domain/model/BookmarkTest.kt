package dev.daika.davy.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BookmarkTest {

    @Test
    fun `toAnime maps bookmark metadata fields`() {
        val bookmark = Bookmark(
            animeId = 42,
            title = "Frieren",
            poster = "frieren.jpg",
            status = AnimeStatus.ONGOING,
            addedAt = 1234L,
            categoryIds = setOf(1L, 2L),
        )

        val anime = bookmark.toAnime()

        assertEquals(42, anime.id)
        assertEquals("Frieren", anime.title)
        assertEquals("frieren.jpg", anime.poster)
        assertEquals(AnimeStatus.ONGOING, anime.status)
        assertEquals("", anime.description)
        assertEquals("", anime.url)
    }
}
