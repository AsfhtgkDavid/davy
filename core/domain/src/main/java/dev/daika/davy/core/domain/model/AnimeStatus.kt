package dev.daika.davy.core.domain.model

enum class AnimeStatus(val id: Int, val apiValue: String) {
    RELEASED(0, "released"),
    ONGOING(1, "ongoing"),
    ANNOUNCE(2, "announcement");

    companion object {
        val map = entries.associateBy(AnimeStatus::id)
        val byApiValue = entries.associateBy(AnimeStatus::apiValue)
    }
}
