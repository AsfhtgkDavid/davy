package dev.daika.davy.feature.player

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.media3.datasource.DataSpec
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.GetAnimeHistoryUseCase
import dev.daika.davy.core.domain.usecase.SaveWatchProgressUseCase
import dev.daika.davyparsers.MediaStream
import dev.daika.davyparsers.Parser
import dev.daika.davyparsers.PlayerData
import dev.daika.davyparsers.TimeInterval
import dev.daika.davyparsers.Translation
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class PlayerScreenViewModelPlaybackTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase = mockk()
    private val getAnimeHistoryUseCase: GetAnimeHistoryUseCase = mockk()
    private val saveWatchProgressUseCase: SaveWatchProgressUseCase = mockk(relaxed = true)
    private val okHttpClient: OkHttpClient = OkHttpClient()

    private val testAnime = PlayerTestFixtures.testAnime
    private val dummyPlayerData = PlayerTestFixtures.dummyPlayerData

    @Before
    fun setup() {
        coEvery { getAnimeHistoryUseCase(any()) } returns null
    }

    @After
    fun tearDown() {
        unmockkAll()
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

            coVerify(exactly = 2) { mockParser.parse(any(), any()) }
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
            animeId = 1,
            title = "Test Anime",
            poster = "poster.jpg",
            status = AnimeStatus.RELEASED,
            episodeId = 10,
            episodeNumber = "1",
            translationTitle = "Dub",
            positionMs = 1_400_000L,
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
