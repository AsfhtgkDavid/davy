package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeEpisode
import dev.daika.davy.core.domain.model.AnimePlayer
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AnimeTranslation
import dev.daika.davy.core.domain.model.SyncState
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.repository.FakeAnimeRepository
import dev.daika.davy.core.domain.repository.FakeHistoryRepository
import dev.daika.davy.core.domain.repository.FakeNotificationPreferencesRepository
import dev.daika.davy.core.domain.repository.PlayerSupportChecker
import dev.daika.davy.core.domain.tracker.TrackingProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryUseCasesTest {

    private lateinit var historyRepository: FakeHistoryRepository
    private lateinit var animeRepository: FakeAnimeRepository
    private lateinit var notificationPreferences: FakeNotificationPreferencesRepository

    @Before
    fun setup() {
        historyRepository = FakeHistoryRepository()
        animeRepository = FakeAnimeRepository()
        notificationPreferences = FakeNotificationPreferencesRepository()
    }

    private fun createRefreshUseCase(): RefreshWatchHistoryItemUseCase {
        val supportChecker = PlayerSupportChecker { true }
        val syncUseCase = SyncWatchHistoryItemUseCase(
            getAnimeDetailsUseCase = GetAnimeDetailsUseCase(animeRepository, supportChecker),
            getAnimeVideosUseCase = GetAnimeVideosUseCase(animeRepository),
            supportChecker = supportChecker,
            repository = historyRepository,
        )
        return RefreshWatchHistoryItemUseCase(syncUseCase)
    }

    private class FakeTrackingProvider(
        override val id: String = "mal",
        var authorized: Boolean = true,
        var syncResult: Result<Unit> = Result.success(Unit)
    ) : TrackingProvider {
        val syncedItems = mutableListOf<WatchHistoryItem>()

        override suspend fun isAuthorized(): Boolean = authorized

        override suspend fun syncProgress(item: WatchHistoryItem): Result<Unit> {
            syncedItems.add(item)
            return syncResult
        }

        override suspend fun pullRemoteHistory(): Result<List<WatchHistoryItem>> =
            Result.success(emptyList())
    }

    private fun sampleItem(
        animeId: Int = 1,
        episodeNumber: String = "5",
        positionMs: Long = 500L,
        durationMs: Long = 1000L,
        watchedEpisodesCount: Int = 0,
        availableEpisodes: Int = 5,
        airedEpisodes: Int = 5,
        totalEpisodes: Int = 12,
        nextEpisodeAtSec: Long? = null,
        updatedAt: Long = 0L,
        watchedAt: Long = 1000L,
        malId: Int? = null
    ) = WatchHistoryItem(
        animeId = animeId,
        malId = malId,
        title = "Test",
        poster = "p.jpg",
        status = AnimeStatus.ONGOING,
        episodeId = 100,
        episodeNumber = episodeNumber,
        translationTitle = "Dub",
        positionMs = positionMs,
        durationMs = durationMs,
        watchedEpisodesCount = watchedEpisodesCount,
        availableEpisodes = availableEpisodes,
        totalEpisodes = totalEpisodes,
        airedEpisodes = airedEpisodes,
        nextEpisodeAtSec = nextEpisodeAtSec,
        updatedAt = updatedAt,
        watchedAt = watchedAt
    )

    @Test
    fun `ObserveHistory ObserveAnimeHistory GetAnimeHistory and RemoveHistoryItem work with repository`() =
        runTest {
            val item1 = sampleItem(animeId = 1, watchedAt = 100L)
            val item2 = sampleItem(animeId = 2, watchedAt = 200L)
            historyRepository.upsert(item1)
            historyRepository.upsert(item2)

            assertEquals(listOf(item2, item1), ObserveHistoryUseCase(historyRepository)(10).first())
            assertEquals(item1, ObserveAnimeHistoryUseCase(historyRepository)(1).first())
            assertEquals(item2, GetAnimeHistoryUseCase(historyRepository)(2))

            RemoveHistoryItemUseCase(historyRepository, notificationPreferences)(1)
            assertNull(GetAnimeHistoryUseCase(historyRepository)(1))
        }

    @Test
    fun `SaveWatchProgressUseCase saves LOCAL_ONLY and preserves existing malId and max watched count`() =
        runTest {
            historyRepository.upsert(sampleItem(watchedEpisodesCount = 4, malId = 999))

            val useCase = SaveWatchProgressUseCase(historyRepository, emptySet(), this)
            useCase(sampleItem(episodeNumber = "5", positionMs = 950L, durationMs = 1000L))
            advanceUntilIdle()

            val saved = historyRepository.getByAnimeId(1)!!
            assertEquals(999, saved.malId)
            assertEquals(5, saved.watchedEpisodesCount)
            assertEquals(SyncState.LOCAL_ONLY, saved.syncState)
        }

    @Test
    fun `SaveWatchProgressUseCase syncs with authorized providers when episode completed`() =
        runTest {
            val provider =
                FakeTrackingProvider(authorized = true, syncResult = Result.success(Unit))

            val useCase = SaveWatchProgressUseCase(historyRepository, setOf(provider), this)
            useCase(sampleItem(episodeNumber = "3", positionMs = 950L, durationMs = 1000L))
            advanceUntilIdle()

            assertEquals(1, provider.syncedItems.size)
            assertEquals(SyncState.SYNCED, historyRepository.getByAnimeId(1)?.syncState)
        }

    @Test
    fun `SaveWatchProgressUseCase keeps PENDING_SYNC when provider sync fails`() = runTest {
        val provider = FakeTrackingProvider(
            authorized = true,
            syncResult = Result.failure(RuntimeException("fail"))
        )

        val useCase = SaveWatchProgressUseCase(historyRepository, setOf(provider), this)
        useCase(sampleItem(episodeNumber = "3", positionMs = 950L, durationMs = 1000L))
        advanceUntilIdle()

        assertEquals(1, provider.syncedItems.size)
        assertEquals(SyncState.PENDING_SYNC, historyRepository.getByAnimeId(1)?.syncState)
    }

    @Test
    fun `RefreshWatchHistoryItemUseCase skips refresh within cooldown`() = runTest {
        val useCase = createRefreshUseCase()

        val item = sampleItem(availableEpisodes = 4, airedEpisodes = 5, updatedAt = 10_000L)
        val result = useCase(item, nowMillis = 10_000L + 1_000L)

        assertEquals(Result.success(item), result)
        assertNull(animeRepository.lastRequestedAnimeId)
    }

    @Test
    fun `RefreshWatchHistoryItemUseCase fetches full details when nextEpisodeAtSec passed`() =
        runTest {
            val item = sampleItem(nextEpisodeAtSec = 1000L, updatedAt = 0L)
            historyRepository.upsert(item)
            animeRepository.animeDetailsToReturn = Anime(
                id = 1,
                title = "Test",
                description = "",
                url = "",
                poster = "",
                status = AnimeStatus.RELEASED,
                totalEpisodes = 12,
                airedEpisodes = 12,
                nextEpisodeDate = null,
                translations = listOf(
                    AnimeTranslation(
                        "Dub",
                        listOf(AnimePlayer("Kodik", listOf(AnimeEpisode(1, "12", "//u"))))
                    )
                )
            )

            val useCase = createRefreshUseCase()

            val result = useCase(item, nowMillis = 5_000_000L)

            assertTrue(result.isSuccess)
            val updated = historyRepository.getByAnimeId(1)!!
            assertEquals(AnimeStatus.RELEASED, updated.status)
            assertEquals(12, updated.availableEpisodes)
            assertEquals(12, updated.airedEpisodes)
            assertEquals(5_000_000L, updated.updatedAt)
            assertEquals(true, animeRepository.lastNeedVideos)
        }

    @Test
    fun `RefreshWatchHistoryItemUseCase fetches only videos when waitingForUpload`() = runTest {
        val item = sampleItem(
            availableEpisodes = 5,
            airedEpisodes = 6,
            nextEpisodeAtSec = 9_999_999L,
            updatedAt = 0L
        )
        historyRepository.upsert(item)
        animeRepository.videosToReturn = listOf(
            AnimeTranslation(
                "Dub",
                listOf(AnimePlayer("Kodik", listOf(AnimeEpisode(1, "6", "//u"))))
            )
        )

        val useCase = createRefreshUseCase()

        val result = useCase(item, nowMillis = 5_000_000L)

        assertTrue(result.isSuccess)
        assertEquals(6, historyRepository.getByAnimeId(1)?.availableEpisodes)
        assertNull(animeRepository.lastNeedVideos)
        assertEquals(1, animeRepository.lastRequestedAnimeId)
    }

    @Test
    fun `RefreshWatchHistoryItemUseCase does not recreate item if removed before upsert`() =
        runTest {
            val item = sampleItem(
                availableEpisodes = 5,
                airedEpisodes = 6,
                nextEpisodeAtSec = 9_999_999L,
                updatedAt = 0L
            )
            animeRepository.videosToReturn = listOf(
                AnimeTranslation(
                    "Dub",
                    listOf(AnimePlayer("Kodik", listOf(AnimeEpisode(1, "6", "//u"))))
                )
            )

            val useCase = createRefreshUseCase()

            val result = useCase(item, nowMillis = 5_000_000L)

            assertTrue(result.isSuccess)
            assertNull(historyRepository.getByAnimeId(item.animeId))
        }

    @Test
    fun `SyncWatchHistoryItemUseCase respects onlySupportedPlayers when fetchDetails is true`() =
        runTest {
            val item = sampleItem(availableEpisodes = 5, nextEpisodeAtSec = 1000L, updatedAt = 0L)
            historyRepository.upsert(item)
            animeRepository.animeDetailsToReturn = Anime(
                id = 1,
                title = "Test",
                description = "",
                url = "",
                poster = "",
                status = AnimeStatus.ONGOING,
                totalEpisodes = 12,
                airedEpisodes = 6,
                nextEpisodeDate = null,
                translations = listOf(
                    AnimeTranslation(
                        "Dub",
                        listOf(
                            AnimePlayer("Kodik", listOf(AnimeEpisode(1, "5", "//u"))),
                            AnimePlayer("Unsupported", listOf(AnimeEpisode(2, "6", "//u"))),
                        )
                    )
                )
            )

            val supportChecker = PlayerSupportChecker { it == "Kodik" }
            val syncUseCase = SyncWatchHistoryItemUseCase(
                getAnimeDetailsUseCase = GetAnimeDetailsUseCase(animeRepository, supportChecker),
                getAnimeVideosUseCase = GetAnimeVideosUseCase(animeRepository),
                supportChecker = supportChecker,
                repository = historyRepository,
            )

            val filtered = syncUseCase(
                animeId = 1,
                fetchDetails = true,
                onlySupportedPlayers = true,
                nowMillis = 5_000_000L,
            )
            assertEquals(5, filtered?.availableEpisodes)

            val unfiltered = syncUseCase(
                animeId = 1,
                fetchDetails = true,
                onlySupportedPlayers = false,
                nowMillis = 6_000_000L,
            )
            assertEquals(6, unfiltered?.availableEpisodes)
        }
}
