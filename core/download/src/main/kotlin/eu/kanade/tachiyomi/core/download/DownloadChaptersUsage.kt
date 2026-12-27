package eu.kanade.tachiyomi.core.download

/** How many of a work's chapters are on disk, and the room they take. */
data class DownloadChaptersUsage(
    val count: Int,
    val bytes: Long,
)
