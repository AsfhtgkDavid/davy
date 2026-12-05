package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeEpisode
import dev.daika.davy.core.domain.model.AnimePlayer
import dev.daika.davy.core.domain.model.AnimeRating
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AnimeTranslation
import dev.daika.davy.core.domain.repository.FakeAnimeRepository
import dev.daika.davy.core.domain.repository.PlayerSupportChecker
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GetAnimeDetailsUseCaseTest {
    private lateinit var repository: FakeAnimeRepository
    private var supportedUrls: Set<String> = emptySet()
    private lateinit var supportChecker: PlayerSupportChecker
    private lateinit var useCase: GetAnimeDetailsUseCase

    @Before
    fun setup() {
        repository = FakeAnimeRepository()
        supportedUrls = emptySet()
        supportChecker = PlayerSupportChecker { url -> url in supportedUrls }
        useCase = GetAnimeDetailsUseCase(repository, supportChecker)
    }

    @Test
    fun `invoke with default needVideos passes false and requested id`() = runTest {
        val anime = Anime(
            id = 42,
            title = "Attack on Titan",
            description = "Desc",
            url = "aot",
            poster = "poster.jpg",
            rating = AnimeRating(9.0, 500),
            status = AnimeStatus.RELEASED
        )
        repository.animeDetailsToReturn = anime

        val result = useCase(id = 42)

        assertEquals(anime, result)
        assertEquals(42, repository.lastRequestedAnimeId)
        assertEquals(false, repository.lastNeedVideos)
    }

    @Test
    fun `invoke with needVideos true passes true and requested id`() = runTest {
        useCase(id = 100, needVideos = true)

        assertEquals(100, repository.lastRequestedAnimeId)
        assertEquals(true, repository.lastNeedVideos)
    }

    @Test
    fun `invoke filters out unsupported players and empty translations by default`() = runTest {
        supportedUrls = setOf("//kodik.cc/ep1")
        val supportedPlayer = AnimePlayer(
            player = "Kodik",
            episodes = listOf(AnimeEpisode(1, "1", "//kodik.cc/ep1"))
        )
        val unsupportedPlayer = AnimePlayer(
            player = "Unsupported",
            episodes = listOf(AnimeEpisode(2, "1", "//unknown.tv/ep1"))
        )
        val anime = Anime(
            id = 7,
            title = "Frieren",
            description = "Desc",
            url = "frieren",
            poster = "poster.jpg",
            status = AnimeStatus.RELEASED,
            translations = listOf(
                AnimeTranslation("AniLibria", listOf(supportedPlayer, unsupportedPlayer)),
                AnimeTranslation("OtherDub", listOf(unsupportedPlayer))
            )
        )
        repository.animeDetailsToReturn = anime

        val result = useCase(id = 7, needVideos = true)

        assertEquals(
            listOf(AnimeTranslation("AniLibria", listOf(supportedPlayer))),
            result.translations
        )
    }

    @Test
    fun `invoke with onlySupportedPlayers false returns unfiltered translations`() = runTest {
        val unsupportedPlayer = AnimePlayer(
            player = "Unsupported",
            episodes = listOf(AnimeEpisode(2, "1", "//unknown.tv/ep1"))
        )
        val translations = listOf(AnimeTranslation("OtherDub", listOf(unsupportedPlayer)))
        val anime = Anime(
            id = 8,
            title = "Frieren",
            description = "Desc",
            url = "frieren",
            poster = "poster.jpg",
            status = AnimeStatus.RELEASED,
            translations = translations
        )
        repository.animeDetailsToReturn = anime

        val result = useCase(id = 8, needVideos = true, onlySupportedPlayers = false)

        assertEquals(translations, result.translations)
    }

    @Test(expected = IllegalStateException::class)
    fun `invoke propagates repository exceptions`() = runTest {
        repository.shouldThrowError = true
        useCase(id = 1)
    }
}