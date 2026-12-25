package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ReadingSession

/** The transition from this session's chapter to the one on [side], with J2K's marks for what is [downloaded]. */
fun ReadingSession.transition(
    side: TransitionSide,
    downloaded: Set<String>,
): ChapterTransition {
    val target = if (side == TransitionSide.NEXT) nextChapter else previousChapter
    val missing =
        when {
            target == null -> 0
            side == TransitionSide.NEXT -> missingChapterCount(higher = target, lower = currentChapter)
            else -> missingChapterCount(higher = currentChapter, lower = target)
        }

    return ChapterTransition(
        side = side,
        fromTitle = currentChapter.title,
        toTitle = target?.title,
        missingChapters = missing,
        isTargetDownloaded = differingDownload(target = target, downloaded = downloaded),
    )
}

/** Which of the open chapter and its two neighbours are saved, for the transition's marks. */
suspend fun ReaderDownloads.downloadedAround(
    key: WorkKey,
    session: ReadingSession,
): Set<String> {
    val chapters = listOfNotNull(session.currentChapter, session.previousChapter, session.nextChapter)

    return downloadedChapters(key = key, chapterPaths = chapters.mapTo(mutableSetOf()) { chapter -> chapter.path })
}

// J2K marks the chapter ahead only when being saved tells it apart from the one being left.
private fun ReadingSession.differingDownload(
    target: Chapter?,
    downloaded: Set<String>,
): Boolean? {
    val isTargetSaved = target != null && target.path in downloaded
    val isCurrentSaved = currentChapter.path in downloaded

    return if (target == null || isTargetSaved == isCurrentSaved) null else isTargetSaved
}
