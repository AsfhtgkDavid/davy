package dev.daika.davy.core.domain.model

enum class AnimeSeason(
    val title: String
) {
    WINTER("Winter"),
    SPRING("Spring"),
    SUMMER("Summer"),
    AUTUMN("Autumn");

    companion object {
        private const val SEASON_WINTER = 1
        private const val SEASON_SPRING = 2
        private const val SEASON_SUMMER = 3
        private const val SEASON_AUTUMN = 4

        fun fromSeasonNumber(season: Int): AnimeSeason {
            return when (season) {
                SEASON_WINTER -> WINTER
                SEASON_SPRING -> SPRING
                SEASON_SUMMER -> SUMMER
                SEASON_AUTUMN -> AUTUMN
                else -> throw IllegalArgumentException("Invalid season number: $season")
            }
        }
    }
}
