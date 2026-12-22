package dev.daika.davy.feature.player

import dev.daika.davy.feature.player.ui.tv.shouldTogglePlayPauseOnEnter
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPlayerIndicatorTest {

    @Test
    fun enterWhenNotSelectedTogglesPlayback() {
        // Not selected while playing: Enter pauses.
        assertTrue(shouldTogglePlayPauseOnEnter(isSelected = false, isPlaying = true))
        // Not selected while paused: Enter must also toggle (resume), not do nothing.
        assertTrue(shouldTogglePlayPauseOnEnter(isSelected = false, isPlaying = false))
    }
}
