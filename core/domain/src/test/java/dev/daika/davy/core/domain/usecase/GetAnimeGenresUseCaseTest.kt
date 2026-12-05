package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.FilterOption
import dev.daika.davy.core.domain.repository.FakeAnimeRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GetAnimeGenresUseCaseTest {

    private lateinit var repository: FakeAnimeRepository
    private lateinit var useCase: GetAnimeGenresUseCase

    @Before
    fun setup() {
        repository = FakeAnimeRepository()
        useCase = GetAnimeGenresUseCase(repository)
    }

    @Test
    fun `invoke calls repository getAnimeGenres and returns list`() = runTest {
        val genres = listOf(
            FilterOption(id = "action", title = "Action"),
            FilterOption(id = "comedy", title = "Comedy")
        )
        repository.genresToReturn = genres

        val actual = useCase()

        assertEquals(genres, actual)
    }

    @Test(expected = IllegalStateException::class)
    fun `invoke propagates repository exceptions`() = runTest {
        repository.shouldThrowError = true
        useCase()
    }
}
