package dev.daika.davy.notification

import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import dev.daika.davy.core.domain.model.NewEpisodeRelease
import dev.daika.davy.core.ui.R
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import java.io.IOException

class AndroidEpisodeNotifierTest {

    private val context: Context = mockk(relaxed = true)
    private val notificationManager: NotificationManager = mockk(relaxed = true)

    @Before
    fun setup() {
        every { context.getSystemService(Context.NOTIFICATION_SERVICE) } returns notificationManager
        every { context.getString(R.string.notification_channel_episodes_name) } returns "New episodes"
        every { context.getString(R.string.notification_channel_episodes_description) } returns "Ongoing updates"
        every {
            context.getString(R.string.notification_new_episode_single, any())
        } answers {
            val episode = secondArg<Array<Any>>().first()
            "Episode $episode is out"
        }
        every {
            context.getString(R.string.notification_new_episodes_range, any(), any())
        } answers {
            val args = secondArg<Array<Any>>()
            "Episodes ${args[0]}-${args[1]} are out"
        }
    }

    @Test
    fun `ensureChannel creates notification channel when NotificationManager is available`() {
        val notifier = AndroidEpisodeNotifier(
            context = context,
            permissionChecker = { true },
            posterLoader = { null },
            notificationPoster = {},
        )

        notifier.ensureChannel()

        verify(exactly = 1) { notificationManager.createNotificationChannel(any()) }
    }

    @Test
    fun `ensureChannel does nothing when NotificationManager is missing`() {
        every { context.getSystemService(Context.NOTIFICATION_SERVICE) } returns null
        val notifier = AndroidEpisodeNotifier(
            context = context,
            permissionChecker = { true },
            posterLoader = { null },
            notificationPoster = {},
        )

        notifier.ensureChannel()

        verify(exactly = 0) { notificationManager.createNotificationChannel(any()) }
    }

    @Test
    fun `notifyNewEpisode skips posting when permission is denied`() = runTest {
        val posted = mutableListOf<AndroidEpisodeNotifier.EpisodeNotificationPayload>()
        val notifier = AndroidEpisodeNotifier(
            context = context,
            permissionChecker = { false },
            posterLoader = { null },
            notificationPoster = posted::add,
        )

        notifier.notifyNewEpisode(NewEpisodeRelease(42, "Frieren", "poster.jpg", 5, 6))

        assertEquals(0, posted.size)
        verify(exactly = 0) { notificationManager.createNotificationChannel(any()) }
    }

    @Test
    fun `notifyNewEpisode posts payload with offset id, formatted text, and normalized poster url`() = runTest {
        val posted = mutableListOf<AndroidEpisodeNotifier.EpisodeNotificationPayload>()
        val loadedUrls = mutableListOf<String>()
        val bitmap: Bitmap = mockk(relaxed = true)
        val notifier = AndroidEpisodeNotifier(
            context = context,
            permissionChecker = { true },
            posterLoader = { url ->
                loadedUrls.add(url)
                bitmap
            },
            notificationPoster = posted::add,
        )

        notifier.notifyNewEpisode(NewEpisodeRelease(42, "Frieren", "//cdn.example/p.jpg", 5, 8))

        assertEquals(1, posted.size)
        val payload = posted.single()
        assertEquals(AndroidEpisodeNotifier.NOTIFICATION_ID_BASE + 42, payload.notificationId)
        assertEquals(42, payload.animeId)
        assertEquals("Frieren", payload.title)
        assertEquals("Episodes 6-8 are out", payload.contentText)
        assertSame(bitmap, payload.posterBitmap)
        assertEquals(listOf("https://cdn.example/p.jpg"), loadedUrls)
        verify(exactly = 1) { notificationManager.createNotificationChannel(any()) }
    }

    @Test
    fun `notifyNewEpisode still posts notification if poster loader throws`() = runTest {
        val posted = mutableListOf<AndroidEpisodeNotifier.EpisodeNotificationPayload>()
        val notifier = AndroidEpisodeNotifier(
            context = context,
            permissionChecker = { true },
            posterLoader = { throw IOException("network error") },
            notificationPoster = posted::add,
        )

        notifier.notifyNewEpisode(NewEpisodeRelease(7, "Dandadan", "https://cdn.example/p.jpg", 1, 2))

        assertEquals(1, posted.size)
        assertEquals(AndroidEpisodeNotifier.NOTIFICATION_ID_BASE + 7, posted.single().notificationId)
        assertEquals("Episode 2 is out", posted.single().contentText)
        assertNull(posted.single().posterBitmap)
    }

    @Test
    fun `formatContentText formats single episode and multi-episode ranges`() {
        val notifier = AndroidEpisodeNotifier(
            context = context,
            permissionChecker = { true },
            posterLoader = { null },
            notificationPoster = {},
        )

        assertEquals(
            "Episode 6 is out",
            notifier.formatContentText(NewEpisodeRelease(1, "A", "", previousEpisode = 5, newEpisode = 6)),
        )
        assertEquals(
            "Episode 3 is out",
            notifier.formatContentText(NewEpisodeRelease(1, "A", "", previousEpisode = 0, newEpisode = 3)),
        )
        assertEquals(
            "Episodes 6-8 are out",
            notifier.formatContentText(NewEpisodeRelease(1, "A", "", previousEpisode = 5, newEpisode = 8)),
        )
    }

    @Test
    fun `normalizePosterUrl handles full urls, protocol-relative, bare paths, and blanks`() {
        assertNull(AndroidEpisodeNotifier.normalizePosterUrl(""))
        assertNull(AndroidEpisodeNotifier.normalizePosterUrl("   "))
        assertEquals(
            "https://cdn.example/a.jpg",
            AndroidEpisodeNotifier.normalizePosterUrl("https://cdn.example/a.jpg"),
        )
        assertEquals(
            "http://cdn.example/a.jpg",
            AndroidEpisodeNotifier.normalizePosterUrl("http://cdn.example/a.jpg"),
        )
        assertEquals(
            "https://cdn.example/a.jpg",
            AndroidEpisodeNotifier.normalizePosterUrl("//cdn.example/a.jpg"),
        )
        assertEquals(
            "https://cdn.example/a.jpg",
            AndroidEpisodeNotifier.normalizePosterUrl("cdn.example/a.jpg"),
        )
    }
}
