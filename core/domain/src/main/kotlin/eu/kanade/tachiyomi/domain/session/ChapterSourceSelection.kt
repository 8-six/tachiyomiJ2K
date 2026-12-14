package eu.kanade.tachiyomi.domain.session

fun selectChapterSource(
    chapterPath: String,
    isDownloaded: Boolean,
    isOnline: Boolean,
): ChapterSourceDecision =
    when {
        isDownloaded -> {
            ChapterSourceDecision.Selected(origin = ContentOrigin.DOWNLOADED)
        }

        isOnline -> {
            ChapterSourceDecision.Selected(origin = ContentOrigin.NETWORK)
        }

        else -> {
            ChapterSourceDecision.Failed(
                failure = ChapterLoadFailure.NoSourceAvailable(chapterPath = chapterPath),
            )
        }
    }
