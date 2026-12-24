package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * Times the chapters of one reading session. As in J2K, a chapter goes into the history when the reader leaves it for
 * another one or pauses, with the time it was on screen. [clock] is in epoch milliseconds.
 */
class ReaderHistorySession(
    private val key: WorkKey,
    private val history: ReaderHistory,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var chapterPath: String? = null
    private var shownSince: Long? = null

    fun onOpened(path: String) {
        // The same chapter loaded again, such as after a change of settings, keeps its time running.
        if (path == chapterPath) return

        save()
        chapterPath = path
        shownSince = clock()
    }

    fun onPaused() {
        save()
    }

    fun onResumed() {
        if (chapterPath != null) shownSince = clock()
    }

    private fun save() {
        val path = chapterPath ?: return
        val now = clock()
        val duration = shownSince?.let { since -> (now - since).coerceAtLeast(0L) } ?: 0L

        shownSince = null
        history.add(key = key, chapterPath = path, readAt = now, durationMillis = duration)
    }
}
