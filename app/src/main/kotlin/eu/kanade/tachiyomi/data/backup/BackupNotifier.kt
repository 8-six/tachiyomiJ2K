package eu.kanade.tachiyomi.data.backup

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.backup.BackupRestoreReport
import eu.kanade.tachiyomi.core.preferences.Preferences
import java.time.Duration
import eu.kanade.tachiyomi.core.ui.R as UiR

// J2K's channel ids, so users who move from J2K find the same channels in the system settings.
private const val PROGRESS_CHANNEL_ID = "backup_restore_progress_channel"
private const val COMPLETE_CHANNEL_ID = "backup_restore_complete_channel"
private const val PROGRESS_ID = -502
private const val COMPLETE_ID = -503
private const val SECONDS_PER_MINUTE = 60
private const val STOP_REQUEST = 0
private const val SHARE_REQUEST = 1
private const val LOG_REQUEST = 2
private const val BACKUP_MIME_TYPE = "application/x-protobuf+gzip"
private const val LOG_MIME_TYPE = "text/plain"

/** J2K's backup and restore notifications: an ongoing one while the job runs, then its result. */
@Inject
class BackupNotifier(
    private val application: Application,
    private val preferences: Preferences,
) {
    fun showProgress(isRestore: Boolean) {
        val title = application.getString(if (isRestore) R.string.restoring_backup else R.string.creating_backup)
        val builder =
            builder(PROGRESS_CHANNEL_ID)
                .setContentTitle(title)
                .setOngoing(true)
                .setProgress(0, 0, true)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        if (isRestore) builder.addStopAction()

        notify(id = PROGRESS_ID, builder = builder)
    }

    /** J2K's restore progress: the work's title, unless content is hidden, over a bar counted per work, X of N. */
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
                    .setContentText(title.takeUnless { preferences.hideNotificationContent().get() })
                    .setSubText("$done/$total")
                    .setOngoing(true)
                    .setProgress(total, done, false)
                    .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                    .addStopAction(),
        )
    }

    /** The new backup at [uri], with J2K's Share action. */
    fun showBackupCreated(uri: Uri) {
        val send =
            Intent(Intent.ACTION_SEND)
                .setType(BACKUP_MIME_TYPE)
                .putExtra(Intent.EXTRA_STREAM, uri)
        val share =
            NotificationCompat.Action(
                R.drawable.ic_share_24dp,
                application.getString(UiR.string.ui_share),
                openFile(intent = send, uri = uri, request = SHARE_REQUEST),
            )

        showResult(title = application.getString(R.string.backup_created), text = null, action = share)
    }

    /** What the restore brought back, how long it took and, when it skipped anything, the log at [logUri]. */
    fun showRestoreCompleted(
        report: BackupRestoreReport,
        elapsedMillis: Long,
        logUri: Uri?,
    ) {
        val elapsed = Duration.ofMillis(elapsedMillis)
        val duration =
            application.getString(R.string.restore_duration, elapsed.toMinutes(), elapsed.seconds % SECONDS_PER_MINUTE)
        val text =
            application.resources.getQuantityString(
                R.plurals.restore_completed_message,
                report.restoredWorks,
                report.restoredWorks,
                duration,
                report.ignored.size,
            )
        val log =
            logUri?.let { uri ->
                NotificationCompat.Action(
                    R.drawable.ic_visibility_24dp,
                    application.getString(R.string.restore_open_log),
                    openFile(
                        intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, LOG_MIME_TYPE),
                        uri = uri,
                        request = LOG_REQUEST,
                    ),
                )
            }

        showResult(title = application.getString(R.string.restore_completed), text = text, action = log)
    }

    fun showResult(
        title: String,
        text: String?,
        action: NotificationCompat.Action? = null,
    ) {
        NotificationManagerCompat.from(application).cancel(PROGRESS_ID)

        val builder =
            builder(COMPLETE_CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)

        action?.let(builder::addAction)
        notify(id = COMPLETE_ID, builder = builder)
    }

    // Android 12 lets no receiver open an activity from a notification, so the action opens the chooser itself.
    private fun openFile(
        intent: Intent,
        uri: Uri,
        request: Int,
    ): PendingIntent {
        intent.clipData = ClipData.newRawUri(null, uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        return PendingIntent.getActivity(
            application,
            request,
            Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun NotificationCompat.Builder.addStopAction(): NotificationCompat.Builder =
        addAction(
            R.drawable.ic_close_24dp,
            application.getString(R.string.restore_stop),
            PendingIntent.getBroadcast(
                application,
                STOP_REQUEST,
                Intent(application, RestoreStopReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )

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
