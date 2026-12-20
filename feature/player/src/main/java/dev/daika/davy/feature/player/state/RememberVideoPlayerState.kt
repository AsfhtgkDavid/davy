package dev.daika.davy.feature.player.state

import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.util.EventLogger
import dev.daika.davy.feature.player.Resolution
import dev.daika.davy.feature.player.SkipSegment
import dev.daika.davy.feature.player.Subtitle
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@OptIn(UnstableApi::class)
@Composable
fun rememberVideoPlayerState(
    dataSourceFactory: DataSource.Factory,
    availableResolutions: List<Resolution>,
    availableSubtitles: List<Subtitle>,
    availableSkipSegments: List<SkipSegment>,
    episode: String,
    initialPositionMs: Long,
    callbacks: VideoPlayerCallbacks
): VideoPlayerState {
    val context = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        LocalContext.current.createAttributionContext("playback")
    } else {
        LocalContext.current
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    val fullDataSourceFactory = DefaultDataSource.Factory(context, dataSourceFactory)

    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(fullDataSourceFactory))
            .build()
            .apply {
                playWhenReady = true
                addAnalyticsListener(EventLogger())
            }
    }

    val state = remember(exoPlayer) {
        VideoPlayerState(
            exoPlayer = exoPlayer,
            initialResolutions = availableResolutions,
            initialSubtitles = availableSubtitles,
            initialSkipSegments = availableSkipSegments,
            callbacks = callbacks
        )
    }

    LaunchedEffect(availableResolutions, availableSubtitles, availableSkipSegments, episode) {
        state.onEpisodeDataUpdated(
            newResolutions = availableResolutions,
            newSubtitles = availableSubtitles,
            newSkipSegments = availableSkipSegments,
            initialPositionMs = initialPositionMs
        )
    }

    LaunchedEffect(state.selectedSource) {
        if (state.consumePreservePosition()) {
            state.loadMediaItem(
                state.selectedSource,
                state.availableSubtitles,
                preservePosition = true
            )
        }
    }

    LaunchedEffect(state.selectedSubtitles, state.currentTracks) {
        val trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
        val currentSub = state.selectedSubtitles
        if (currentSub == null) {
            trackSelectionParameters.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            trackSelectionParameters.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        } else {
            trackSelectionParameters.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            state.currentTracks.groups.find { trackGroup ->
                trackGroup.mediaTrackGroup.getFormat(0).id?.split(":")?.drop(1)
                    ?.joinToString(":") == currentSub.src
            }?.let { textTrackGroup ->
                trackSelectionParameters.setOverrideForType(
                    TrackSelectionOverride(textTrackGroup.mediaTrackGroup, 0)
                )
            }
        }
        exoPlayer.trackSelectionParameters = trackSelectionParameters.build()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                Log.d("VideoPlayerState", "Playback state changed: $playbackState")
                if (playbackState == Player.STATE_READY) {
                    val rawDuration = exoPlayer.contentDuration
                    state.videoDuration = rawDuration.coerceAtLeast(1L)
                    state.hasStartedPlayback = true
                    state.reportDurationIfValid(rawDuration, exoPlayer.currentPosition)
                } else if (playbackState == Player.STATE_ENDED) {
                    val duration = exoPlayer.contentDuration
                    if (duration != C.TIME_UNSET && duration > 0L) {
                        state.callbacks.onProgressUpdated(duration, duration, true)
                    }
                    state.callbacks.playNextEpisode()
                }
            }

            override fun onIsPlayingChanged(isPlayingState: Boolean) {
                state.isPlaying = isPlayingState
                if (state.hasStartedPlayback && exoPlayer.playbackState != Player.STATE_ENDED) {
                    if (isPlayingState) {
                        state.callbacks.onResumed(
                            exoPlayer.currentPosition / VideoPlayerState.MILLIS_PER_SECOND
                        )
                    } else {
                        state.callbacks.onPaused(
                            exoPlayer.currentPosition / VideoPlayerState.MILLIS_PER_SECOND
                        )
                        state.reportProgress(force = true)
                    }
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                state.subtitleText = cueGroup.cues.firstOrNull()?.text?.toString() ?: ""
            }

            override fun onTracksChanged(tracks: Tracks) {
                state.currentTracks = tracks
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    state.videoSizePx = Size(
                        width = videoSize.width.toFloat(),
                        height = videoSize.height.toFloat()
                    )
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e("VideoPlayerState", "Player error: ${error.errorCodeName}", error)
            }
        }
        exoPlayer.addListener(listener)
        state.currentTracks = exoPlayer.currentTracks
        state.isPlaying = exoPlayer.isPlaying
        if (exoPlayer.playbackState == Player.STATE_READY) {
            state.videoDuration = exoPlayer.contentDuration.coerceAtLeast(1L)
        }

        onDispose {
            state.reportProgress(force = true)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    state.reportProgress(force = true)
                    exoPlayer.pause()
                }

                Lifecycle.Event.ON_RESUME -> {
                    if (state.playWhenReadyState) {
                        exoPlayer.play()
                    }
                }

                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(state.isPlaying) {
        while (true) {
            if (!state.isDraggingSlider) {
                state.currentPosition = exoPlayer.currentPosition
                if (state.isPlaying) {
                    state.reportProgress(force = false)
                }
            }
            delay(1.seconds)
        }
    }

    return state
}
