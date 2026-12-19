package eu.kanade.tachiyomi.data.library.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import eu.kanade.tachiyomi.App

/** The Cancel action of the progress notification. The system creates receivers, so this one reads the graph. */
class LibraryUpdateCancelReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        (context.applicationContext as App).graph.libraryUpdateScheduler.stop()
    }
}
