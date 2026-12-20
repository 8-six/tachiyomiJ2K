package eu.kanade.tachiyomi.feature.downloads.state

internal const val MANGADEX = 1L
internal const val BATO = 2L

@Suppress("LongParameterList") // Test factory with defaults for every field of a queue row.
internal fun item(
    chapter: String,
    status: DownloadItemStatus = DownloadItemStatus.QUEUED,
    work: String = "/one-piece",
    workTitle: String = "One Piece",
    sourceId: Long = MANGADEX,
    sourceOrder: Long = 0L,
    dateUpload: Long = 0L,
    chapterNumber: Double? = null,
): DownloadItem =
    DownloadItem(
        key = DownloadItemKey(sourceId = sourceId, workPath = work, chapterPath = "/$chapter"),
        workTitle = workTitle,
        sourceName = if (sourceId == MANGADEX) "MangaDex" else "Bato.to",
        chapterTitle = "Chapter $chapter",
        status = status,
        sourceOrder = sourceOrder,
        dateUpload = dateUpload,
        chapterNumber = chapterNumber,
    )

internal fun naruto(
    chapter: String,
    status: DownloadItemStatus = DownloadItemStatus.QUEUED,
    sourceOrder: Long = 0L,
    dateUpload: Long = 0L,
    chapterNumber: Double? = null,
): DownloadItem =
    item(
        chapter = chapter,
        status = status,
        work = "/naruto",
        workTitle = "Naruto",
        sourceId = BATO,
        sourceOrder = sourceOrder,
        dateUpload = dateUpload,
        chapterNumber = chapterNumber,
    )
