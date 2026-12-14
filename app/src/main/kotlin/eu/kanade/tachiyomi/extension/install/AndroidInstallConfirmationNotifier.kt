package eu.kanade.tachiyomi.extension.install

import android.Manifest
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
import eu.kanade.tachiyomi.extension.InstallConfirmationNotifier

class AndroidInstallConfirmationNotifier(
    private val context: Context,
) : InstallConfirmationNotifier {
    override fun show(confirmationIntent: Intent) {
        val manager = NotificationManagerCompat.from(context)

        if (!isAllowed(manager)) {
            return
        }

        createChannel()

        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(context.getString(R.string.extension_install_confirmation_title))
                .setContentText(context.getString(R.string.extension_install_confirmation_text))
                .setContentIntent(openConfirmationIntent(confirmationIntent))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()

        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // The permission can be revoked between the check and the call.
        }
    }

    override fun cancel() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun isAllowed(manager: NotificationManagerCompat): Boolean {
        val isPermissionGranted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        return isPermissionGranted && manager.areNotificationsEnabled()
    }

    private fun createChannel() {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.extension_install_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            )

        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun openConfirmationIntent(confirmationIntent: Intent): PendingIntent {
        val intent = confirmationIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private companion object {
        const val CHANNEL_ID = "extension_install_confirmation"
        const val NOTIFICATION_ID = 4002
        const val REQUEST_CODE = 0
    }
}
