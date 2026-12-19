package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind

data class ReadingSession(
    val kind: MediaKind,
    val orderedChapters: List<Chapter>,
    val currentChapterPath: String,
    val isReadSkipped: Boolean = false,
    val isDuplicateSkipped: Boolean = false,
) {
    val currentChapter: Chapter
        get() =
            checkNotNull(orderedChapters.firstOrNull { chapter -> chapter.path == currentChapterPath }) {
                "current chapter $currentChapterPath is not in the chapter list"
            }

    val visibleChapters: List<Chapter>
        get() {
            val number = currentChapter.chapterNumber?.takeIf { it >= 0.0 }

            return orderedChapters.filter { chapter ->
                val isCurrent = chapter.path == currentChapterPath
                val isSkippedAsRead = isReadSkipped && chapter.isRead
                // J2K's `skip_dupe`: another release of the chapter being read is not a chapter to move to.
                val isSkippedAsDuplicate = isDuplicateSkipped && number != null && chapter.chapterNumber == number

                isCurrent || !(isSkippedAsRead || isSkippedAsDuplicate)
            }
        }

    val previousChapter: Chapter?
        get() {
            val visible = visibleChapters
            val index = visible.indexOfFirst { chapter -> chapter.path == currentChapterPath }

            return visible.getOrNull(index - 1)
        }

    val nextChapter: Chapter?
        get() {
            val visible = visibleChapters
            val index = visible.indexOfFirst { chapter -> chapter.path == currentChapterPath }

            return visible.getOrNull(index + 1)
        }
}
