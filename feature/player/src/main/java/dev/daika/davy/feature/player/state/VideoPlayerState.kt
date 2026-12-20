package dev.daika.davy.feature.player.state

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.media3.common.C
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import dev.daika.davy.feature.player.Resolution
import dev.daika.davy.feature.player.SkipSegment
import dev.daika.davy.feature.player.Subtitle

@Stable
class VideoPlayerState(
    val exoPlayer: ExoPlayer,
    initialResolutions: List<Resolution>,
    initialSubtitles: List<Subtitle>,
    initialSkipSegments: List<SkipSegment>,
    val callbacks: VideoPlayerCallbacks
) {
    var availableResolutions by mutableStateOf(initialResolutions)
    var availableSubtitles by mutableStateOf(initialSubtitles)
    var availableSkipSegments by mutableStateOf(initialSkipSegments)

    var selectedSource by mutableStateOf(initialResolutions.last())
    var selectedSubtitles by mutableStateOf(initialSubtitles.firstOrNull { it.default })

    var isPlaying by mutableStateOf(false)
    var currentPosition by mutableLongStateOf(0L)
    var videoDuration by mutableLongStateOf(1L)
    var subtitleText by mutableStateOf("")
    var currentTracks by mutableStateOf(Tracks.EMPTY)
    var videoSizePx by mutableStateOf<Size?>(null)

    var playWhenReadyState by mutableStateOf(true)
    var hasStartedPlayback by mutableStateOf(false)

    var isDraggingSlider by mutableStateOf(false)
    var sliderProgress by mutableFloatStateOf(0f)

    private var preservePositionOnNextSourceChange = false
    private var lastReportedDurationSec = -1L

    val activeSkipSegment: SkipSegment?
        get() = availableSkipSegments.firstOrNull { segment ->
            currentPosition in segment.startMs until segment.endMs
        }

    fun play() {
        playWhenReadyState = true
        exoPlayer.play()
    }

    fun pause() {
        playWhenReadyState = false
        exoPlayer.pause()
    }

    fun togglePlayPause() {
        if (isPlaying) pause() else play()
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceIn(0L, videoDuration)
        exoPlayer.seekTo(target)
        currentPosition = target
        callbacks.onSeeked(target / MILLIS_PER_SECOND)
        if (hasStartedPlayback && videoDuration > 1L) {
            callbacks.onProgressUpdated(target, videoDuration, true)
        }
    }

    fun selectSource(resolution: Resolution) {
        if (resolution != selectedSource) {
            preservePositionOnNextSourceChange = true
            selectedSource = resolution
            callbacks.onTrackChanged(
                exoPlayer.currentPosition / MILLIS_PER_SECOND,
                resolution.quality,
                selectedSubtitles?.id ?: -1
            )
        }
    }

    fun selectSubtitles(subtitle: Subtitle?) {
        if (subtitle != selectedSubtitles) {
            selectedSubtitles = subtitle
            callbacks.onTrackChanged(
                exoPlayer.currentPosition / MILLIS_PER_SECOND,
                selectedSource.quality,
                subtitle?.id ?: -1
            )
        }
    }

    fun skipActiveSegment() {
        val segment = activeSkipSegment ?: return
        seekTo(segment.endMs)
    }

    fun onEpisodeDataUpdated(
        newResolutions: List<Resolution>,
        newSubtitles: List<Subtitle>,
        newSkipSegments: List<SkipSegment>,
        initialPositionMs: Long
    ) {
        availableResolutions = newResolutions
        availableSubtitles = newSubtitles
        availableSkipSegments = newSkipSegments
        selectedSubtitles = newSubtitles.firstOrNull { it.default }

        val targetResolution = newResolutions.firstOrNull { it.quality == selectedSource.quality }
            ?: newResolutions.last()

        preservePositionOnNextSourceChange = false
        selectedSource = targetResolution
        lastReportedDurationSec = -1L
        loadMediaItem(
            resolution = targetResolution,
            subtitles = newSubtitles,
            preservePosition = false,
            initialPositionMs = initialPositionMs
        )
    }

    fun reportDurationIfValid(durationMs: Long, positionMs: Long) {
        if (durationMs == C.TIME_UNSET || durationMs <= 0L) return
        val durationSec = durationMs / MILLIS_PER_SECOND
        if (durationSec > 0L && durationSec != lastReportedDurationSec) {
            lastReportedDurationSec = durationSec
            callbacks.onDurationUpdated(
                positionMs.coerceAtLeast(0L) / MILLIS_PER_SECOND,
                durationSec
            )
        }
    }

    internal fun consumePreservePosition(): Boolean {
        val value = preservePositionOnNextSourceChange
        preservePositionOnNextSourceChange = false
        return value
    }

    companion object {
        internal const val MILLIS_PER_SECOND = 1_000L
    }
}

@Immutable
data class VideoPlayerCallbacks(
    val onResumed: (Long) -> Unit = {},
    val onPaused: (Long) -> Unit = {},
    val onSeeked: (Long) -> Unit = {},
    val onDurationUpdated: (Long, Long) -> Unit = { _, _ -> },
    val onTrackChanged: (currentTime: Long, resolution: String, subtitleId: Int) -> Unit = { _, _, _ -> },
    val onProgressUpdated: (positionMs: Long, durationMs: Long, force: Boolean) -> Unit = { _, _, _ -> },
    val playNextEpisode: () -> Unit = {},
    val playPreviousEpisode: () -> Unit = {}
)
