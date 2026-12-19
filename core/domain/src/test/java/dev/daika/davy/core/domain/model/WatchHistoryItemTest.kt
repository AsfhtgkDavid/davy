package dev.daika.davy.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchHistoryItemTest {

    private fun createItem(positionMs: Long, durationMs: Long) = WatchHistoryItem(
        animeId = 1,
        title = "Frieren",
        poster = "poster.jpg",
        status = AnimeStatus.ONGOING,
        episodeId = 10,
        episodeNumber = "5",
        translationTitle = "AniLibria",
        positionMs = positionMs,
        durationMs = durationMs,
        availableEpisodes = 10,
        totalEpisodes = 28,
        airedEpisodes = 10,
        nextEpisodeAtSec = null,
        updatedAt = 100L,
        watchedAt = 200L
    )

    @Test
    fun `progressFraction calculates clamped ratio and handles zero duration`() {
        assertEquals(0f, createItem(1000L, 0L).progressFraction, 0.0001f)
        assertEquals(0.5f, createItem(500L, 1000L).progressFraction, 0.0001f)
        assertEquals(1f, createItem(1500L, 1000L).progressFraction, 0.0001f)
        assertEquals(0f, createItem(-100L, 1000L).progressFraction, 0.0001f)
    }

    @Test
    fun `isEpisodeCompleted is true at or above 90 percent with positive duration`() {
        assertFalse(createItem(0L, 0L).isEpisodeCompleted)
        assertFalse(createItem(899L, 1000L).isEpisodeCompleted)
        assertTrue(createItem(900L, 1000L).isEpisodeCompleted)
        assertTrue(createItem(1000L, 1000L).isEpisodeCompleted)
    }

    @Test
    fun `toAnime maps basic fields`() {
        val anime = createItem(0L, 1000L).toAnime()
        assertEquals(1, anime.id)
        assertEquals("Frieren", anime.title)
        assertEquals("poster.jpg", anime.poster)
        assertEquals(AnimeStatus.ONGOING, anime.status)
    }
}
