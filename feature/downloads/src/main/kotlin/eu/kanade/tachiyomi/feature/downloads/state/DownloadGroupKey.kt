package eu.kanade.tachiyomi.feature.downloads.state

/** The work a queued chapter belongs to. */
data class DownloadGroupKey(
    val sourceId: Long,
    val workPath: String,
)
