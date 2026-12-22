package dev.daika.davy.feature.player.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.daika.davy.core.common.util.formatTime
import dev.daika.davy.core.ui.R
import dev.daika.davy.feature.player.SkipSegment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobilePlayerBottomBar(
    currentPosition: Long,
    videoDuration: Long,
    skipSegments: List<SkipSegment>,
    isDraggingSlider: Boolean,
    sliderProgress: Float,
    hasSubtitles: Boolean,
    hasActiveSubtitles: Boolean,
    onSliderValueChange: (Float) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
    onQualityClick: () -> Unit,
    onSubtitlesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        val safeTotal = videoDuration.coerceAtLeast(1L).toFloat()
        val progressValue = if (isDraggingSlider) {
            sliderProgress
        } else {
            (currentPosition.toFloat() / safeTotal).coerceIn(0f, 1f)
        }

        val activeTrackColor = MaterialTheme.colorScheme.primary
        val inactiveTrackColor = Color.White.copy(alpha = 0.3f)
        val watchedSkipColor = MaterialTheme.colorScheme.onPrimaryContainer
        val unwatchedSkipColor = Color.White.copy(alpha = 0.55f)

        val sliderState = remember { SliderState(value = progressValue) }
        sliderState.value = progressValue

        Slider(
            state = sliderState,
            onValueChange = onSliderValueChange,
            onValueChangeFinished = onSliderValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = activeTrackColor,
                activeTrackColor = activeTrackColor,
                inactiveTrackColor = inactiveTrackColor
            ),
            track = { sliderState ->
                val fraction = sliderState.value.coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                ) {
                    val y = size.height / 2f
                    val progressX = size.width * fraction

                    drawLine(
                        color = inactiveTrackColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = size.height,
                        cap = StrokeCap.Round
                    )

                    // Просмотренный прогресс
                    drawLine(
                        color = activeTrackColor,
                        start = Offset(0f, y),
                        end = Offset(progressX, y),
                        strokeWidth = size.height,
                        cap = StrokeCap.Round
                    )

                    skipSegments.forEach { segment ->
                        val startX = (segment.startMs / safeTotal).coerceIn(0f, 1f) * size.width
                        val endX = (segment.endMs / safeTotal).coerceIn(0f, 1f) * size.width
                        if (endX <= startX) return@forEach

                        val watchedEnd = minOf(endX, progressX)
                        if (watchedEnd > startX) {
                            drawLine(
                                color = watchedSkipColor,
                                start = Offset(startX, y),
                                end = Offset(watchedEnd, y),
                                strokeWidth = size.height,
                                cap = StrokeCap.Butt
                            )
                        }

                        val unwatchedStart = maxOf(startX, progressX)
                        if (endX > unwatchedStart) {
                            drawLine(
                                color = unwatchedSkipColor,
                                start = Offset(unwatchedStart, y),
                                end = Offset(endX, y),
                                strokeWidth = size.height,
                                cap = StrokeCap.Butt
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val currentDisplay = if (isDraggingSlider) {
                (sliderProgress * safeTotal).toLong()
            } else {
                currentPosition
            }

            Text(
                text = "${formatTime(currentDisplay)} / ${formatTime(videoDuration)}",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onQualityClick) {
                    Icon(
                        imageVector = Icons.Default.HighQuality,
                        contentDescription = stringResource(R.string.cd_quality),
                        tint = Color.White
                    )
                }

                if (hasSubtitles) {
                    IconButton(onClick = onSubtitlesClick) {
                        Icon(
                            imageVector = Icons.Default.Subtitles,
                            contentDescription = stringResource(R.string.cd_subtitles),
                            tint = if (hasActiveSubtitles) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                }
            }
        }
    }
}
