package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.AnimeTranslation
import dev.daika.davy.core.domain.repository.FakeAnimeRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GetAnimeVideosUseCaseTest {

    private lateinit var repository: FakeAnimeRepository
    private lateinit var useCase: GetAnimeVideosUseCase

    @Before
    fun setup() {
        repository = FakeAnimeRepository()
        useCase = GetAnimeVideosUseCase(repository)
    }

    @Test
    fun `invoke delegates to repository getAnimeVideos`() = runTest {
        val expected = listOf(AnimeTranslation("AniLibria", emptyList()))
        repository.videosToReturn = expected

        val result = useCase(42)

        assertEquals(expected, result)
        assertEquals(42, repository.lastRequestedAnimeId)
    }

    @Test(expected = IllegalStateException::class)
    fun `invoke propagates repository exceptions`() = runTest {
        repository.shouldThrowError = true
        useCase(42)
    }
}
