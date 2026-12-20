package dev.daika.davy.feature.player

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeEpisode
import dev.daika.davy.core.domain.model.AnimePlayer
import dev.daika.davy.core.domain.model.getPlayerByEpisodeId
import dev.daika.davy.core.domain.usecase.GetAnimeDetailsUseCase
import dev.daika.davy.feature.player.network.PlayerInterceptor
import dev.daika.davyparsers.Parser
import dev.daika.davyparsers.ParserEvent
import dev.daika.davyparsers.PlayerData
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.cancellation.CancellationException

internal class PlaybackSessionManager(
    private val animeId: Int,
    initialEpisodeId: Int,
    private val getAnimeDetailsUseCase: GetAnimeDetailsUseCase,
    private val parsers: List<Parser>
) {
    private val stateLock = Any()
    private var episodeId: Int = initialEpisodeId

    private val sessionMutex = Mutex()
    private val sessionRef = AtomicReference<PlaybackSession?>(null)

    val currentSession: PlaybackSession?
        get() = sessionRef.get()

    val currentEpisodeId: Int
        get() = synchronized(stateLock) { episodeId }

    val interceptor = PlayerInterceptor {
        val targetEpisodeId = currentEpisodeId
        runBlocking {
            try {
                refreshAndParseEpisode(targetEpisodeId).first.playerData
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                throw IOException("Failed to refresh player data", e)
            }
        }
    }

    fun closeCurrentSession() {
        val oldSession = synchronized(stateLock) {
            sessionRef.getAndSet(null)
        }
        oldSession?.parser?.closeSession()
    }

    fun sendEvent(event: ParserEvent) {
        sessionRef.get()?.parser?.sendEvent(event)
    }

    fun selectAdjacentEpisode(delta: Int): Int? = synchronized(stateLock) {
        val episodes = sessionRef.get()?.player?.episodes ?: return@synchronized null
        val currentIndex = episodes.indexOfFirst { it.videoId == episodeId }
        val targetEpisode = if (currentIndex != -1) {
            episodes.getOrNull(currentIndex + delta)
        } else {
            null
        }
        targetEpisode?.also { episodeId = it.videoId }?.videoId
    }

    suspend fun refreshAndParseEpisode(targetEpisodeId: Int): Pair<PlaybackSession, String> =
        sessionMutex.withLock {
            if (currentEpisodeId != targetEpisodeId) {
                throw CancellationException("Episode changed during refresh")
            }

            closeCurrentSession()

            val currentAnime = getAnimeDetailsUseCase(
                animeId,
                needVideos = true,
                onlySupportedPlayers = false
            )
            val currentPlayer = requireNotNull(
                currentAnime.translations.getPlayerByEpisodeId(targetEpisodeId)
            ) { "Episode not found" }
            val currentEpisode = currentPlayer.episodes.first { it.videoId == targetEpisodeId }

            val iframeUrl = if (currentEpisode.iframeUrl.startsWith("http")) {
                currentEpisode.iframeUrl
            } else {
                "https:${currentEpisode.iframeUrl}"
            }
            val referer = "https://old.yummyani.me/catalog/item/${currentAnime.url}"

            val parser = requireNotNull(Parser.getParserForUrl(iframeUrl, parsers)) {
                "No parser found for $iframeUrl"
            }

            val newPlayerData = parseWithCleanup(parser, iframeUrl, referer)
            val session = buildSession(
                anime = currentAnime,
                player = currentPlayer,
                episode = currentEpisode,
                parser = parser,
                playerData = newPlayerData
            )

            if (!publishSession(targetEpisodeId, session)) {
                parser.closeSession()
                throw CancellationException("Episode changed during refresh")
            }

            session to currentEpisode.title
        }

    private suspend fun parseWithCleanup(
        parser: Parser,
        iframeUrl: String,
        referer: String
    ): PlayerData = try {
        parser.parse(iframeUrl, referer)
    } catch (@Suppress("TooGenericExceptionCaught") e: Throwable) {
        parser.closeSession()
        throw e
    }

    private fun buildSession(
        anime: Anime,
        player: AnimePlayer,
        episode: AnimeEpisode,
        parser: Parser,
        playerData: PlayerData
    ): PlaybackSession {
        val defaultTranslation = playerData.translations.firstOrNull { it.isDefault }
            ?: playerData.translations.firstOrNull()
        val currentTranslation = anime.translations.firstOrNull { translation ->
            translation.availablePlayers.any { candidatePlayer ->
                candidatePlayer.episodes.any { it.videoId == episode.videoId }
            }
        }
        return PlaybackSession(
            anime = anime,
            player = player,
            parser = parser,
            playerData = playerData,
            audioId = defaultTranslation?.id ?: DEFAULT_AUDIO_ID,
            episodeId = episode.videoId,
            episodeNumber = episode.title,
            translationTitle = currentTranslation?.title ?: ""
        )
    }

    private fun publishSession(targetEpisodeId: Int, session: PlaybackSession): Boolean =
        synchronized(stateLock) {
            if (targetEpisodeId != episodeId) {
                false
            } else {
                sessionRef.set(session)
                interceptor.setPlayerData(session.playerData)
                true
            }
        }

    companion object {
        const val DEFAULT_AUDIO_ID = "0"
    }
}

internal data class PlaybackSession(
    val anime: Anime,
    val player: AnimePlayer,
    val parser: Parser,
    val playerData: PlayerData,
    val audioId: String,
    val episodeId: Int,
    val episodeNumber: String,
    val translationTitle: String,
)
