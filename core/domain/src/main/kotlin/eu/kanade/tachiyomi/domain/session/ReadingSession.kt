package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind

data class ReadingSession(
    val kind: MediaKind,
    val orderedChapters: List<Chapter>,
    val currentChapterPath: String,
    val isReadSkipped: Boolean = false,
) {
    val currentChapter: Chapter
        get() =
            checkNotNull(orderedChapters.firstOrNull { chapter -> chapter.path == currentChapterPath }) {
                "current chapter $currentChapterPath is not in the chapter list"
            }

    val visibleChapters: List<Chapter>
        get() =
            if (isReadSkipped) {
                orderedChapters.filter { chapter ->
                    !chapter.isRead || chapter.path == currentChapterPath
                }
            } else {
                orderedChapters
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
