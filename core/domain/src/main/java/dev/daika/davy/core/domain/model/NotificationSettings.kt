package dev.daika.davy.core.domain.model

data class NotificationSettings(
    val enabled: Boolean = false,
    val autoNotifyAllOngoing: Boolean = true,
)

data class NotificationTrackingConfig(
    val settings: NotificationSettings = NotificationSettings(),
    val mutedAnimeIds: Set<Int> = emptySet(),
    val enabledAnimeIds: Set<Int> = emptySet(),
) {
    fun isAnimeEnabled(animeId: Int): Boolean =
        if (settings.autoNotifyAllOngoing) {
            animeId !in mutedAnimeIds
        } else {
            animeId in enabledAnimeIds
        }
}
