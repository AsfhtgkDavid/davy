package dev.daika.davy.core.domain.notification

import dev.daika.davy.core.domain.model.NewEpisodeRelease

interface EpisodeNotifier {
    fun ensureChannel()
    suspend fun notifyNewEpisode(release: NewEpisodeRelease)
}
