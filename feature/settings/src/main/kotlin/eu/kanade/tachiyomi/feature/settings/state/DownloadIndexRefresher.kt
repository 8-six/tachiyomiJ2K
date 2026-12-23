package eu.kanade.tachiyomi.feature.settings.state

/** J2K's "Refresh the download cache": finds the downloads again after files changed outside the app. */
fun interface DownloadIndexRefresher {
    /** How many downloaded chapters were found, or null when the download folder cannot be read. */
    suspend fun refresh(): Int?
}
