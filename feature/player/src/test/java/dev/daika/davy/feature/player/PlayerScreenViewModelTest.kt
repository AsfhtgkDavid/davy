package dev.daika.davy.feature.player

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.media3.datasource.DataSpec
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeEpisode
import dev.daika.davy.core.domain.model.AnimePlayer
import dev.daika.davy.core.domain.model.AnimeRating
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AnimeTranslation
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.GetAnimeHistoryUseCase
import dev.daika.davy.core.domain.usecase.SaveWatchProgressUseCase
import dev.daika.davyparsers.MediaStream
import dev.daika.davyparsers.Parser
import dev.daika.davyparsers.ParserEvent
import dev.daika.davyparsers.PlayerData
import dev.daika.davyparsers.SubtitleTrack
import dev.daika.davyparsers.TimeInterval
import dev.daika.davyparsers.Translation
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol.HTTP_1_1
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.collections.mapOf

class PlayerScreenViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase = mockk()
    private val getAnimeHistoryUseCase: GetAnimeHistoryUseCase = mockk()
    private val saveWatchProgressUseCase: SaveWatchProgressUseCase = mockk(relaxed = true)
    private val okHttpClient: OkHttpClient = OkHttpClient()

    private val testAnime = Anime(
        id = 1,
        title = "Test Anime",
        description = "Desc",
        url = "test-anime",
        poster = "poster.jpg",
        rating = AnimeRating(8.0, 100),
        status = AnimeStatus.RELEASED,
        translations = listOf(
            AnimeTranslation(
                title = "Dub",
                availablePlayers = listOf(
                    AnimePlayer(
                        player = "Kodik",
                        episodes = listOf(
                            AnimeEpisode(
                                videoId = 10,
                                title = "Episode 1",
                                iframeUrl = "//player/10"
                            ),
                            AnimeEpisode(
                                videoId = 20,
                                title = "Episode 2",
                                iframeUrl = "//player/20"
                            ),
                            AnimeEpisode(
                                videoId = 30,
                                title = "Episode 3",
                                iframeUrl = "//player/30"
                            )
                        )
                    )
                )
            )
        )
    )

    private val dummyPlayerData = PlayerData(
        translations = listOf(
            Translation(
                id = "Default",
                name = "Default",
                isDefault = true,
                streams = listOf(
                    MediaStream(
                        quality = "1080p",
                        urls = listOf("https://cdn.example.com/video/1080/index.m3u8")
                    )
                )
            )
        ),
        subtitles = listOf(
            SubtitleTrack(
                label = "Mock",
                src = "https://cdn.example.com/subs/mk.vtt",
                isDefault = true,
                kind = "subtitle",
                language = "mk"
            )
        )
    )

    @Before
    fun setup() {
        coEvery { getAnimeHistoryUseCase(any()) } returns null
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `init sets Error state when anime is not found`() = runTest {
        coEvery {
            getAnimeDetailsUseCase(
                1,
                true,
                false
            )
        } throws RuntimeException("Anime not found")
        val savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10))

        val viewModel = PlayerScreenViewModel(
            savedStateHandle = savedStateHandle,
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = emptyList(),
            okHttpClient = okHttpClient
        )

        val state = viewModel.uiState.value
        assertTrue(state is PlayerScreenUiState.Error)
        assertEquals("Anime not found", (state as PlayerScreenUiState.Error).message)
    }

    @Test
    fun `init sets Error state when episode is not found in anime translations`() = runTest {
        coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime
        val savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 999))

        val viewModel = PlayerScreenViewModel(
            savedStateHandle = savedStateHandle,
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = emptyList(),
            okHttpClient = okHttpClient
        )

        val state = viewModel.uiState.value
        assertTrue(state is PlayerScreenUiState.Error)
        assertEquals("Episode not found", (state as PlayerScreenUiState.Error).message)
    }

    @Test
    fun `init sets Error state when no parser is found for iframeUrl`() = runTest {
        coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime
        val savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10))

        val viewModel = PlayerScreenViewModel(
            savedStateHandle = savedStateHandle,
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = emptyList(),
            okHttpClient = okHttpClient
        )

        val state = viewModel.uiState.value
        assertTrue(state is PlayerScreenUiState.Error)
        assertTrue((state as PlayerScreenUiState.Error).message.contains("No parser found"))
    }

    @Test
    fun `init successfully loads episode and sets Success state`() = runTest {
        coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

        val mockParser = mockk<Parser>(relaxed = true)
        mockkObject(Parser)
        every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
        coEvery { mockParser.parse(eq("https://player/10"), any()) } returns dummyPlayerData

        val savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10))

        val viewModel = PlayerScreenViewModel(
            savedStateHandle = savedStateHandle,
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = listOf(mockParser),
            okHttpClient = okHttpClient
        )

        val state = viewModel.uiState.value
        assertTrue(state is PlayerScreenUiState.Success)
        val successState = state as PlayerScreenUiState.Success

        assertEquals("Test Anime", successState.animeTitle)
        assertEquals("Episode 1", successState.episodeNumber)
        assertEquals(1, successState.availableResolutions.size)
        assertEquals("1080p", successState.availableResolutions.first().quality)
        assertEquals(
            "https://davy/video/1080p/index.m3u8",
            successState.availableResolutions.first().src
        )
        assertEquals(1, successState.availableSubtitles.size)
        assertEquals("Mock", successState.availableSubtitles.first().label)
    }

    @Test
    fun `playNextEpisode advances to next available episode and closes previous parser`() =
        runTest {
            coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

            val parser1 = mockk<Parser>(relaxed = true)
            val parser2 = mockk<Parser>(relaxed = true)

            mockkObject(Parser)
            every { Parser.getParserForUrl("https://player/10", any()) } returns parser1
            every { Parser.getParserForUrl("https://player/20", any()) } returns parser2
            coEvery { parser1.parse(any(), any()) } returns dummyPlayerData
            coEvery { parser2.parse(any(), any()) } returns dummyPlayerData

            val savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10))

            val viewModel = PlayerScreenViewModel(
                savedStateHandle = savedStateHandle,
                getAnimeDetailsUseCase = getAnimeDetailsUseCase,
                getAnimeHistoryUseCase = getAnimeHistoryUseCase,
                saveWatchProgressUseCase = saveWatchProgressUseCase,
                parsers = listOf(parser1, parser2),
                okHttpClient = okHttpClient
            )

            assertEquals(
                "Episode 1",
                (viewModel.uiState.value as PlayerScreenUiState.Success).episodeNumber
            )

            viewModel.playNextEpisode()

            val state = viewModel.uiState.value
            assertTrue(state is PlayerScreenUiState.Success)
            assertEquals("Episode 2", (state as PlayerScreenUiState.Success).episodeNumber)
            verify(exactly = 1) { parser1.closeSession() }
        }

    @Test
    fun `playPreviousEpisode switches back to previous episode`() = runTest {
        coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

        val parser1 = mockk<Parser>(relaxed = true)
        val parser2 = mockk<Parser>(relaxed = true)

        mockkObject(Parser)
        every { Parser.getParserForUrl("https://player/20", any()) } returns parser2
        every { Parser.getParserForUrl("https://player/10", any()) } returns parser1
        coEvery { parser1.parse(any(), any()) } returns dummyPlayerData
        coEvery { parser2.parse(any(), any()) } returns dummyPlayerData

        val savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 20))

        val viewModel = PlayerScreenViewModel(
            savedStateHandle = savedStateHandle,
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = listOf(parser1, parser2),
            okHttpClient = okHttpClient
        )

        assertEquals(
            "Episode 2",
            (viewModel.uiState.value as PlayerScreenUiState.Success).episodeNumber
        )

        viewModel.playPreviousEpisode()

        val state = viewModel.uiState.value
        assertTrue(state is PlayerScreenUiState.Success)
        assertEquals("Episode 1", (state as PlayerScreenUiState.Success).episodeNumber)
        verify(exactly = 1) { parser2.closeSession() }
    }

    @Test
    fun `playback lifecycle events dispatch corresponding ParserEvents to current parser`() =
        runTest {
            coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

            val mockParser = mockk<Parser>(relaxed = true)
            mockkObject(Parser)
            every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
            coEvery { mockParser.parse(any(), any()) } returns dummyPlayerData

            val viewModel = PlayerScreenViewModel(
                savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
                getAnimeDetailsUseCase = getAnimeDetailsUseCase,
                getAnimeHistoryUseCase = getAnimeHistoryUseCase,
                saveWatchProgressUseCase = saveWatchProgressUseCase,
                parsers = listOf(mockParser),
                okHttpClient = okHttpClient
            )

            viewModel.onResumed(1500L)
            viewModel.onPaused(3000L)
            viewModel.onSeeked(5000L)
            viewModel.onDurationUpdated(currentTime = 120L, duration = 1440L)
            viewModel.onTrackChanged(currentTime = 5500L, resolution = "1080", subtitleId = 0)

            verify(exactly = 1) { mockParser.sendEvent(ParserEvent.RESUMED(1500L)) }
            verify(exactly = 1) { mockParser.sendEvent(ParserEvent.PAUSED(3000L)) }
            verify(exactly = 1) { mockParser.sendEvent(ParserEvent.SEEKED(5000L)) }
            verify(exactly = 1) {
                mockParser.sendEvent(
                    ParserEvent.DURATION_UPDATE(currentTime = 120L, duration = 1440L)
                )
            }
            verify(exactly = 1) {
                mockParser.sendEvent(
                    ParserEvent.TRACK_CHANGED(
                        currentTime = 5500L,
                        resolution = "1080",
                        audioId = "Default",
                        subtitleId = 0
                    )
                )
            }
        }

    @Test
    fun `sorts available resolutions ascending and selects default translation audioId`() =
        runTest {
            coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

            val multiQualityData = PlayerData(
                translations = listOf(
                    Translation(
                        id = "101",
                        name = "Secondary",
                        isDefault = false,
                        streams = listOf(
                            MediaStream(listOf("https://cdn.example.com/480.m3u8"), "480")
                        )
                    ),
                    Translation(
                        id = "202",
                        name = "Main Dub",
                        isDefault = true,
                        streams = listOf(
                            MediaStream(listOf("https://cdn.example.com/1080.m3u8"), "1080"),
                            MediaStream(listOf("https://cdn.example.com/360.m3u8"), "360"),
                            MediaStream(listOf("https://cdn.example.com/720.m3u8"), "720")
                        )
                    )
                ),
                subtitles = listOf(
                    SubtitleTrack(
                        label = "Russian Full",
                        src = "https://cdn.example.com/subs/ru.vtt",
                        isDefault = true,
                        kind = "subtitle",
                        language = "ru"
                    )
                )
            )

            val mockParser = mockk<Parser>(relaxed = true)
            mockkObject(Parser)
            every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
            coEvery { mockParser.parse(any(), any()) } returns multiQualityData

            val viewModel = PlayerScreenViewModel(
                savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
                getAnimeDetailsUseCase = getAnimeDetailsUseCase,
                getAnimeHistoryUseCase = getAnimeHistoryUseCase,
                saveWatchProgressUseCase = saveWatchProgressUseCase,
                parsers = listOf(mockParser),
                okHttpClient = okHttpClient
            )

            val state = viewModel.uiState.value as PlayerScreenUiState.Success
            assertEquals(
                listOf("360", "720", "1080"),
                state.availableResolutions.map { it.quality }
            )
            assertEquals(
                "https://davy/sub/Russian%20Full/ru.vtt",
                state.availableSubtitles.first().src
            )

            viewModel.onTrackChanged(1000L, "720", -1)
            verify(exactly = 1) {
                mockParser.sendEvent(
                    ParserEvent.TRACK_CHANGED(
                        currentTime = 1000L,
                        resolution = "720",
                        audioId = "202",
                        subtitleId = -1
                    )
                )
            }
        }

    @Test
    fun `playNextEpisode and playPreviousEpisode do nothing on boundary episodes`() = runTest {
        coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

        val mockParser = mockk<Parser>(relaxed = true)
        mockkObject(Parser)
        every { Parser.getParserForUrl(any(), any()) } returns mockParser
        coEvery { mockParser.parse(any(), any()) } returns dummyPlayerData

        val firstEpViewModel = PlayerScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = listOf(mockParser),
            okHttpClient = okHttpClient
        )
        firstEpViewModel.playPreviousEpisode()
        verify(exactly = 0) { mockParser.closeSession() }

        val lastEpViewModel = PlayerScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 30)),
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = listOf(mockParser),
            okHttpClient = okHttpClient
        )
        lastEpViewModel.playNextEpisode()
        verify(exactly = 0) { mockParser.closeSession() }
    }

    @Test
    fun `closes current parser session when parse fails or ViewModel is cleared`() = runTest {
        coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

        val failingParser = mockk<Parser>(relaxed = true)
        mockkObject(Parser)
        every { Parser.getParserForUrl("https://player/10", any()) } returns failingParser
        coEvery { failingParser.parse(any(), any()) } throws RuntimeException("Parse failed")

        val failedViewModel = PlayerScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = listOf(failingParser),
            okHttpClient = okHttpClient
        )

        assertTrue(failedViewModel.uiState.value is PlayerScreenUiState.Error)
        verify(exactly = 1) { failingParser.closeSession() }

        val workingParser = mockk<Parser>(relaxed = true)
        every { Parser.getParserForUrl("https://player/20", any()) } returns workingParser
        coEvery { workingParser.parse(any(), any()) } returns dummyPlayerData

        val activeViewModel = PlayerScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 20)),
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = listOf(workingParser),
            okHttpClient = okHttpClient
        )

        val store = ViewModelStore()
        store.put("PlayerScreenViewModel", activeViewModel)
        store.clear()

        verify(exactly = 1) { workingParser.closeSession() }
    }

    @Test
    fun `dataSourceFactory refreshes playerData and applies custom PlayerData interceptors`() =
        runTest {
            coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

            val staleData = PlayerData(
                translations = listOf(
                    Translation(
                        id = "Default",
                        name = "Default",
                        isDefault = true,
                        streams = listOf(
                            MediaStream(
                                quality = "1080p",
                                urls = listOf("https://stale.example.com/video/1080/index.m3u8")
                            )
                        )
                    )
                ),
                subtitles = emptyList(),
                interceptor = { chain ->
                    chain.proceed(
                        chain.request().newBuilder().header("X-Token", "stale").build()
                    )
                }
            )

            val freshData = PlayerData(
                translations = listOf(
                    Translation(
                        id = "Default",
                        name = "Default",
                        isDefault = true,
                        streams = listOf(
                            MediaStream(
                                quality = "1080p",
                                urls = listOf("https://fresh.example.com/video/1080/index.m3u8")
                            )
                        )
                    )
                ),
                subtitles = emptyList(),
                interceptor = { chain ->
                    chain.proceed(
                        chain.request().newBuilder().header("X-Token", "fresh").build()
                    )
                },
                networkInterceptor = { chain ->
                    chain.proceed(
                        chain.request().newBuilder().header("X-Net-Hook", "active").build()
                    )
                }
            )

            val mockParser = mockk<Parser>(relaxed = true)
            mockkObject(Parser)
            every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
            coEvery { mockParser.parse(eq("https://player/10"), any()) } returnsMany listOf(
                staleData,
                freshData
            )

            val requestedHosts = mutableListOf<String>()
            val capturedHeaders = mutableMapOf<String, Pair<String?, String?>>()
            val addedInterceptors = mutableListOf<Interceptor>()
            val addedNetworkInterceptors = mutableListOf<Interceptor>()

            val mockBuilder = mockk<OkHttpClient.Builder>()
            every { mockBuilder.addInterceptor(any<Interceptor>()) } answers {
                addedInterceptors.add(firstArg())
                mockBuilder
            }
            every { mockBuilder.addNetworkInterceptor(any<Interceptor>()) } answers {
                addedNetworkInterceptors.add(firstArg())
                mockBuilder
            }
            every { mockBuilder.build() } answers {
                OkHttpClient.Builder().apply {
                    addedInterceptors.forEach { addInterceptor(it) }
                    addedNetworkInterceptors.forEach { addInterceptor(it) }
                    addInterceptor { chain ->
                        val req = chain.request()
                        val host = req.url.host
                        requestedHosts.add(host)
                        capturedHeaders[host] =
                            req.header("X-Token") to req.header("X-Net-Hook")

                        if (host == "stale.example.com") {
                            okhttp3.Response.Builder()
                                .request(req)
                                .protocol(HTTP_1_1)
                                .code(403)
                                .message("Forbidden")
                                .body(ByteArray(0).toResponseBody())
                                .build()
                        } else {
                            val payload = "playlist".toByteArray()
                            okhttp3.Response.Builder()
                                .request(req)
                                .protocol(HTTP_1_1)
                                .code(200)
                                .message("OK")
                                .header("Content-Length", payload.size.toString())
                                .header(
                                    "Content-Range",
                                    "bytes 0-${payload.size - 1}/${payload.size}"
                                )
                                .body(payload.toResponseBody(null))
                                .build()
                        }
                    }
                }.build()
            }

            val clientWithMockNetwork = mockk<OkHttpClient>()
            every { clientWithMockNetwork.newBuilder() } returns mockBuilder

            val viewModel = PlayerScreenViewModel(
                savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
                getAnimeDetailsUseCase = getAnimeDetailsUseCase,
                getAnimeHistoryUseCase = getAnimeHistoryUseCase,
                saveWatchProgressUseCase = saveWatchProgressUseCase,
                parsers = listOf(mockParser),
                okHttpClient = clientWithMockNetwork
            )

            val dataSource = viewModel.dataSourceFactory.createDataSource()
            val mockUri = mockk<Uri>(relaxed = true)
            every { mockUri.toString() } returns "https://davy/video/1080p/index.m3u8"
            every { mockUri.path } returns "/video/1080p/index.m3u8"
            every { mockUri.host } returns "davy"
            every { mockUri.scheme } returns "https"

            val dataSpec = DataSpec(mockUri)

            val length = dataSource.open(dataSpec)
            val buffer = ByteArray(length.toInt())
            dataSource.read(buffer, 0, buffer.size)
            dataSource.close()

            assertEquals("playlist", String(buffer))
            assertEquals(listOf("stale.example.com", "fresh.example.com"), requestedHosts)
            assertEquals("stale" to null, capturedHeaders["stale.example.com"])
            assertEquals("fresh" to "active", capturedHeaders["fresh.example.com"])
            verify(exactly = 1) { mockParser.closeSession() }
        }

    @Test
    fun `dataSourceFactory throws IOException immediately when 403 repeats within refresh cooldown`() =
        runTest {
            coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

            val alwaysForbiddenData = PlayerData(
                translations = listOf(
                    Translation(
                        id = "Default",
                        name = "Default",
                        isDefault = true,
                        streams = listOf(
                            MediaStream(
                                quality = "1080p",
                                urls = listOf("https://cdn.example.com/video/1080/index.m3u8")
                            )
                        )
                    )
                ),
                subtitles = emptyList()
            )

            val mockParser = mockk<Parser>(relaxed = true)
            mockkObject(Parser)
            every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
            coEvery { mockParser.parse(any(), any()) } returns alwaysForbiddenData

            val addedInterceptors = mutableListOf<Interceptor>()
            val addedNetworkInterceptors = mutableListOf<Interceptor>()
            val mockBuilder = mockk<OkHttpClient.Builder>()
            every { mockBuilder.addInterceptor(any<Interceptor>()) } answers {
                addedInterceptors.add(firstArg())
                mockBuilder
            }
            every { mockBuilder.addNetworkInterceptor(any<Interceptor>()) } answers {
                addedNetworkInterceptors.add(firstArg())
                mockBuilder
            }
            every { mockBuilder.build() } answers {
                OkHttpClient.Builder().apply {
                    addedInterceptors.forEach { addInterceptor(it) }
                    addedNetworkInterceptors.forEach { addNetworkInterceptor(it) }
                    addInterceptor { chain ->
                        okhttp3.Response.Builder()
                            .request(chain.request())
                            .protocol(HTTP_1_1)
                            .code(403)
                            .message("Forbidden")
                            .body(ByteArray(0).toResponseBody())
                            .build()
                    }
                }.build()
            }

            val clientWithMockNetwork = mockk<OkHttpClient>()
            every { clientWithMockNetwork.newBuilder() } returns mockBuilder

            val viewModel = PlayerScreenViewModel(
                savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
                getAnimeDetailsUseCase = getAnimeDetailsUseCase,
                getAnimeHistoryUseCase = getAnimeHistoryUseCase,
                saveWatchProgressUseCase = saveWatchProgressUseCase,
                parsers = listOf(mockParser),
                okHttpClient = clientWithMockNetwork
            )

            val mockUri = mockk<Uri>(relaxed = true)
            every { mockUri.toString() } returns "https://davy/video/1080p/index.m3u8"
            every { mockUri.path } returns "/video/1080p/index.m3u8"
            every { mockUri.host } returns "davy"
            every { mockUri.scheme } returns "https"

            val ds1 = viewModel.dataSourceFactory.createDataSource()
            try {
                ds1.open(DataSpec(mockUri))
                fail("Expected IOException on 403")
            } catch (_: IOException) {
            }

            val ds2 = viewModel.dataSourceFactory.createDataSource()
            try {
                ds2.open(DataSpec(mockUri))
                fail("Expected IOException during refresh cooldown")
            } catch (_: IOException) {
            }

            io.mockk.coVerify(exactly = 2) { mockParser.parse(any(), any()) }
        }

    @Test
    fun `maps valid skipTimes to skipSegments in milliseconds and filters invalid intervals`() =
        runTest {
            coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime

            val dataWithSkips = dummyPlayerData.copy(
                skipTimes = listOf(
                    TimeInterval(start = 10, end = 95),
                    TimeInterval(start = 1320, end = 1410),
                    TimeInterval(start = 50, end = 50),
                    TimeInterval(start = 100, end = 80)
                )
            )

            val mockParser = mockk<Parser>(relaxed = true)
            mockkObject(Parser)
            every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
            coEvery { mockParser.parse(any(), any()) } returns dataWithSkips

            val viewModel = PlayerScreenViewModel(
                savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
                getAnimeDetailsUseCase = getAnimeDetailsUseCase,
                getAnimeHistoryUseCase = getAnimeHistoryUseCase,
                saveWatchProgressUseCase = saveWatchProgressUseCase,
                parsers = listOf(mockParser),
                okHttpClient = okHttpClient
            )

            val state = viewModel.uiState.value as PlayerScreenUiState.Success
            assertEquals(
                listOf(
                    SkipSegment(startMs = 10_000L, endMs = 95_000L),
                    SkipSegment(startMs = 1_320_000L, endMs = 1_410_000L)
                ),
                state.skipSegments
            )
        }

    @Test
    fun `init sets initialPositionMs from history when episode matches and is not completed`() =
        runTest {
            coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime
            coEvery { getAnimeHistoryUseCase(1) } returns WatchHistoryItem(
                animeId = 1,
                title = "Test Anime",
                poster = "poster.jpg",
                status = AnimeStatus.RELEASED,
                episodeId = 10,
                episodeNumber = "1",
                translationTitle = "Dub",
                positionMs = 120_000L,
                durationMs = 1_440_000L,
                availableEpisodes = 3,
                totalEpisodes = 12,
                airedEpisodes = 12,
                nextEpisodeAtSec = null,
                updatedAt = 0L,
                watchedAt = 0L
            )

            val mockParser = mockk<Parser>(relaxed = true)
            mockkObject(Parser)
            every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
            coEvery { mockParser.parse(any(), any()) } returns dummyPlayerData

            val viewModel = PlayerScreenViewModel(
                savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
                getAnimeDetailsUseCase = getAnimeDetailsUseCase,
                getAnimeHistoryUseCase = getAnimeHistoryUseCase,
                saveWatchProgressUseCase = saveWatchProgressUseCase,
                parsers = listOf(mockParser),
                okHttpClient = okHttpClient
            )

            val state = viewModel.uiState.value as PlayerScreenUiState.Success
            assertEquals(120_000L, state.initialPositionMs)
        }

    @Test
    fun `init sets initialPositionMs to 0 when history episode is completed`() = runTest {
        coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime
        coEvery { getAnimeHistoryUseCase(1) } returns WatchHistoryItem(
            animeId = 1, title = "Test Anime", poster = "poster.jpg", status = AnimeStatus.RELEASED,
            episodeId = 10, episodeNumber = "1", translationTitle = "Dub",
            positionMs = 1_400_000L, durationMs = 1_440_000L, availableEpisodes = 3,
            totalEpisodes = 12, airedEpisodes = 12, nextEpisodeAtSec = null,
            updatedAt = 0L, watchedAt = 0L
        )

        val mockParser = mockk<Parser>(relaxed = true)
        mockkObject(Parser)
        every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
        coEvery { mockParser.parse(any(), any()) } returns dummyPlayerData

        val viewModel = PlayerScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = listOf(mockParser),
            okHttpClient = okHttpClient
        )

        val state = viewModel.uiState.value as PlayerScreenUiState.Success
        assertEquals(0L, state.initialPositionMs)
    }

    @Test
    fun `onProgressChanged throttles non-forced updates and saves on force`() = runTest {
        coEvery { getAnimeDetailsUseCase(1, true, false) } returns testAnime
        val mockParser = mockk<Parser>(relaxed = true)
        mockkObject(Parser)
        every { Parser.getParserForUrl("https://player/10", any()) } returns mockParser
        coEvery { mockParser.parse(any(), any()) } returns dummyPlayerData

        val viewModel = PlayerScreenViewModel(
            savedStateHandle = SavedStateHandle(mapOf("animeId" to 1, "episodeId" to 10)),
            getAnimeDetailsUseCase = getAnimeDetailsUseCase,
            getAnimeHistoryUseCase = getAnimeHistoryUseCase,
            saveWatchProgressUseCase = saveWatchProgressUseCase,
            parsers = listOf(mockParser),
            okHttpClient = okHttpClient
        )

        viewModel.onProgressChanged(500L, 1_000L, force = true)
        verify(exactly = 0) { saveWatchProgressUseCase(any()) }

        viewModel.onProgressChanged(10_000L, 1_440_000L, force = false)
        viewModel.onProgressChanged(15_000L, 1_440_000L, force = false)
        verify(exactly = 1) { saveWatchProgressUseCase(any()) }

        viewModel.onProgressChanged(20_000L, 1_440_000L, force = true)
        verify(exactly = 2) { saveWatchProgressUseCase(any()) }
    }
}
