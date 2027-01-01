package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind

fun openReadingSession(
    kind: MediaKind,
    chapters: List<Chapter>,
    currentChapterPath: String,
    isReadSkipped: Boolean = false,
    isDuplicateSkipped: Boolean = false,
): ReadingSessionResult {
    val ordered = orderedChapters(chapters = chapters)
    val duplicate =
        chapters
            .groupBy { chapter -> chapter.path }
            .entries
            .firstOrNull { (_, entries) -> entries.size > 1 }
            ?.key
    val mismatched = ordered.firstOrNull { chapter -> mediaKindOf(position = chapter.position) != kind }
    val hasSelectedChapter = ordered.any { chapter -> chapter.path == currentChapterPath }

    return when {
        duplicate != null -> {
            ReadingSessionResult.Failed(SessionFailure.DuplicateChapter(chapterPath = duplicate))
        }

        !hasSelectedChapter -> {
            ReadingSessionResult.Failed(SessionFailure.ChapterNotFound(chapterPath = currentChapterPath))
        }

        mismatched != null -> {
            ReadingSessionResult.Failed(
                SessionFailure.PositionFormatMismatch(
                    chapterPath = mismatched.path,
                    expected = kind,
                    actual = mediaKindOf(position = mismatched.position),
                ),
            )
        }

        else -> {
            ReadingSessionResult.Ready(
                ReadingSession(
                    kind = kind,
                    orderedChapters = ordered,
                    currentChapterPath = currentChapterPath,
                    isReadSkipped = isReadSkipped,
                    isDuplicateSkipped = isDuplicateSkipped,
                ),
            )
        }
    }
}

fun ReadingSession.movedTo(chapterPath: String): ReadingSessionResult =
    if (orderedChapters.any { chapter -> chapter.path == chapterPath }) {
        ReadingSessionResult.Ready(copy(currentChapterPath = chapterPath))
    } else {
        ReadingSessionResult.Failed(SessionFailure.ChapterNotFound(chapterPath = chapterPath))
    }

fun ReadingSession.withReadSkipped(isReadSkipped: Boolean): ReadingSession = copy(isReadSkipped = isReadSkipped)

fun ReadingSession.movedToNext(): ReadingSessionResult =
    nextChapter?.let { chapter -> ReadingSessionResult.Ready(copy(currentChapterPath = chapter.path)) }
        ?: ReadingSessionResult.Failed(SessionFailure.NoNextChapter(chapterPath = currentChapterPath))

fun ReadingSession.movedToPrevious(): ReadingSessionResult =
    previousChapter?.let { chapter -> ReadingSessionResult.Ready(copy(currentChapterPath = chapter.path)) }
        ?: ReadingSessionResult.Failed(SessionFailure.NoPreviousChapter(chapterPath = currentChapterPath))

fun ReadingSession.withSavedProgress(progress: ProgressSnapshot): ReadingSession =
    copy(
        orderedChapters =
            orderedChapters.map { chapter ->
                if (chapter.path == progress.chapterPath) {
                    chapter.copy(position = progress.position, isRead = progress.isRead)
                } else {
                    chapter
                }
            },
    )

fun ReadingSession.withBookmark(
    chapterPath: String,
    isBookmarked: Boolean,
    color: Int,
): ReadingSession =
    copy(
        orderedChapters =
            orderedChapters.map { chapter ->
                if (chapter.path == chapterPath) {
                    chapter.copy(isBookmarked = isBookmarked, bookmarkColor = color)
                } else {
                    chapter
                }
            },
    )
