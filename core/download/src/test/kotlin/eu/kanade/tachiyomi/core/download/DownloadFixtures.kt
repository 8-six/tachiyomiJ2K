package eu.kanade.tachiyomi.core.download

internal const val TEST_SOURCE_ID = 42L

internal fun testSource(
    id: Long = TEST_SOURCE_ID,
    name: String = "MangaDex (EN)",
): DownloadSource = DownloadSource(id = id, name = name)

internal fun testWork(
    source: DownloadSource = testSource(),
    path: String = "/manga/one-piece",
    title: String = "One Piece",
): DownloadWork = DownloadWork(source = source, path = path, title = title)

@Suppress("LongParameterList") // Test factory with defaults for every chapter field.
internal fun testTarget(
    work: DownloadWork = testWork(),
    chapterPath: String = "/chapter/1",
    chapterTitle: String = "Chapter 1",
    scanlator: String? = null,
    sourceOrder: Long = 0L,
    dateUpload: Long = 0L,
    chapterNumber: Double? = null,
): DownloadTarget =
    DownloadTarget(
        work = work,
        chapter =
            DownloadChapter(
                path = chapterPath,
                title = chapterTitle,
                scanlator = scanlator,
                sourceOrder = sourceOrder,
                dateUpload = dateUpload,
                chapterNumber = chapterNumber,
            ),
    )
