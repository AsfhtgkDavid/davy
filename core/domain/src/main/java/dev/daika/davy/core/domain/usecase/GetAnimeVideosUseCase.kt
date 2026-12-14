package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.repository.AnimeRepository
import javax.inject.Inject

class GetAnimeVideosUseCase @Inject constructor(
    private val repository: AnimeRepository
) {
    suspend operator fun invoke(id: Int, forceRefresh: Boolean = false) =
        repository.getAnimeVideos(id, forceRefresh)
}
