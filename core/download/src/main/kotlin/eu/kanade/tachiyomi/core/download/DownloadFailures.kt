package eu.kanade.tachiyomi.core.download

/** The failures the downloader itself finds, as [DownloadOutcome.Failed] gives them, for the app to say in words. */
object DownloadFailures {
    const val NO_PAGES = "No pages to download"
    const val NO_SPACE = "Not enough free space to download"
    const val NO_FOLDER = "The download folder cannot be reached"
}
