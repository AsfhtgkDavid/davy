package dev.daika.davy.feature.player.state

import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import dev.daika.davy.feature.player.Resolution
import dev.daika.davy.feature.player.Subtitle

fun VideoPlayerState.reportProgress(force: Boolean) {
    if (!hasStartedPlayback) return
    val duration = exoPlayer.contentDuration
    if (duration == C.TIME_UNSET || duration <= 0L) return
    val position = exoPlayer.currentPosition.coerceIn(0L, duration)
    callbacks.onProgressUpdated(position, duration, force)
}

@OptIn(UnstableApi::class)
fun VideoPlayerState.loadMediaItem(
    resolution: Resolution,
    subtitles: List<Subtitle>,
    preservePosition: Boolean,
    initialPositionMs: Long = 0L
) {
    subtitleText = ""
    val subtitleConfigs = subtitles.map { subtitle ->
        MediaItem.SubtitleConfiguration.Builder(subtitle.src.toUri())
            .setMimeType(MimeTypes.TEXT_VTT)
            .setId(subtitle.src)
            .setLabel(subtitle.label)
            .build()
    }

    val mediaItem = MediaItem.Builder()
        .setUri(resolution.src)
        .setSubtitleConfigurations(subtitleConfigs)
        .build()

    setItem(mediaItem, preservePosition, initialPositionMs)
}

@OptIn(UnstableApi::class)
fun VideoPlayerState.setItem(
    mediaItem: MediaItem,
    preservePosition: Boolean,
    initialPositionMs: Long = 0L
) {
    val hasMedia = exoPlayer.mediaItemCount > 0
    val savedPosition = if (preservePosition && hasMedia) {
        exoPlayer.currentPosition
    } else {
        initialPositionMs.coerceAtLeast(0L)
    }
    val pwr = if (hasMedia) exoPlayer.playWhenReady else playWhenReadyState

    if (!preservePosition) {
        currentPosition = savedPosition
        videoDuration = 1L
        hasStartedPlayback = false
        subtitleText = ""
    }

    exoPlayer.replaceMediaItem(0, mediaItem)
    exoPlayer.prepare()
    exoPlayer.seekTo(savedPosition)
    exoPlayer.playWhenReady = pwr
}
