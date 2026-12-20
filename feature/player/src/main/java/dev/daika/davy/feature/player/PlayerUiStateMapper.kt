package dev.daika.davy.feature.player

import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davyparsers.MediaStream
import dev.daika.davyparsers.SubtitleTrack
import dev.daika.davyparsers.TimeInterval
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.net.URLEncoder

private const val MILLIS_PER_SECOND = 1_000L

internal fun buildSuccessUiState(
    session: PlaybackSession,
    episodeTitle: String,
    historyItem: WatchHistoryItem?,
    targetEpisodeId: Int
): PlayerScreenUiState.Success {
    val playerData = session.playerData
    val translation = checkNotNull(
        playerData.translations.firstOrNull { it.isDefault }
            ?: playerData.translations.firstOrNull()
    ) { "No video translations available" }

    val sortedResolutions = mapResolutions(translation.streams)
    check(sortedResolutions.isNotEmpty()) { "No video streams available" }

    val initialPositionMs = historyItem
        ?.takeIf { it.episodeId == targetEpisodeId && !it.isEpisodeCompleted }
        ?.positionMs ?: 0L

    return PlayerScreenUiState.Success(
        availableResolutions = sortedResolutions,
        availableSubtitles = mapSubtitles(playerData.subtitles),
        skipSegments = mapSkipSegments(playerData.skipTimes),
        animeTitle = session.anime.title,
        episodeNumber = episodeTitle,
        isEpisodeLoading = false,
        initialPositionMs = initialPositionMs
    )
}

internal fun buildWatchHistoryItem(
    session: PlaybackSession,
    positionMs: Long,
    durationMs: Long,
    now: Long
): WatchHistoryItem = WatchHistoryItem(
    animeId = session.anime.id,
    malId = session.anime.malId,
    title = session.anime.title,
    poster = session.anime.poster,
    status = session.anime.status,
    episodeId = session.episodeId,
    episodeNumber = session.episodeNumber,
    translationTitle = session.translationTitle,
    positionMs = positionMs.coerceIn(0L, durationMs),
    durationMs = durationMs,
    availableEpisodes = session.anime.translations.asSequence()
        .flatMap { it.availablePlayers }
        .flatMap { it.episodes }
        .mapNotNull { it.title.toIntOrNull() }
        .maxOrNull() ?: 0,
    totalEpisodes = session.anime.totalEpisodes,
    airedEpisodes = session.anime.airedEpisodes,
    nextEpisodeAtSec = session.anime.nextEpisodeDate,
    updatedAt = now,
    watchedAt = now
)

private fun mapResolutions(streams: List<MediaStream>): List<Resolution> = streams
    .sortedBy { it.quality.filter(Char::isDigit).toIntOrNull() ?: 0 }
    .map { stream ->
        val fileName = stream.urls.first().toHttpUrl().pathSegments.last()
        Resolution(
            src = "https://davy/video/${stream.quality}/$fileName",
            quality = stream.quality
        )
    }

private fun mapSubtitles(subtitles: List<SubtitleTrack>): List<Subtitle> =
    subtitles.mapIndexed { index, track ->
        val encodedLabel = URLEncoder.encode(track.label, "UTF-8").replace("+", "%20")
        val fileName = track.src.toHttpUrl().pathSegments.last()
        Subtitle(
            id = index,
            label = track.label,
            src = "https://davy/sub/$encodedLabel/$fileName",
            default = track.isDefault
        )
    }

private fun mapSkipSegments(skipTimes: List<TimeInterval>): List<SkipSegment> = skipTimes
    .map { interval ->
        SkipSegment(
            startMs = interval.start * MILLIS_PER_SECOND,
            endMs = interval.end * MILLIS_PER_SECOND
        )
    }
    .filter { it.endMs > it.startMs }
    .sortedBy { it.startMs }
