package eu.kanade.tachiyomi.data.library.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.ui.main.EXTRA_ENTRY_PATH
import eu.kanade.tachiyomi.ui.main.EXTRA_SOURCE_ID
import kotlinx.coroutines.launch

internal const val EXTRA_CHAPTER_PATHS = "chapterPaths"

/** The "Mark as read" button of a new chapter notification. */
class NewChaptersReadReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val path = intent.getStringExtra(EXTRA_ENTRY_PATH) ?: return
        val paths = intent.getStringArrayExtra(EXTRA_CHAPTER_PATHS) ?: return
        val key = WorkKey(sourceId = intent.getLongExtra(EXTRA_SOURCE_ID, 0L), path = path)
        val graph = (context.applicationContext as App).graph
        val result = goAsync()

        context.dismissNewChapters(key)
        graph.applicationScope.launch {
            try {
                graph.newChaptersRead.markRead(key = key, paths = paths.toList())
            } finally {
                result?.finish()
            }
        }
    }
}
