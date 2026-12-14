package eu.kanade.tachiyomi.domain.session

fun <T> loadPreferredChapterContent(
    chapterPath: String,
    isDownloaded: Boolean,
    isOnline: Boolean,
    readDownloaded: () -> ChapterLoadResult<T>,
    readNetwork: () -> ChapterLoadResult<T>,
): ChapterLoadResult<T> =
    when (
        val source =
            selectChapterSource(
                chapterPath = chapterPath,
                isDownloaded = isDownloaded,
                isOnline = isOnline,
            )
    ) {
        is ChapterSourceDecision.Selected -> {
            when (source.origin) {
                ContentOrigin.DOWNLOADED -> readDownloaded()
                ContentOrigin.NETWORK -> readNetwork()
            }
        }

        is ChapterSourceDecision.Failed -> {
            ChapterLoadResult.Failed(failure = source.failure)
        }
    }
