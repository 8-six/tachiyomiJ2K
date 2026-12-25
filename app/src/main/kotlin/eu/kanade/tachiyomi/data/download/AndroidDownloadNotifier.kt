package eu.kanade.tachiyomi.data.download

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.download.DownloadKey
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.ui.main.MainActivity

class AndroidDownloadNotifier(
    private val context: Context,
    private val preferences: Preferences,
    private val isWaitingForWifi: () -> Boolean = { false },
) : DownloadNotifier {
    private val notifiedErrors = mutableMapOf<DownloadKey, String?>()

    override fun showProgress(state: DownloadQueueState) {
        val task =
            state.tasks.firstOrNull { it.status == DownloadStatus.DOWNLOADING }
                ?: state.tasks.firstOrNull { it.status == DownloadStatus.QUEUED }
                ?: return
        val manager = NotificationManagerCompat.from(context)

        if (!isAllowed(manager)) return

        createDownloadChannel(context)

        val isContentHidden = preferences.hideNotificationContent().get()
        val title =
            if (isContentHidden) {
                context.getString(R.string.download_notification_generic_title)
            } else {
                context.getString(
                    R.string.download_notification_title,
                    task.target.work.title,
                    task.target.chapter.title,
                )
            }

        val text = progressText(task = task, isContentHidden = isContentHidden)

        val builder =
            NotificationCompat
                .Builder(context, DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openAppIntent())
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .addAction(action(DownloadAction.PAUSE, R.string.download_notification_pause))
                .apply {
                    if (task.progress.totalFiles > 0) {
                        setProgress(task.progress.totalFiles, task.progress.downloadedFiles, false)
                    } else {
                        setProgress(0, 0, true)
                    }
                }

        val notification = builder.build()

        notify(manager = manager, id = PROGRESS_NOTIFICATION_ID, notification = notification)
    }

    // What the progress notification says under the chapter's name.
    private fun progressText(
        task: DownloadTask,
        isContentHidden: Boolean,
    ): String =
        when {
            isContentHidden -> {
                context.getString(R.string.download_notification_generic_text)
            }

            isWaitingForWifi() -> {
                context.getString(R.string.download_notification_no_wifi)
            }

            task.progress.totalFiles > 0 -> {
                context.resources.getQuantityString(
                    R.plurals.download_notification_progress,
                    task.progress.totalFiles,
                    task.progress.downloadedFiles,
                    task.progress.totalFiles,
                )
            }

            else -> {
                context.getString(R.string.download_notification_waiting)
            }
        }

    override fun onFinished(state: DownloadQueueState) {
        val manager = NotificationManagerCompat.from(context)

        manager.cancel(PROGRESS_NOTIFICATION_ID)
        val activeErrors =
            state.tasks.filter { task -> task.status == DownloadStatus.ERROR }.associate { task ->
                task.key to task.error
            }

        notifiedErrors.keys.retainAll(activeErrors.keys)

        if (activeErrors.isEmpty()) {
            manager.cancel(ERROR_NOTIFICATION_ID)
        } else {
            val failed =
                state.tasks.firstOrNull { task ->
                    task.status == DownloadStatus.ERROR && notifiedErrors[task.key] != task.error
                }

            notifiedErrors.putAll(activeErrors)

            if (failed != null && isAllowed(manager)) {
                createDownloadChannel(context)

                val isContentHidden = preferences.hideNotificationContent().get()
                val title =
                    if (isContentHidden) {
                        context.getString(R.string.download_error_notification_title)
                    } else {
                        context.getString(
                            R.string.download_notification_title,
                            failed.target.work.title,
                            failed.target.chapter.title,
                        )
                    }

                val genericText = context.getString(R.string.download_error_notification_generic)
                val error = failed.error?.takeIf { error -> error.isNotBlank() && !isContentHidden }
                val text = error?.let(context::downloadErrorText) ?: genericText
                val notification =
                    NotificationCompat
                        .Builder(context, DOWNLOAD_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                        .setContentTitle(title)
                        .setContentText(text)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                        .setContentIntent(openAppIntent())
                        .setCategory(NotificationCompat.CATEGORY_ERROR)
                        .setAutoCancel(true)
                        .setOnlyAlertOnce(true)
                        .build()

                notify(manager = manager, id = ERROR_NOTIFICATION_ID, notification = notification)
            }
        }
    }

    override fun warnMassDownload() {
        val manager = NotificationManagerCompat.from(context)

        if (!isAllowed(manager)) return

        createDownloadChannel(context)

        val text = context.getString(R.string.download_queue_size_warning)
        val notification =
            NotificationCompat
                .Builder(context, DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(context.getString(R.string.download_warning_title))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openAppIntent())
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()

        notify(manager = manager, id = WARNING_NOTIFICATION_ID, notification = notification)
    }

    override fun dismissProgress() {
        NotificationManagerCompat.from(context).cancel(PROGRESS_NOTIFICATION_ID)
    }

    override fun showPaused() {
        val manager = NotificationManagerCompat.from(context)

        if (!isAllowed(manager)) return

        createDownloadChannel(context)

        val notification =
            NotificationCompat
                .Builder(context, DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(context.getString(R.string.download_paused_title))
                .setContentText(context.getString(R.string.download_paused_text))
                .setContentIntent(openAppIntent())
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .addAction(action(DownloadAction.RESUME, R.string.download_notification_resume))
                .addAction(action(DownloadAction.CANCEL_ALL, R.string.download_notification_cancel_all))
                .build()

        notify(manager = manager, id = PAUSED_NOTIFICATION_ID, notification = notification)
    }

    override fun dismissPaused() {
        NotificationManagerCompat.from(context).cancel(PAUSED_NOTIFICATION_ID)
    }

    private fun action(
        action: DownloadAction,
        label: Int,
    ): NotificationCompat.Action {
        val intent = Intent(context, DownloadActionReceiver::class.java).setAction(action.intentAction)
        val pending =
            PendingIntent
                .getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        return NotificationCompat.Action(0, context.getString(label), pending)
    }

    private fun notify(
        manager: NotificationManagerCompat,
        id: Int,
        notification: Notification,
    ) {
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // The permission can be revoked between the check and the call.
        }
    }

    private fun isAllowed(manager: NotificationManagerCompat): Boolean {
        val isPermissionGranted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        return isPermissionGranted && manager.areNotificationsEnabled()
    }

    private fun openAppIntent(): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        return PendingIntent
            .getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private companion object {
        const val DOWNLOAD_CHANNEL_ID = "downloads"
        const val PROGRESS_NOTIFICATION_ID = 4100
        const val ERROR_NOTIFICATION_ID = 4101
        const val WARNING_NOTIFICATION_ID = 4102
        const val PAUSED_NOTIFICATION_ID = 4103

        fun createDownloadChannel(context: Context) {
            val channel =
                NotificationChannel(
                    DOWNLOAD_CHANNEL_ID,
                    context.getString(R.string.download_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                )

            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
