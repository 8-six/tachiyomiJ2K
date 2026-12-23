package eu.kanade.tachiyomi.data.notification

import android.annotation.SuppressLint
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.library.update.canPostNotifications
import eu.kanade.tachiyomi.data.library.update.notifySafely
import eu.kanade.tachiyomi.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal const val INCOGNITO_NOTIFICATION_ID = 4300
private const val INCOGNITO_CHANNEL_ID = "incognito_mode_channel"

/** J2K's standing notification while incognito mode is on; a tap turns the mode off. */
@SingleIn(AppScope::class)
@Inject
class IncognitoNotification(
    private val context: Application,
    private val preferences: Preferences,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            preferences.incognitoMode().changes().collect(::show)
        }
    }

    // J2K's notification turns the mode off with a tap, without opening the app.
    @SuppressLint("LaunchActivityFromNotification")
    internal fun show(isIncognito: Boolean) {
        val manager = NotificationManagerCompat.from(context)

        if (!isIncognito) {
            manager.cancel(INCOGNITO_NOTIFICATION_ID)

            return
        }

        if (!context.canPostNotifications(manager)) return

        context
            .getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel(
                    INCOGNITO_CHANNEL_ID,
                    context.getString(R.string.incognito_notification_title),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )

        val turnOff =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, IncognitoOffReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val notification =
            NotificationCompat
                .Builder(context, INCOGNITO_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(context.getString(R.string.incognito_notification_title))
                .setContentText(context.getString(R.string.incognito_notification_text))
                .setContentIntent(turnOff)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build()

        manager.notifySafely(id = INCOGNITO_NOTIFICATION_ID, notification = notification)
    }
}
