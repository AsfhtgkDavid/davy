package dev.daika.davy.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.daika.davy.MainActivity
import dev.daika.davy.core.domain.model.NewEpisodeRelease
import dev.daika.davy.core.domain.notification.EpisodeNotifier
import dev.daika.davy.core.ui.R
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidEpisodeNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) : EpisodeNotifier {

    override fun ensureChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_episodes_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_episodes_description)
        }
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    override suspend fun notifyNewEpisode(release: NewEpisodeRelease) {
        if (!hasNotificationPermission()) return
        ensureChannel()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ANIME_ID, release.animeId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            release.animeId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (release.previousEpisode > 0 && release.newEpisode - release.previousEpisode > 1) {
            context.getString(
                R.string.notification_new_episodes_range,
                release.previousEpisode + 1,
                release.newEpisode
            )
        } else {
            context.getString(R.string.notification_new_episode_single, release.newEpisode)
        }

        val posterBitmap = loadPosterBitmap(release.poster)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_episode)
            .setContentTitle(release.title)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (posterBitmap != null) {
            builder.setLargeIcon(posterBitmap)
        }

        NotificationManagerCompat.from(context).notify(
            NOTIFICATION_ID_BASE + release.animeId,
            builder.build()
        )
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private suspend fun loadPosterBitmap(poster: String): Bitmap? {
        if (poster.isBlank()) return null
        val url = if (poster.startsWith("http://") || poster.startsWith("https://")) {
            poster
        } else {
            "https://${poster.removePrefix("//")}"
        }
        return runCatching {
            val loader = SingletonImageLoader.get(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            (result as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    }

    companion object {
        const val CHANNEL_ID = "ongoing_episodes"
        const val EXTRA_ANIME_ID = "extra_anime_id"
        private const val NOTIFICATION_ID_BASE = 10_000
    }
}
