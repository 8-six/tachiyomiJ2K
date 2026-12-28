package eu.kanade.tachiyomi.data.updater

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.work.ForegroundInfo
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.main.EXTRA_SHOW_APP_UPDATE
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.updater.AppUpdateResult
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val UPDATES_CHANNEL_ID = "app_updates"
private const val PROGRESS_CHANNEL_ID = "app_update_progress"

/** J2K's `AppUpdateNotifier`: the update prompt, the download's progress and the install's outcome. */
@Suppress("TooManyFunctions") // One per notification of J2K's updater, and one per button.
class AppUpdateNotifier(
    private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    fun promptUpdate(update: AppUpdateResult.NewUpdate) {
        val text =
            when {
                update.release.isNightly -> R.string.app_update_available_nightly
                update.release.isPreRelease -> R.string.app_update_available_beta
                else -> R.string.app_update_available
            }

        val builder =
            builder(UPDATES_CHANNEL_ID)
                .setContentTitle(context.getString(text))
                .setContentText(update.release.version)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentIntent(openUpdateIntent())
                .setAutoCancel(true)

        // J2K's two buttons: download without opening the app, and the release's page.
        builder.addAction(0, context.getString(UiR.string.ui_download), downloadIntent(update))

        if (update.release.releaseLink.isNotBlank()) {
            builder.addAction(
                0,
                context.getString(R.string.app_update_release_page),
                releasePageIntent(update.release.releaseLink),
            )
        }

        show(id = ID_UPDATER, notification = builder.build())
    }

    /** The foreground notification of the download; [cancel] stops the worker. */
    fun foregroundInfo(
        percent: Int?,
        cancel: PendingIntent,
    ): ForegroundInfo {
        val cancelText = context.getString(UiR.string.ui_cancel)
        val notification =
            builder(PROGRESS_CHANNEL_ID)
                .setContentTitle(context.getString(R.string.app_update_downloading))
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setProgress(PERCENT, percent ?: 0, percent == null)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, cancelText, cancel)
                .build()

        return ForegroundInfo(ID_PROGRESS, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    fun onDownloadError() {
        show(id = ID_UPDATER, notification = message(R.string.app_update_download_error, openAppIntent()))
    }

    /** The installer needs the user to confirm, which an app in the background can't open by itself. */
    fun onInstallReady(confirm: Intent) {
        val intent =
            PendingIntent.getActivity(
                context,
                REQUEST_CONFIRM,
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        show(id = ID_UPDATER, notification = message(R.string.app_update_install_ready, intent))
    }

    fun onInstallError() {
        show(id = ID_UPDATER, notification = message(R.string.app_update_install_error, openAppIntent()))
    }

    fun onInstallFinished(versionName: String) {
        show(
            id = ID_INSTALLED,
            notification =
                builder(UPDATES_CHANNEL_ID)
                    .setContentTitle(context.getString(R.string.app_update_installed_title))
                    .setContentText(context.getString(R.string.app_update_installed, versionName))
                    .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                    .setContentIntent(openAppIntent())
                    .setAutoCancel(true)
                    .build(),
        )
    }

    fun cancel() {
        manager.cancel(ID_UPDATER)
    }

    private fun message(
        text: Int,
        intent: PendingIntent,
    ): Notification =
        builder(UPDATES_CHANNEL_ID)
            .setContentTitle(context.getString(text))
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()

    private fun builder(channel: String): NotificationCompat.Builder {
        createAppUpdateChannels(context)

        return NotificationCompat.Builder(context, channel).setCategory(NotificationCompat.CATEGORY_PROGRESS)
    }

    private fun show(
        id: Int,
        notification: Notification,
    ) {
        val isAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        if (!isAllowed || !manager.areNotificationsEnabled()) return

        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // The permission can be revoked between the check and the call.
        }
    }

    // The dialog's update only lives as long as the process, so the tap asks for a new check.
    private fun openUpdateIntent(): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java)
                .setIdentifier(EXTRA_SHOW_APP_UPDATE)
                .putExtra(EXTRA_SHOW_APP_UPDATE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun downloadIntent(update: AppUpdateResult.NewUpdate): PendingIntent {
        val intent = Intent(context, AppUpdateReceiver::class.java).setAction(AppUpdateReceiver.ACTION_DOWNLOAD)

        return PendingIntent.getBroadcast(
            context,
            0,
            AppUpdateDownloadWorker.putUpdate(intent, update),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun releasePageIntent(url: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun openAppIntent(): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private companion object {
        const val ID_UPDATER = 5001
        const val ID_PROGRESS = 5002
        const val ID_INSTALLED = 5003
        const val REQUEST_CONFIRM = 5004
        const val PERCENT = 100
    }
}

// Creating a channel that exists is a no-op.
private fun createAppUpdateChannels(context: Context) {
    val channels =
        listOf(
            NotificationChannel(
                UPDATES_CHANNEL_ID,
                context.getString(R.string.app_update_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
            NotificationChannel(
                PROGRESS_CHANNEL_ID,
                context.getString(R.string.app_update_progress_channel),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { setShowBadge(false) },
        )

    context.getSystemService(NotificationManager::class.java).createNotificationChannels(channels)
}
