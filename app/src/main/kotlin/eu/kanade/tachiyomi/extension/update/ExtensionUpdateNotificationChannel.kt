package eu.kanade.tachiyomi.extension.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import eu.kanade.tachiyomi.R

const val EXTENSION_UPDATE_CHANNEL_ID = "extension_updates"

/** Creating a channel that exists is a no-op, so every notification may call this. */
fun createExtensionUpdateChannel(context: Context) {
    val channel =
        NotificationChannel(
            EXTENSION_UPDATE_CHANNEL_ID,
            context.getString(R.string.extension_update_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )

    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}
