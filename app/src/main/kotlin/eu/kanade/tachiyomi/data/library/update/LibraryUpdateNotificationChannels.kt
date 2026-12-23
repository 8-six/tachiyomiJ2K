package eu.kanade.tachiyomi.data.library.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import eu.kanade.tachiyomi.R

// J2K's channel ids, so users who move from J2K find the same channels in the system settings.
const val LIBRARY_PROGRESS_CHANNEL_ID = "library_progress_channel"
const val LIBRARY_ERROR_CHANNEL_ID = "library_errors_channel"
const val NEW_CHAPTERS_CHANNEL_ID = "new_chapters_channel"
const val LIBRARY_SKIPPED_CHANNEL_ID = "library_skipped_channel"

/** Creating a channel that exists is a no-op, so every notification may call this. */
fun createLibraryUpdateChannels(context: Context) {
    val channels =
        listOf(
            NotificationChannel(
                LIBRARY_PROGRESS_CHANNEL_ID,
                context.getString(R.string.library_update_channel_progress),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { setShowBadge(false) },
            NotificationChannel(
                LIBRARY_ERROR_CHANNEL_ID,
                context.getString(R.string.library_update_channel_errors),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { setShowBadge(false) },
            NotificationChannel(
                LIBRARY_SKIPPED_CHANNEL_ID,
                context.getString(R.string.library_update_channel_skipped),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { setShowBadge(false) },
            NotificationChannel(
                NEW_CHAPTERS_CHANNEL_ID,
                context.getString(R.string.library_update_channel_new_chapters),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )

    context.getSystemService(NotificationManager::class.java).createNotificationChannels(channels)
}
