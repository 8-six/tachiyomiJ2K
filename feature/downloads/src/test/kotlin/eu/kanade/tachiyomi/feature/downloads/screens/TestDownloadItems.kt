package eu.kanade.tachiyomi.feature.downloads.screens

import eu.kanade.tachiyomi.feature.downloads.state.DownloadItem
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemKey
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemStatus

@Suppress("LongParameterList") // Test factory with defaults for every field of a queue row.
internal fun chapter(
    number: String,
    status: DownloadItemStatus,
    workPath: String = "/one-piece",
    workTitle: String = "One Piece",
    downloaded: Int = 0,
    total: Int = 0,
    error: String? = null,
    sourceId: Long = 1L,
    sourceName: String = "MangaDex",
): DownloadItem =
    DownloadItem(
        key = DownloadItemKey(sourceId = sourceId, workPath = workPath, chapterPath = "/$number"),
        workTitle = workTitle,
        sourceName = sourceName,
        chapterTitle = "Chapter $number",
        status = status,
        downloadedPages = downloaded,
        totalPages = total,
        error = error,
    )
