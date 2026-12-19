package dev.daika.davy.core.data.local

import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchHistoryEntityTest {

    @Test
    fun `fromDomain and toDomain preserve all fields`() {
        val domain = WatchHistoryItem(
            animeId = 7,
            malId = 52991,
            title = "Frieren",
            poster = "poster.jpg",
            status = AnimeStatus.ONGOING,
            episodeId = 101,
            episodeNumber = "12",
            translationTitle = "AniLibria",
            positionMs = 123_456L,
            durationMs = 1_440_000L,
            watchedEpisodesCount = 11,
            availableEpisodes = 14,
            totalEpisodes = 28,
            airedEpisodes = 15,
            nextEpisodeAtSec = 1_700_000_000L,
            updatedAt = 5000L,
            watchedAt = 6000L,
            syncState = SyncState.SYNCED
        )

        val roundTrip = WatchHistoryEntity.fromDomain(domain).toDomain()
        assertEquals(domain, roundTrip)
    }

    @Test
    fun `toDomain falls back to defaults for unknown statusId and syncState`() {
        val entity = WatchHistoryEntity(
            animeId = 1, malId = null, title = "T", poster = "P",
            statusId = 999, episodeId = 1, episodeNumber = "1",
            translationTitle = "Dub", positionMs = 0L, durationMs = 100L,
            watchedEpisodesCount = 0, availableEpisodes = 1, totalEpisodes = 12,
            airedEpisodes = 1, nextEpisodeAtSec = null, updatedAt = 0L,
            watchedAt = 0L, syncState = "CORRUPTED_VALUE"
        )

        val domain = entity.toDomain()
        assertEquals(AnimeStatus.RELEASED, domain.status)
        assertEquals(SyncState.LOCAL_ONLY, domain.syncState)
    }
}
