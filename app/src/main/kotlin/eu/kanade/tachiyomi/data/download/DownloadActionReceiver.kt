package eu.kanade.tachiyomi.data.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.data.notification.launchNotificationAction

/** The buttons of the download notifications. */
class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val action = DownloadAction.entries.firstOrNull { it.intentAction == intent.action } ?: return
        val graph = (context.applicationContext as App).graph
        val result = goAsync()

        graph.applicationScope.launchNotificationAction(result) { graph.downloadCoordinator.run(action) }
    }
}

// The process may have just started for this tap, so the stored queue is read first.
internal suspend fun DownloadCoordinator.run(action: DownloadAction) {
    awaitRestored()

    when (action) {
        DownloadAction.PAUSE -> pause()
        DownloadAction.RESUME -> resume()
        DownloadAction.CANCEL_ALL -> cancelAll()
    }
}
