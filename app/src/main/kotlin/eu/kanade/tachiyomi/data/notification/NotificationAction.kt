package eu.kanade.tachiyomi.data.notification

import android.content.BroadcastReceiver.PendingResult
import android.database.SQLException
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Runs what a notification's button does, and tells the system when it ends. A database that fails, such as on a full
 * disk, leaves the work undone and must not end the app over a button.
 */
internal fun CoroutineScope.launchNotificationAction(
    result: PendingResult?,
    action: suspend () -> Unit,
) {
    launch {
        try {
            action()
        } catch (error: SQLException) {
            Log.w("NotificationAction", "The notification's action could not be saved", error)
        } finally {
            result?.finish()
        }
    }
}
