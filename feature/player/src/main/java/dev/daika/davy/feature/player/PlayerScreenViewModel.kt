package dev.daika.davy.feature.player

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.datasource.okhttp.OkHttpDataSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimePlayer
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.WatchHistoryItem
import dev.daika.davy.core.domain.model.getPlayerByEpisodeId
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.GetAnimeHistoryUseCase
import dev.daika.davy.core.domain.usecase.SaveWatchProgressUseCase
import dev.daika.davy.feature.player.network.PlayerInterceptor
import dev.daika.davyparsers.Parser
import dev.daika.davyparsers.ParserEvent
import dev.daika.davyparsers.PlayerData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject

@Serializable
data class PlayerScreenDestination(
    val animeId: Int,
    val episodeId: Int
)

@HiltViewModel
class PlayerScreenViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val getAnimeHistoryUseCase: GetAnimeHistoryUseCase,
    private val saveWatchProgressUseCase: SaveWatchProgressUseCase,
    private val parsers: List<@JvmSuppressWildcards Parser>,
    okHttpClient: OkHttpClient
) : ViewModel() {
    private val animeId: Int = checkNotNull(savedStateHandle["animeId"])

    private val stateLock = Any()
    private var episodeId: Int = checkNotNull(savedStateHandle["episodeId"])

    private val sessionMutex = Mutex()
    private val sessionRef = AtomicReference<PlaybackSession?>(null)
    private var lastSaveAtMs = -1L

    private val interceptor = PlayerInterceptor {
        val targetEpisodeId = synchronized(stateLock) { episodeId }
        runBlocking {
            try {
                refreshAndParseEpisode(targetEpisodeId).first.playerData
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw IOException("Failed to refresh player data", e)
            }
        }
    }

    val dataSourceFactory = OkHttpDataSource.Factory(
        okHttpClient.newBuilder()
            .addInterceptor(interceptor)
            .addInterceptor {
                sessionRef.get()?.playerData?.interceptor?.invoke(it) ?: it.proceed(it.request())
            }
            .addNetworkInterceptor {
                sessionRef.get()?.playerData?.networkInterceptor?.invoke(it)
                    ?: it.proceed(it.request())
            }
            .build()
    )

    private var fetchEpisodeJob: Job? = null

    private val _uiState = MutableStateFlow<PlayerScreenUiState>(PlayerScreenUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        addCloseable { closeCurrentSession() }
        reloadEpisode(synchronized(stateLock) { episodeId })
    }

    private fun closeCurrentSession() {
        val oldSession = synchronized(stateLock) {
            sessionRef.getAndSet(null)
        }
        oldSession?.parser?.closeSession()
    }

    private fun sendParserEvent(event: ParserEvent) {
        sessionRef.get()?.parser?.sendEvent(event)
    }

    fun onResumed(currentTime: Long) {
        sendParserEvent(ParserEvent.RESUMED(currentTime))
    }

    fun onPaused(currentTime: Long) {
        sendParserEvent(ParserEvent.PAUSED(currentTime))
    }

    fun onSeeked(currentTime: Long) {
        sendParserEvent(ParserEvent.SEEKED(currentTime))
    }

    fun onTrackChanged(currentTime: Long, resolution: String, subtitleId: Int) {
        val currentAudioId = sessionRef.get()?.audioId ?: "0"
        sendParserEvent(
            ParserEvent.TRACK_CHANGED(
                currentTime = currentTime,
                resolution = resolution,
                audioId = currentAudioId,
                subtitleId = subtitleId
            )
        )
    }

    fun onDurationUpdated(currentTime: Long, duration: Long) {
        sendParserEvent(
            ParserEvent.DURATION_UPDATE(
                currentTime = currentTime,
                duration = duration
            )
        )
    }

    fun onProgressChanged(positionMs: Long, durationMs: Long, force: Boolean = false) {
        if (durationMs <= 1_000L) return
        val session = sessionRef.get() ?: return

        val now = System.currentTimeMillis()
        if (!force && now - lastSaveAtMs < 30_000L) return
        lastSaveAtMs = now

        saveWatchProgressUseCase(
            WatchHistoryItem(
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
                    .flatMap { it.availablePlayers }.flatMap { it.episodes }
                    .mapNotNull { it.title.toIntOrNull() }.maxOrNull() ?: 0,
                totalEpisodes = session.anime.totalEpisodes,
                airedEpisodes = session.anime.airedEpisodes,
                nextEpisodeAtSec = session.anime.nextEpisodeDate,
                updatedAt = now,
                watchedAt = now,
            )
        )
    }

    fun playNextEpisode() = switchEpisode(delta = 1)

    fun playPreviousEpisode() = switchEpisode(delta = -1)

    private fun switchEpisode(delta: Int) {
        val targetEpisodeId = synchronized(stateLock) {
            val episodes = sessionRef.get()?.player?.episodes ?: return
            val currentIndex = episodes.indexOfFirst { it.videoId == episodeId }
            if (currentIndex == -1) return
            val targetEpisode = episodes.getOrNull(currentIndex + delta) ?: return
            episodeId = targetEpisode.videoId
            targetEpisode.videoId
        }
        reloadEpisode(targetEpisodeId)
    }

    private fun reloadEpisode(targetEpisodeId: Int) {
        fetchEpisodeJob?.cancel()
        fetchEpisodeJob = viewModelScope.launch {
            fetchEpisodeData(targetEpisodeId)
        }
    }

    private suspend fun refreshAndParseEpisode(targetEpisodeId: Int): Pair<PlaybackSession, String> =
        sessionMutex.withLock {
            if (synchronized(stateLock) { targetEpisodeId != episodeId }) {
                throw CancellationException("Episode changed during refresh")
            }

            closeCurrentSession()

            val currentAnime = getAnimeDetailsUseCase(
                animeId,
                needVideos = true, onlySupportedPlayers = false
            )
            val currentPlayer = currentAnime.translations.getPlayerByEpisodeId(targetEpisodeId)
                ?: throw IllegalArgumentException("Episode not found")
            val currentEpisode = currentPlayer.episodes.first { it.videoId == targetEpisodeId }

            val iframeUrl = if (currentEpisode.iframeUrl.startsWith("http")) {
                currentEpisode.iframeUrl
            } else {
                "https:${currentEpisode.iframeUrl}"
            }
            val referer = "https://old.yummyani.me/catalog/item/${currentAnime.url}"

            val parser = Parser.getParserForUrl(iframeUrl, parsers)
                ?: throw IllegalArgumentException("No parser found for $iframeUrl")

            val newPlayerData = try {
                parser.parse(iframeUrl, referer)
            } catch (e: Throwable) {
                parser.closeSession()
                throw e
            }
            val defaultTranslation = newPlayerData.translations.firstOrNull { it.isDefault }
                ?: newPlayerData.translations.firstOrNull()
            val currentTranslation = currentAnime.translations.firstOrNull { translation ->
                translation.availablePlayers.any { player ->
                    player.episodes.any { it.videoId == targetEpisodeId }
                }
            }

            val session = PlaybackSession(
                anime = currentAnime,
                player = currentPlayer,
                parser = parser,
                playerData = newPlayerData,
                audioId = defaultTranslation?.id ?: "0",
                episodeId = targetEpisodeId,
                episodeNumber = currentEpisode.title,
                translationTitle = currentTranslation?.title ?: ""
            )

            val published = synchronized(stateLock) {
                if (targetEpisodeId != episodeId) {
                    false
                } else {
                    sessionRef.set(session)
                    interceptor.setPlayerData(newPlayerData)
                    true
                }
            }
            if (!published) {
                parser.closeSession()
                throw CancellationException("Episode changed during refresh")
            }

            session to currentEpisode.title
        }

    private suspend fun fetchEpisodeData(targetEpisodeId: Int) {
        val previousSuccess = _uiState.value as? PlayerScreenUiState.Success
        _uiState.value =
            previousSuccess?.copy(isEpisodeLoading = true) ?: PlayerScreenUiState.Loading

        try {
            val historyItem = getAnimeHistoryUseCase(animeId)

            val (session, episodeTitle) = refreshAndParseEpisode(targetEpisodeId)
            val playerData = session.playerData
            val translation = playerData.translations.firstOrNull { it.isDefault }
                ?: playerData.translations.firstOrNull()
                ?: throw IllegalStateException("No video translations available")

            val sortedResolutions = translation.streams
                .sortedBy { it.quality.filter(Char::isDigit).toIntOrNull() ?: 0 }
                .map {
                    Resolution(
                        src = "https://davy/video/${it.quality}/${
                            it.urls.first().toHttpUrl().pathSegments.last()
                        }",
                        quality = it.quality
                    )
                }

            if (sortedResolutions.isEmpty()) {
                throw IllegalStateException("No video streams available")
            }

            val skipSegments = playerData.skipTimes
                .map { interval ->
                    SkipSegment(
                        startMs = interval.start * 1000L,
                        endMs = interval.end * 1000L
                    )
                }
                .filter { it.endMs > it.startMs }
                .sortedBy { it.startMs }

            _uiState.value = PlayerScreenUiState.Success(
                availableResolutions = sortedResolutions,
                availableSubtitles = playerData.subtitles.mapIndexed { index, track ->
                    Subtitle(
                        id = index,
                        label = track.label,
                        src = "https://davy/sub/${
                            URLEncoder.encode(track.label, "UTF-8").replace("+", "%20")
                        }/${track.src.toHttpUrl().pathSegments.last()}",
                        default = track.isDefault
                    )
                },
                skipSegments = skipSegments,
                animeTitle = session.anime.title,
                episodeNumber = episodeTitle,
                isEpisodeLoading = false,
                initialPositionMs = historyItem?.takeIf { it.episodeId == targetEpisodeId && !it.isEpisodeCompleted }?.positionMs
                    ?: 0L
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            closeCurrentSession()
            Log.e("PlayerScreenViewModel", "Error loading player data: ${e.message}", e)
            _uiState.value = PlayerScreenUiState.Error(e.message ?: "Unknown error")
        }
    }
}

sealed interface PlayerScreenUiState {
    object Loading : PlayerScreenUiState
    data class Success(
        val availableResolutions: List<Resolution>,
        val availableSubtitles: List<Subtitle>,
        val skipSegments: List<SkipSegment>,
        val animeTitle: String,
        val episodeNumber: String,
        val isEpisodeLoading: Boolean,
        val initialPositionMs: Long,
    ) : PlayerScreenUiState

    data class Error(val message: String) : PlayerScreenUiState
}

data class Resolution(
    val src: String,
    val quality: String
)

data class Subtitle(
    val id: Int,
    val label: String,
    val src: String,
    val default: Boolean
)

private data class PlaybackSession(
    val anime: Anime,
    val player: AnimePlayer,
    val parser: Parser,
    val playerData: PlayerData,
    val audioId: String,
    val episodeId: Int,
    val episodeNumber: String,
    val translationTitle: String,
)

data class SkipSegment(
    val startMs: Long,
    val endMs: Long
)
