package dev.daika.davy.core.data.repository

import dev.daika.davy.core.data.local.WatchHistoryDao
import dev.daika.davy.core.data.local.WatchHistoryEntity
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalHistoryRepositoryTest {

    private val dao: WatchHistoryDao = mockk(relaxed = true)
    private val repository = LocalHistoryRepository(dao)

    private val sampleDomain = WatchHistoryItem(
        animeId = 1, title = "Test", poster = "p.jpg", status = AnimeStatus.RELEASED,
        episodeId = 10, episodeNumber = "1", translationTitle = "Dub",
        positionMs = 100L, durationMs = 1000L, availableEpisodes = 12,
        totalEpisodes = 12, airedEpisodes = 12, nextEpisodeAtSec = null,
        updatedAt = 1L, watchedAt = 2L
    )
    private val sampleEntity = WatchHistoryEntity.fromDomain(sampleDomain)

    @Test
    fun `observeHistory maps dao entities to domain`() = runTest {
        every { dao.observeHistory(20) } returns flowOf(listOf(sampleEntity))
        assertEquals(listOf(sampleDomain), repository.observeHistory(20).first())
    }

    @Test
    fun `getByAnimeId returns mapped domain item`() = runTest {
        coEvery { dao.getByAnimeId(1) } returns sampleEntity
        assertEquals(sampleDomain, repository.getByAnimeId(1))
    }

    @Test
    fun `observeByStatus maps dao entities to domain`() = runTest {
        every { dao.observeByStatus(AnimeStatus.RELEASED.id) } returns flowOf(listOf(sampleEntity))
        assertEquals(listOf(sampleDomain), repository.observeByStatus(AnimeStatus.RELEASED).first())
    }

    @Test
    fun `getByStatus maps dao entities to domain`() = runTest {
        coEvery { dao.getByStatus(AnimeStatus.RELEASED.id) } returns listOf(sampleEntity)
        assertEquals(listOf(sampleDomain), repository.getByStatus(AnimeStatus.RELEASED))
    }

    @Test
    fun `upsert updateSyncState remove and clear delegate to dao`() = runTest {
        repository.upsert(sampleDomain)
        repository.updateSyncState(1, SyncState.SYNCED)
        repository.remove(1)
        repository.clear()

        coVerify { dao.upsert(sampleEntity) }
        coVerify { dao.updateSyncState(1, "SYNCED") }
        coVerify { dao.deleteByAnimeId(1) }
        coVerify { dao.clearAll() }
    }
}
