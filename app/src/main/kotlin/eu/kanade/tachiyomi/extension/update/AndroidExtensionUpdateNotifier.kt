package eu.kanade.tachiyomi.extension.update

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.ui.main.MainActivity

class AndroidExtensionUpdateNotifier(
    private val context: Context,
) : ExtensionUpdateNotifier {
    override fun notify(updates: List<AvailableExtension>): Boolean {
        val manager = NotificationManagerCompat.from(context)

        if (!isAllowed(manager)) {
            return false
        }

        createExtensionUpdateChannel(context)

        val notification =
            NotificationCompat
                .Builder(context, EXTENSION_UPDATE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(context.getString(R.string.extension_update_notification_title))
                .setContentText(context.resources.extensionUpdateSummary(updates))
                .setStyle(NotificationCompat.BigTextStyle().bigText(extensionUpdateNames(updates)))
                .setContentIntent(openAppIntent())
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()

        return try {
            manager.notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            // The permission can be revoked between the check and the call.
            false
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
        // One id, so a newer notification replaces the older one instead of stacking.
        const val NOTIFICATION_ID = 4001
    }
}
