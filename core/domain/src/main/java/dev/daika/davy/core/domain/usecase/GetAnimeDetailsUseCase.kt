package dev.daika.davy.core.domain.usecase

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.filterSupportedPlayers
import dev.daika.davy.core.domain.model.sortedByPopularity
import dev.daika.davy.core.domain.repository.AnimeRepository
import dev.daika.davy.core.domain.repository.PlayerSupportChecker
import javax.inject.Inject

class GetAnimeDetailsUseCase @Inject constructor(
    private val repository: AnimeRepository,
    private val supportChecker: PlayerSupportChecker
) {
    suspend operator fun invoke(
        id: Int,
        needVideos: Boolean = false,
        onlySupportedPlayers: Boolean = true,
        forceRefresh: Boolean = false
    ): Anime {
        val anime = repository.getAnimeDetails(id, needVideos, forceRefresh)
        return if (onlySupportedPlayers) {
            anime.copy(
                translations = anime.translations
                    .filterSupportedPlayers(supportChecker)
                    .sortedByPopularity()
            )
        } else {
            anime
        }
    }
}
