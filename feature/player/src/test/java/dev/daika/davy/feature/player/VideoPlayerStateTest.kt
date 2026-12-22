package dev.daika.davy.feature.player

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import dev.daika.davy.feature.player.state.VideoPlayerCallbacks
import dev.daika.davy.feature.player.state.VideoPlayerState
import dev.daika.davy.feature.player.state.reportProgress
import dev.daika.davy.feature.player.state.setItem
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VideoPlayerStateTest {

    private lateinit var exoPlayer: ExoPlayer

    private val res360 = Resolution(quality = "360p", src = "https://cdn.example.com/360.m3u8")
    private val res720 = Resolution(quality = "720p", src = "https://cdn.example.com/720.m3u8")
    private val res1080 = Resolution(quality = "1080p", src = "https://cdn.example.com/1080.m3u8")

    private val subEn =
        Subtitle(id = 1, label = "English", src = "https://cdn.example.com/en.vtt", default = false)
    private val subUa = Subtitle(
        id = 2,
        label = "Ukrainian",
        src = "https://cdn.example.com/ua.vtt",
        default = true
    )

    private var resumedAt: Long? = null
    private var pausedAt: Long? = null
    private var seekedTo: Long? = null
    private val durationUpdates = mutableListOf<Pair<Long, Long>>()
    private var trackChangedArgs: Triple<Long, String, Int>? = null
    private var nextEpisodeCalled = false
    private var prevEpisodeCalled = false
    private val progressUpdates = mutableListOf<Triple<Long, Long, Boolean>>()

    @Before
    fun setUp() {
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns mockk(relaxed = true)
        exoPlayer = mockk(relaxed = true) {
            every { mediaItemCount } returns 1
            every { currentPosition } returns 45_000L
            every { playWhenReady } returns true
        }
        resumedAt = null
        pausedAt = null
        seekedTo = null
        durationUpdates.clear()
        trackChangedArgs = null
        nextEpisodeCalled = false
        prevEpisodeCalled = false
        progressUpdates.clear()
    }

    @After
    fun tearDown() {
        unmockkStatic(Uri::class)
    }

    private fun createState(
        resolutions: List<Resolution> = listOf(res360, res720, res1080),
        subtitles: List<Subtitle> = listOf(subEn, subUa),
        skipSegments: List<SkipSegment> = emptyList()
    ): VideoPlayerState = VideoPlayerState(
        exoPlayer = exoPlayer,
        initialResolutions = resolutions,
        initialSubtitles = subtitles,
        initialSkipSegments = skipSegments,
        callbacks = VideoPlayerCallbacks(
            onResumed = { resumedAt = it },
            onPaused = { pausedAt = it },
            onSeeked = { seekedTo = it },
            onDurationUpdated = { pos, dur -> durationUpdates.add(pos to dur) },
            onTrackChanged = { time, res, subId -> trackChangedArgs = Triple(time, res, subId) },
            onProgressUpdated = { pos, dur, force -> progressUpdates.add(Triple(pos, dur, force)) },
            playNextEpisode = { nextEpisodeCalled = true },
            playPreviousEpisode = { prevEpisodeCalled = true }
        )
    )

    @Test
    fun `initial state selects highest resolution and default subtitle`() {
        val state = createState()

        assertEquals(res1080, state.selectedSource)
        assertEquals(subUa, state.selectedSubtitles)
        assertTrue(state.playWhenReadyState)
        assertFalse(state.hasStartedPlayback)
    }

    @Test
    fun `play and pause update playWhenReadyState and delegate to exoPlayer`() {
        val state = createState()

        state.pause()
        assertFalse(state.playWhenReadyState)
        verify(exactly = 1) { exoPlayer.pause() }

        state.play()
        assertTrue(state.playWhenReadyState)
        verify(exactly = 1) { exoPlayer.play() }
    }

    @Test
    fun `togglePlayPause switches state based on isPlaying`() {
        val state = createState()

        state.isPlaying = true
        state.togglePlayPause()
        assertFalse(state.playWhenReadyState)
        verify(exactly = 1) { exoPlayer.pause() }

        state.isPlaying = false
        state.togglePlayPause()
        assertTrue(state.playWhenReadyState)
        verify(exactly = 1) { exoPlayer.play() }
    }

    @Test
    fun `seekTo clamps position within bounds and triggers callback in seconds`() {
        val state = createState().apply {
            videoDuration = 120_000L
        }

        state.seekTo(150_000L)
        assertEquals(120_000L, state.currentPosition)
        assertEquals(120L, seekedTo)
        verify { exoPlayer.seekTo(120_000L) }

        state.seekTo(-5_000L)
        assertEquals(0L, state.currentPosition)
        assertEquals(0L, seekedTo)
        verify { exoPlayer.seekTo(0L) }
    }

    @Test
    fun `reportDurationIfValid converts ms to seconds, ignores invalid values and deduplicates`() {
        val state = createState()

        state.reportDurationIfValid(C.TIME_UNSET, 10_000L)
        state.reportDurationIfValid(0L, 10_000L)
        state.reportDurationIfValid(-5_000L, 10_000L)
        state.reportDurationIfValid(999L, 0L) // < 1 секунды
        assertTrue(durationUpdates.isEmpty())

        state.reportDurationIfValid(1_440_500L, -100L)
        state.reportDurationIfValid(1_440_900L, 50_000L)
        assertEquals(listOf(0L to 1440L), durationUpdates)

        state.reportDurationIfValid(1_500_000L, 60_000L)
        assertEquals(listOf(0L to 1440L, 60L to 1500L), durationUpdates)
    }

    @Test
    fun `selectSource sets preservePosition flag and notifies onTrackChanged`() {
        val state = createState()

        state.selectSource(res720)

        assertEquals(res720, state.selectedSource)
        assertEquals(Triple(45L, "720p", 2), trackChangedArgs)
        assertTrue(state.consumePreservePosition())
        assertFalse(state.consumePreservePosition())
    }

    @Test
    fun `selectSource ignores identical resolution`() {
        val state = createState()

        state.selectSource(res1080)

        assertNull(trackChangedArgs)
        assertFalse(state.consumePreservePosition())
    }

    @Test
    fun `selectSubtitles updates selection and notifies onTrackChanged`() {
        val state = createState()

        state.selectSubtitles(subEn)
        assertEquals(subEn, state.selectedSubtitles)
        assertEquals(Triple(45L, "1080p", 1), trackChangedArgs)

        state.selectSubtitles(null)
        assertNull(state.selectedSubtitles)
        assertEquals(Triple(45L, "1080p", -1), trackChangedArgs)
    }

    @Test
    fun `setItem preserves position when requested`() {
        val state = createState()
        val mediaItem = MediaItem.fromUri(res720.src)

        state.setItem(mediaItem, preservePosition = true)

        verifyOrder {
            exoPlayer.replaceMediaItem(0, mediaItem)
            exoPlayer.prepare()
            exoPlayer.seekTo(45_000L)
            exoPlayer.playWhenReady = true
        }
    }

    @Test
    fun `setItem resets state when preservePosition is false`() {
        val state = createState().apply {
            currentPosition = 45_000L
            videoDuration = 120_000L
            hasStartedPlayback = true
            subtitleText = "Привет"
        }
        val mediaItem = MediaItem.fromUri(res1080.src)

        state.setItem(mediaItem, preservePosition = false)

        assertEquals(0L, state.currentPosition)
        assertEquals(1L, state.videoDuration)
        assertFalse(state.hasStartedPlayback)
        assertEquals("", state.subtitleText)
        verify { exoPlayer.seekTo(0L) }
    }

    @Test
    fun `onEpisodeDataUpdated keeps matching quality and resets playback state`() {
        val state = createState().apply {
            selectSource(res720)
            currentPosition = 30_000L
            hasStartedPlayback = true
            subtitleText = "Old text"
        }

        val ep2Res360 = Resolution(quality = "360p", src = "https://cdn.example.com/ep2_360.m3u8")
        val ep2Res720 = Resolution(quality = "720p", src = "https://cdn.example.com/ep2_720.m3u8")
        val ep2Res1080 =
            Resolution(quality = "1080p", src = "https://cdn.example.com/ep2_1080.m3u8")
        val ep2Sub = Subtitle(
            id = 10,
            label = "English",
            src = "https://cdn.example.com/ep2_en.vtt",
            default = true
        )

        state.onEpisodeDataUpdated(
            newResolutions = listOf(ep2Res360, ep2Res720, ep2Res1080),
            newSubtitles = listOf(ep2Sub),
            newSkipSegments = emptyList(),
            initialPositionMs = 0L
        )

        assertEquals(ep2Res720, state.selectedSource)
        assertEquals(ep2Sub, state.selectedSubtitles)
        assertEquals(0L, state.currentPosition)
        assertFalse(state.hasStartedPlayback)
        assertFalse(state.consumePreservePosition())
        verify { exoPlayer.seekTo(0L) }
    }

    @Test
    fun `onEpisodeDataUpdated falls back to highest resolution when previous quality is unavailable`() {
        val state = createState().apply {
            selectSource(res720)
        }

        val ep2Res480 = Resolution(quality = "480p", src = "https://cdn.example.com/ep2_480.m3u8")
        val ep2Res1080 =
            Resolution(quality = "1080p", src = "https://cdn.example.com/ep2_1080.m3u8")

        state.onEpisodeDataUpdated(
            newResolutions = listOf(ep2Res480, ep2Res1080),
            newSubtitles = emptyList(),
            newSkipSegments = emptyList(),
            initialPositionMs = 0L
        )

        assertEquals(ep2Res1080, state.selectedSource)
        assertNull(state.selectedSubtitles)
    }

    @Test
    fun `activeSkipSegment returns matching segment for currentPosition within bounds`() {
        val opening = SkipSegment(startMs = 10_000L, endMs = 95_000L)
        val ending = SkipSegment(startMs = 1_320_000L, endMs = 1_410_000L)
        val state = createState(skipSegments = listOf(opening, ending))

        state.currentPosition = 9_999L
        assertNull(state.activeSkipSegment)

        state.currentPosition = 10_000L
        assertEquals(opening, state.activeSkipSegment)

        state.currentPosition = 94_999L
        assertEquals(opening, state.activeSkipSegment)

        state.currentPosition = 95_000L
        assertNull(state.activeSkipSegment)

        state.currentPosition = 1_350_000L
        assertEquals(ending, state.activeSkipSegment)
    }

    @Test
    fun `skipActiveSegment seeks to segment endMs when inside segment`() {
        val opening = SkipSegment(startMs = 10_000L, endMs = 95_000L)
        val state = createState(skipSegments = listOf(opening)).apply {
            videoDuration = 1_440_000L
            currentPosition = 20_000L
        }

        state.skipActiveSegment()

        assertEquals(95_000L, state.currentPosition)
        assertEquals(95L, seekedTo)
        verify(exactly = 1) { exoPlayer.seekTo(95_000L) }
    }

    @Test
    fun `skipActiveSegment does nothing when no segment is active`() {
        val opening = SkipSegment(startMs = 10_000L, endMs = 95_000L)
        val state = createState(skipSegments = listOf(opening)).apply {
            videoDuration = 1_440_000L
            currentPosition = 5_000L
        }

        state.skipActiveSegment()

        assertEquals(5_000L, state.currentPosition)
        assertNull(seekedTo)
        verify(exactly = 0) { exoPlayer.seekTo(any<Long>()) }
    }

    @Test
    fun `onEpisodeDataUpdated replaces availableSkipSegments`() {
        val oldSegments = listOf(SkipSegment(startMs = 10_000L, endMs = 90_000L))
        val newSegments = listOf(SkipSegment(startMs = 30_000L, endMs = 120_000L))
        val state = createState(skipSegments = oldSegments)

        state.onEpisodeDataUpdated(
            newResolutions = listOf(res1080),
            newSubtitles = emptyList(),
            newSkipSegments = newSegments,
            initialPositionMs = 0L
        )

        assertEquals(newSegments, state.availableSkipSegments)
    }

    @Test
    fun `seekTo reports forced progress when playback has started`() {
        val state = createState().apply {
            videoDuration = 120_000L
            hasStartedPlayback = true
        }

        state.seekTo(30_000L)

        assertEquals(listOf(Triple(30_000L, 120_000L, true)), progressUpdates)
    }

    @Test
    fun `reportProgress ignores calls before playback starts or with invalid duration`() {
        val state = createState()
        every { exoPlayer.contentDuration } returns 120_000L
        every { exoPlayer.currentPosition } returns 45_000L

        state.reportProgress(force = true)
        assertTrue(progressUpdates.isEmpty())

        state.hasStartedPlayback = true
        every { exoPlayer.contentDuration } returns C.TIME_UNSET
        state.reportProgress(force = true)
        assertTrue(progressUpdates.isEmpty())

        every { exoPlayer.contentDuration } returns 120_000L
        state.reportProgress(force = false)
        assertEquals(listOf(Triple(45_000L, 120_000L, false)), progressUpdates)
    }

    @Test
    fun `setItem seeks to initialPositionMs when preservePosition is false`() {
        val state = createState()
        val mediaItem = MediaItem.fromUri(res1080.src)

        state.setItem(mediaItem, preservePosition = false, initialPositionMs = 65_000L)

        assertEquals(65_000L, state.currentPosition)
        verify { exoPlayer.seekTo(65_000L) }
    }
}
