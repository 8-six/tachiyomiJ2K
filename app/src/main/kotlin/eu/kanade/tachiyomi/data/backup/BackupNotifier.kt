package eu.kanade.tachiyomi.data.backup

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.R

// J2K's channel ids, so users who move from J2K find the same channels in the system settings.
private const val PROGRESS_CHANNEL_ID = "backup_restore_progress_channel"
private const val COMPLETE_CHANNEL_ID = "backup_restore_complete_channel"
private const val PROGRESS_ID = -502
private const val COMPLETE_ID = -503

/** J2K's backup and restore notifications: an ongoing one while the job runs, then its result. */
@Inject
class BackupNotifier(
    private val application: Application,
) {
    fun showProgress(isRestore: Boolean) {
        val title = application.getString(if (isRestore) R.string.restoring_backup else R.string.creating_backup)

        notify(
            id = PROGRESS_ID,
            builder =
                builder(PROGRESS_CHANNEL_ID)
                    .setContentTitle(title)
                    .setOngoing(true)
                    .setProgress(0, 0, true)
                    .setCategory(NotificationCompat.CATEGORY_PROGRESS),
        )
    }

    /** J2K's restore progress: the work's title over a bar counted per work, X of N. */
    fun showRestoreProgress(
        done: Int,
        total: Int,
        title: String,
    ) {
        notify(
            id = PROGRESS_ID,
            builder =
                builder(PROGRESS_CHANNEL_ID)
                    .setContentTitle(application.getString(R.string.restoring_backup))
                    .setContentText(title)
                    .setSubText("$done/$total")
                    .setOngoing(true)
                    .setProgress(total, done, false)
                    .setCategory(NotificationCompat.CATEGORY_PROGRESS),
        )
    }

    fun showResult(
        title: String,
        text: String?,
    ) {
        NotificationManagerCompat.from(application).cancel(PROGRESS_ID)
        notify(
            id = COMPLETE_ID,
            builder =
                builder(COMPLETE_CHANNEL_ID)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setAutoCancel(true),
        )
    }

    private fun builder(channel: String): NotificationCompat.Builder =
        NotificationCompat
            .Builder(application, channel)
            .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
            .setOnlyAlertOnce(true)
            .setSilent(true)

    private fun notify(
        id: Int,
        builder: NotificationCompat.Builder,
    ) {
        val manager = NotificationManagerCompat.from(application)
        val isPermissionGranted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(application, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        if (!isPermissionGranted || !manager.areNotificationsEnabled()) return

        createChannels()

        try {
            manager.notify(id, builder.build())
        } catch (_: SecurityException) {
            // The permission can be revoked between the check and the call.
        }
    }

    private fun createChannels() {
        val channels =
            listOf(
                NotificationChannel(
                    PROGRESS_CHANNEL_ID,
                    application.getString(R.string.backup_channel_progress),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { setShowBadge(false) },
                NotificationChannel(
                    COMPLETE_CHANNEL_ID,
                    application.getString(R.string.backup_channel_complete),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { setShowBadge(false) },
            )

        application.getSystemService(NotificationManager::class.java).createNotificationChannels(channels)
    }
}
