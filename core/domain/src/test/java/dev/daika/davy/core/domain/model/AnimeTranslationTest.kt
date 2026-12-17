package dev.daika.davy.core.domain.model

import dev.daika.davy.core.domain.repository.PlayerSupportChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AnimeTranslationTest {

    @Test
    fun `getPlayerByEpisodeId returns player when episode exists`() {
        val ep1 = AnimeEpisode(videoId = 101, title = "Episode 1", iframeUrl = "//player.com/1")
        val ep2 = AnimeEpisode(videoId = 102, title = "Episode 2", iframeUrl = "//player.com/2")
        val ep3 = AnimeEpisode(videoId = 201, title = "Episode 1", iframeUrl = "//player2.com/1")

        val player1 = AnimePlayer(player = "Kodik", episodes = listOf(ep1, ep2))
        val player2 = AnimePlayer(player = "Alloha", episodes = listOf(ep3))

        val translation1 = AnimeTranslation(
            title = "Studio Band",
            availablePlayers = listOf(player1)
        )
        val translation2 = AnimeTranslation(
            title = "AniLibria",
            availablePlayers = listOf(player2)
        )

        val translations = listOf(translation1, translation2)

        val foundPlayer = translations.getPlayerByEpisodeId(102)
        assertNotNull(foundPlayer)
        assertEquals("Kodik", foundPlayer?.player)

        val foundPlayer2 = translations.getPlayerByEpisodeId(201)
        assertNotNull(foundPlayer2)
        assertEquals("Alloha", foundPlayer2?.player)
    }

    @Test
    fun `getPlayerByEpisodeId returns null when episode does not exist`() {
        val player = AnimePlayer(
            player = "Kodik",
            episodes = listOf(AnimeEpisode(videoId = 1, title = "1", iframeUrl = "//url/1"))
        )
        val translation = AnimeTranslation(title = "Dub", availablePlayers = listOf(player))

        assertNull(listOf(translation).getPlayerByEpisodeId(999))
        assertNull(emptyList<AnimeTranslation>().getPlayerByEpisodeId(1))
    }

    @Test
    fun `filterSupportedPlayers counts unsupported player views capped to supported episodes and preserves order`() {
        val checker = PlayerSupportChecker { url -> url.startsWith("//kodik") }

        val dubA = AnimeTranslation(
            title = "Dub A",
            availablePlayers = listOf(
                AnimePlayer(
                    player = "Kodik",
                    episodes = listOf(
                        AnimeEpisode(1, "1", "//kodik/1", views = 100L),
                        AnimeEpisode(2, "2", "//kodik/2", views = 150L),
                    )
                ),
                AnimePlayer(
                    player = "Sibnet",
                    episodes = listOf(
                        AnimeEpisode(3, "1", "//sibnet/1", views = 200L),
                        AnimeEpisode(4, "2", "//sibnet/2", views = 50L),
                        AnimeEpisode(5, "3", "//sibnet/3", views = 10_000L), // not in supported player
                    )
                ),
            ),
            views = 10_500L,
        )
        val dubB = AnimeTranslation(
            title = "Dub B",
            availablePlayers = listOf(
                AnimePlayer(
                    player = "Kodik",
                    episodes = listOf(
                        AnimeEpisode(6, "1", "//kodik/b1", views = 800L),
                    )
                ),
            ),
            views = 800L,
        )
        val unsupportedOnly = AnimeTranslation(
            title = "Unsupported",
            availablePlayers = listOf(
                AnimePlayer(
                    player = "Sibnet",
                    episodes = listOf(
                        AnimeEpisode(7, "1", "//sibnet/u1", views = 50_000L),
                    )
                ),
            ),
            views = 50_000L,
        )

        val result = listOf(dubA, dubB, unsupportedOnly).filterSupportedPlayers(checker)

        assertEquals(listOf("Dub A", "Dub B"), result.map { it.title })
        assertEquals(500L, result[0].views)
        assertEquals(listOf("Kodik"), result[0].availablePlayers.map { it.player })
        assertEquals(800L, result[1].views)
    }

    @Test
    fun `maxEpisodeCount returns largest episode count across players or zero`() {
        val translation = AnimeTranslation(
            title = "Dub",
            availablePlayers = listOf(
                AnimePlayer("P1", listOf(AnimeEpisode(1, "1", "//u/1"))),
                AnimePlayer(
                    "P2",
                    listOf(
                        AnimeEpisode(2, "1", "//u/2"),
                        AnimeEpisode(3, "2", "//u/3"),
                    )
                ),
            )
        )

        assertEquals(2, translation.maxEpisodeCount)
        assertEquals(0, AnimeTranslation("Empty", emptyList()).maxEpisodeCount)
    }

    @Test
    fun `sortedByPopularity orders known views desc then episode count desc and nulls last`() {
        val nullViewsManyEps = AnimeTranslation(
            title = "NullMany",
            availablePlayers = listOf(
                AnimePlayer("P", List(12) { AnimeEpisode(it, "$it", "//u/$it") })
            ),
            views = null,
        )
        val nullViewsOneEp = AnimeTranslation(
            title = "NullOne",
            availablePlayers = listOf(
                AnimePlayer("P", listOf(AnimeEpisode(1, "1", "//u/1")))
            ),
            views = null,
        )
        val zeroViewsOneEp = AnimeTranslation(
            title = "ZeroOne",
            availablePlayers = listOf(
                AnimePlayer("P", listOf(AnimeEpisode(1, "1", "//u/1")))
            ),
            views = 0L,
        )
        val zeroViewsManyEps = AnimeTranslation(
            title = "ZeroMany",
            availablePlayers = listOf(
                AnimePlayer("P", List(6) { AnimeEpisode(it, "$it", "//u/$it") })
            ),
            views = 0L,
        )
        val popular = AnimeTranslation(
            title = "Popular",
            availablePlayers = listOf(
                AnimePlayer("P", listOf(AnimeEpisode(1, "1", "//u/1")))
            ),
            views = 1_500L,
        )

        val sorted = listOf(
            nullViewsOneEp,
            zeroViewsOneEp,
            nullViewsManyEps,
            popular,
            zeroViewsManyEps,
        ).sortedByPopularity()

        assertEquals(
            listOf("Popular", "ZeroMany", "ZeroOne", "NullMany", "NullOne"),
            sorted.map { it.title }
        )
    }

    @Test
    fun `totalViews and viewsShare handle normal, single, zero, and null cases`() {
        val t1 = AnimeTranslation("A", emptyList(), views = 750L)
        val t2 = AnimeTranslation("B", emptyList(), views = 250L)
        val tNull = AnimeTranslation("C", emptyList(), views = null)
        val tZero = AnimeTranslation("D", emptyList(), views = 0L)

        val total = listOf(t1, t2, tNull, tZero).totalViews()
        assertEquals(1_000L, total)
        assertEquals(0.75f, t1.viewsShare(total), 0.0001f)
        assertEquals(0.25f, t2.viewsShare(total), 0.0001f)
        assertEquals(0f, tNull.viewsShare(total), 0.0001f)
        assertEquals(0f, tZero.viewsShare(total), 0.0001f)

        assertEquals(1f, t1.viewsShare(listOf(t1).totalViews()), 0.0001f)
        assertEquals(0L, listOf(tNull, tZero).totalViews())
        assertEquals(0f, t1.viewsShare(0L), 0.0001f)
    }
}
