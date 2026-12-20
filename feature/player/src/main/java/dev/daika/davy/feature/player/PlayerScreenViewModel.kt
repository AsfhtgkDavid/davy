package dev.daika.davy.feature.player

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.datasource.okhttp.OkHttpDataSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.core.domain.usecase.GetAnimeHistoryUseCase
import dev.daika.davy.core.domain.usecase.SaveWatchProgressUseCase
import dev.daika.davyparsers.Parser
import dev.daika.davyparsers.ParserEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import okhttp3.OkHttpClient
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@Serializable
data class PlayerScreenDestination(
    val animeId: Int,
    val episodeId: Int
)

@HiltViewModel
class PlayerScreenViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val getAnimeHistoryUseCase: GetAnimeHistoryUseCase,
    private val saveWatchProgressUseCase: SaveWatchProgressUseCase,
    parsers: List<@JvmSuppressWildcards Parser>,
    okHttpClient: OkHttpClient
) : ViewModel() {
    private val animeId: Int = checkNotNull(savedStateHandle["animeId"])
    private val sessionManager = PlaybackSessionManager(
        animeId = animeId,
        initialEpisodeId = checkNotNull(savedStateHandle["episodeId"]),
        getAnimeDetailsUseCase = getAnimeDetailsUseCase,
        parsers = parsers
    )

    private var lastSaveAtMs = -1L

    val dataSourceFactory = OkHttpDataSource.Factory(
        okHttpClient.newBuilder()
            .addInterceptor(sessionManager.interceptor)
            .addInterceptor {
                sessionManager.currentSession?.playerData?.interceptor?.invoke(it)
                    ?: it.proceed(it.request())
            }
            .addNetworkInterceptor {
                sessionManager.currentSession?.playerData?.networkInterceptor?.invoke(it)
                    ?: it.proceed(it.request())
            }
            .build()
    )

    private var fetchEpisodeJob: Job? = null

    private val _uiState = MutableStateFlow<PlayerScreenUiState>(PlayerScreenUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        addCloseable { sessionManager.closeCurrentSession() }
        reloadEpisode(sessionManager.currentEpisodeId)
    }

    fun onResumed(currentTime: Long) {
        sessionManager.sendEvent(ParserEvent.RESUMED(currentTime))
    }

    fun onPaused(currentTime: Long) {
        sessionManager.sendEvent(ParserEvent.PAUSED(currentTime))
    }

    fun onSeeked(currentTime: Long) {
        sessionManager.sendEvent(ParserEvent.SEEKED(currentTime))
    }

    fun onTrackChanged(currentTime: Long, resolution: String, subtitleId: Int) {
        val currentAudioId = sessionManager.currentSession?.audioId
            ?: PlaybackSessionManager.DEFAULT_AUDIO_ID
        sessionManager.sendEvent(
            ParserEvent.TRACK_CHANGED(
                currentTime = currentTime,
                resolution = resolution,
                audioId = currentAudioId,
                subtitleId = subtitleId
            )
        )
    }

    fun onDurationUpdated(currentTime: Long, duration: Long) {
        sessionManager.sendEvent(
            ParserEvent.DURATION_UPDATE(
                currentTime = currentTime,
                duration = duration
            )
        )
    }

    fun onProgressChanged(positionMs: Long, durationMs: Long, force: Boolean = false) {
        if (durationMs <= MIN_TRACKABLE_DURATION_MS) return
        val session = sessionManager.currentSession ?: return

        val now = System.currentTimeMillis()
        if (!force && now - lastSaveAtMs < PROGRESS_SAVE_INTERVAL_MS) return
        lastSaveAtMs = now

        saveWatchProgressUseCase(buildWatchHistoryItem(session, positionMs, durationMs, now))
    }

    fun playNextEpisode() {
        sessionManager.selectAdjacentEpisode(delta = 1)?.let(::reloadEpisode)
    }

    fun playPreviousEpisode() {
        sessionManager.selectAdjacentEpisode(delta = -1)?.let(::reloadEpisode)
    }

    private fun reloadEpisode(targetEpisodeId: Int) {
        fetchEpisodeJob?.cancel()
        fetchEpisodeJob = viewModelScope.launch {
            fetchEpisodeData(targetEpisodeId)
        }
    }

    private suspend fun fetchEpisodeData(targetEpisodeId: Int) {
        val previousSuccess = _uiState.value as? PlayerScreenUiState.Success
        _uiState.value =
            previousSuccess?.copy(isEpisodeLoading = true) ?: PlayerScreenUiState.Loading

        try {
            val historyItem = getAnimeHistoryUseCase(animeId)
            val (session, episodeTitle) = sessionManager.refreshAndParseEpisode(targetEpisodeId)
            _uiState.value = buildSuccessUiState(
                session = session,
                episodeTitle = episodeTitle,
                historyItem = historyItem,
                targetEpisodeId = targetEpisodeId
            )
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            sessionManager.closeCurrentSession()
            Log.e(TAG, "Error loading player data: ${e.message}", e)
            _uiState.value = PlayerScreenUiState.Error(e.message ?: "Unknown error")
        }
    }

    companion object {
        private const val TAG = "PlayerScreenViewModel"
        private const val MIN_TRACKABLE_DURATION_MS = 1_000L
        private const val PROGRESS_SAVE_INTERVAL_MS = 30_000L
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

data class SkipSegment(
    val startMs: Long,
    val endMs: Long
)
