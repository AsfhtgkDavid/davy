package dev.daika.davy.feature.player

import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.domain.model.AnimeEpisode
import dev.daika.davy.core.domain.model.AnimePlayer
import dev.daika.davy.core.domain.model.AnimeRating
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.AnimeTranslation
import dev.daika.davyparsers.MediaStream
import dev.daika.davyparsers.PlayerData
import dev.daika.davyparsers.SubtitleTrack
import dev.daika.davyparsers.Translation

internal object PlayerTestFixtures {
    val testAnime = Anime(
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

    val dummyPlayerData = PlayerData(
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
}
