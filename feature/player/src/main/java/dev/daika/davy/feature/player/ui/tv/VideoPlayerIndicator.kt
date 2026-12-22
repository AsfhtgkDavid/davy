package dev.daika.davy.feature.player.ui.tv

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import dev.daika.davy.core.ui.util.handleDPadKeyEvents
import dev.daika.davy.feature.player.SkipSegment
import kotlin.math.pow

/**
 * Decides whether an OK/Enter press should call play/pause.
 *
 * - When the indicator is selected (scrubbing), Enter commits the seek and resumes
 *   playback only if it is currently paused.
 * - When the indicator is not selected, Enter always toggles play/pause, so a second
 *   press while paused resumes playback.
 */
internal fun shouldTogglePlayPauseOnEnter(isSelected: Boolean, isPlaying: Boolean): Boolean =
    if (isSelected) !isPlaying else true

@Composable
fun RowScope.VideoPlayerControllerIndicator(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    currentProgress: Long,
    totalDuration: Long,
    skipSegments: List<SkipSegment>,
    onSeek: (seekProgress: Long) -> Unit,
    onSeekPreview: (seekProgress: Long) -> Unit,
    onUserInteraction: () -> Unit,
    onPlayPause: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isSelected by remember { mutableStateOf(false) }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val color = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val watchedSkipColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        Color.White
    }
    val unwatchedSkipColor = color.copy(alpha = 0.5f)

    val animatedIndicatorHeight by animateDpAsState(
        targetValue = 4.dp.times((if (isFocused) 2.5f else 1f))
    )
    var seekProgress by remember { mutableLongStateOf(0L) }

    val accelerationState = remember(totalDuration) {
        object {
            var lastEventTime = 0L
            var durationHeld = 0L

            fun calculateDelta(): Long {
                val now = System.currentTimeMillis()
                if (now - lastEventTime > 400L) {
                    durationHeld = 0L
                } else {
                    durationHeld += (now - lastEventTime).coerceAtMost(500L)
                }
                lastEventTime = now

                val secondsPassed = durationHeld.toDouble() / 1000.0
                return (2000L * 50.0.pow(secondsPassed)).toLong().coerceAtMost(totalDuration / 25)
            }
        }
    }

    Canvas(
        modifier = modifier
            .weight(1f)
            .height(animatedIndicatorHeight)
            .padding(horizontal = 4.dp)
            .handleDPadKeyEvents(
                onEnter = {
                    val wasSelected = isSelected
                    if (wasSelected) {
                        onSeek(seekProgress)
                    } else {
                        seekProgress = currentProgress
                    }
                    if (shouldTogglePlayPauseOnEnter(wasSelected, isPlaying)) {
                        onPlayPause()
                    }
                    isSelected = false
                    onUserInteraction()
                },
                onLeft = {
                    if (!isSelected) {
                        isSelected = true
                        seekProgress = currentProgress
                    }
                    if (isPlaying) {
                        onPlayPause()
                    }
                    val delta = accelerationState.calculateDelta()
                    seekProgress = (seekProgress - delta).coerceAtLeast(0L)
                    onUserInteraction()
                    onSeekPreview(seekProgress)
                },
                onRight = {
                    if (!isSelected) {
                        isSelected = true
                        seekProgress = currentProgress
                    }
                    if (isPlaying) {
                        onPlayPause()
                    }
                    val delta = accelerationState.calculateDelta()
                    seekProgress = (seekProgress + delta).coerceAtMost(totalDuration)
                    onUserInteraction()
                    onSeekPreview(seekProgress)
                }
            )
            .onFocusChanged { focusState ->
                if (!focusState.hasFocus) {
                    isSelected = false
                    seekProgress = currentProgress
                    onSeekPreview(seekProgress)
                }
            }
            .focusable(interactionSource = interactionSource),
        onDraw = {
            val yOffset = size.height / 2

            val safeTotalDuration = totalDuration.coerceAtLeast(1L).toFloat()
            val currentPosition = if (isSelected) seekProgress else currentProgress
            val progressX =
                size.width * (currentPosition.toFloat() / safeTotalDuration).coerceIn(0f, 1f)

            drawLine(
                color = color.copy(alpha = 0.24f),
                start = Offset(x = 0f, y = yOffset),
                end = Offset(x = size.width, y = yOffset),
                strokeWidth = size.height,
                cap = StrokeCap.Round
            )

            drawLine(
                color = color,
                start = Offset(x = 0f, y = yOffset),
                end = Offset(x = progressX, y = yOffset),
                strokeWidth = size.height,
                cap = StrokeCap.Round
            )

            skipSegments.forEach { segment ->
                val startX =
                    size.width * (segment.startMs.toFloat() / safeTotalDuration).coerceIn(0f, 1f)
                val endX =
                    size.width * (segment.endMs.toFloat() / safeTotalDuration).coerceIn(0f, 1f)
                if (endX <= startX) return@forEach

                val watchedEnd = minOf(endX, progressX)
                if (watchedEnd > startX) {
                    drawLine(
                        color = watchedSkipColor,
                        start = Offset(x = startX, y = yOffset),
                        end = Offset(x = watchedEnd, y = yOffset),
                        strokeWidth = size.height,
                        cap = StrokeCap.Butt
                    )
                }

                val unwatchedStart = maxOf(startX, progressX)
                if (endX > unwatchedStart) {
                    drawLine(
                        color = unwatchedSkipColor,
                        start = Offset(x = unwatchedStart, y = yOffset),
                        end = Offset(x = endX, y = yOffset),
                        strokeWidth = size.height,
                        cap = StrokeCap.Butt
                    )
                }
            }
        }
    )
}
