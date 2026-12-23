package eu.kanade.tachiyomi.data.backup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import eu.kanade.tachiyomi.App

/** The Stop action of the restore notification. The system creates receivers, so this one reads the graph. */
class RestoreStopReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        (context.applicationContext as App).graph.backupRunner.stopRestore()
    }
}
