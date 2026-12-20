package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeEpisode
import dev.daika.davy.core.domain.model.AnimePlayer
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AnimeTranslation
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.notification.EpisodeCheckSchedulePlanner
import dev.daika.davy.core.domain.repository.FakeAnimeRepository
import dev.daika.davy.core.domain.repository.FakeHistoryRepository
import dev.daika.davy.core.domain.repository.FakeNotificationPreferencesRepository
import dev.daika.davy.core.domain.repository.PlayerSupportChecker
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CheckOngoingEpisodesUseCaseTest {

    private lateinit var historyRepository: FakeHistoryRepository
    private lateinit var animeRepository: FakeAnimeRepository
    private lateinit var notificationPrefs: FakeNotificationPreferencesRepository
    private lateinit var useCase: CheckOngoingEpisodesUseCase

    @Before
    fun setup() {
        historyRepository = FakeHistoryRepository()
        animeRepository = FakeAnimeRepository()
        notificationPrefs = FakeNotificationPreferencesRepository()
        notificationPrefs.setNotificationsEnabled(true)
        notificationPrefs.setAutoNotifyAllOngoing(true)

        val supportChecker = PlayerSupportChecker { true }
        val syncWatchHistoryItemUseCase = SyncWatchHistoryItemUseCase(
            getAnimeDetailsUseCase = GetAnimeDetailsUseCase(animeRepository, supportChecker),
            getAnimeVideosUseCase = GetAnimeVideosUseCase(animeRepository),
            supportChecker = supportChecker,
            repository = historyRepository,
        )
        useCase = CheckOngoingEpisodesUseCase(
            historyRepository = historyRepository,
            notificationPreferencesRepository = notificationPrefs,
            syncWatchHistoryItemUseCase = syncWatchHistoryItemUseCase,
            schedulePlanner = EpisodeCheckSchedulePlanner(),
        )
    }

    private fun sampleItem(
        animeId: Int = 1,
        status: AnimeStatus = AnimeStatus.ONGOING,
        episodeNumber: String = "5",
        watchedEpisodesCount: Int = 4,
        availableEpisodes: Int = 5,
        airedEpisodes: Int = 5,
        nextEpisodeAtSec: Long? = 1000L,
        updatedAt: Long = 0L,
    ) = WatchHistoryItem(
        animeId = animeId,
        title = "Frieren",
        poster = "poster.jpg",
        status = status,
        episodeId = 50,
        episodeNumber = episodeNumber,
        translationTitle = "AniLibria",
        positionMs = 100L,
        durationMs = 1000L,
        watchedEpisodesCount = watchedEpisodesCount,
        availableEpisodes = availableEpisodes,
        totalEpisodes = 28,
        airedEpisodes = airedEpisodes,
        nextEpisodeAtSec = nextEpisodeAtSec,
        updatedAt = updatedAt,
        watchedAt = 1000L,
    )

    @Test
    fun `returns empty and null delay when global notifications disabled`() = runTest {
        notificationPrefs.setNotificationsEnabled(false)
        historyRepository.upsert(sampleItem())

        val result = useCase(nowMillis = 5_000_000L)

        assertTrue(result.newReleases.isEmpty())
        assertNull(result.nextCheckDelay)
        assertNull(animeRepository.lastRequestedAnimeId)
    }

    @Test
    fun `skips muted anime and returns null delay if none tracked`() = runTest {
        historyRepository.upsert(sampleItem(animeId = 1))
        notificationPrefs.setAnimeNotificationEnabled(1, false)

        val result = useCase(nowMillis = 5_000_000L)

        assertTrue(result.newReleases.isEmpty())
        assertNull(result.nextCheckDelay)
        assertNull(animeRepository.lastRequestedAnimeId)
    }

    @Test
    fun `detects new episode in any dubbing when nextEpisodeAtSec passed`() = runTest {
        val nowMillis = 5_000_000L
        historyRepository.upsert(sampleItem(animeId = 1, availableEpisodes = 5, nextEpisodeAtSec = 1000L))
        animeRepository.animeDetailsToReturn = Anime(
            id = 1,
            title = "Frieren",
            description = "",
            url = "",
            poster = "poster.jpg",
            status = AnimeStatus.ONGOING,
            totalEpisodes = 28,
            airedEpisodes = 6,
            nextEpisodeDate = (nowMillis / 1000L) + 86_400L,
            translations = listOf(
                AnimeTranslation(
                    title = "AnotherDub",
                    availablePlayers = listOf(
                        AnimePlayer("Kodik", listOf(AnimeEpisode(60, "6", "//u")))
                    )
                )
            )
        )

        val result = useCase(nowMillis = nowMillis)

        assertEquals(1, result.newReleases.size)
        assertEquals(1, result.newReleases[0].animeId)
        assertEquals(5, result.newReleases[0].previousEpisode)
        assertEquals(6, result.newReleases[0].newEpisode)
        assertEquals(6, notificationPrefs.getLastNotifiedEpisode(1))
        assertEquals(true, animeRepository.lastForceRefresh)
        assertEquals(6, historyRepository.getByAnimeId(1)?.availableEpisodes)
        assertFalse(result.hadErrors)
    }

    @Test
    fun `does not duplicate notification for already notified episode`() = runTest {
        val nowMillis = 5_000_000L
        historyRepository.upsert(
            sampleItem(animeId = 1, availableEpisodes = 5, airedEpisodes = 6, nextEpisodeAtSec = 9_999_999L)
        )
        notificationPrefs.setLastNotifiedEpisode(1, 6)
        animeRepository.videosToReturn = listOf(
            AnimeTranslation(
                title = "Dub",
                availablePlayers = listOf(
                    AnimePlayer("Kodik", listOf(AnimeEpisode(60, "6", "//u")))
                )
            )
        )

        val result = useCase(nowMillis = nowMillis)

        assertTrue(result.newReleases.isEmpty())
        assertEquals(6, historyRepository.getByAnimeId(1)?.availableEpisodes)
    }

    @Test
    fun `fetches only videos when waiting for upload`() = runTest {
        val nowMillis = 5_000_000L
        historyRepository.upsert(
            sampleItem(
                animeId = 1,
                availableEpisodes = 5,
                airedEpisodes = 6,
                nextEpisodeAtSec = (nowMillis / 1000L) + 86_400L
            )
        )
        animeRepository.videosToReturn = listOf(
            AnimeTranslation(
                title = "Dub",
                availablePlayers = listOf(
                    AnimePlayer("Kodik", listOf(AnimeEpisode(60, "6", "//u")))
                )
            )
        )

        val result = useCase(nowMillis = nowMillis)

        assertEquals(1, result.newReleases.size)
        assertEquals(6, result.newReleases[0].newEpisode)
        assertNull(animeRepository.lastNeedVideos)
        assertEquals(true, animeRepository.lastForceRefresh)
    }

    @Test
    fun `reports hadErrors when repository throws`() = runTest {
        historyRepository.upsert(sampleItem(animeId = 1, nextEpisodeAtSec = 100L))
        animeRepository.shouldThrowError = true

        val result = useCase(nowMillis = 5_000_000L)

        assertTrue(result.newReleases.isEmpty())
        assertTrue(result.hadErrors)
    }
}
