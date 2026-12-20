package eu.kanade.tachiyomi.feature.settings.state

/** J2K's Clean up downloaded chapters action; only entries in the download index are removed. */
fun interface DownloadedChaptersCleaner {
    /**
     * Removes indexed chapters that no longer match, and optionally the read ones and the non-favorite works.
     * Returns the number of folders removed.
     */
    suspend fun clean(
        removeRead: Boolean,
        removeNonFavorite: Boolean,
    ): Int
}
