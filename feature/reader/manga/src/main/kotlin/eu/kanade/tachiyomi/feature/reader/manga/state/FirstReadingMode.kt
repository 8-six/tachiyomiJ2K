package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.domain.library.ReaderTypeHint
import eu.kanade.tachiyomi.domain.library.readerTypeHint

// J2K's `viewer_flags` of a series the reader never opened, which imports may carry.
private const val NEVER_OPENED = -1

/**
 * The viewer flags a series opens with. J2K picks the long strip or the left to right pager from its tags and source
 * the first time it is read, and keeps the pick. Left to right only replaces a right to left default.
 */
internal fun openingViewerFlags(
    stored: Int,
    chapters: List<Chapter>,
    genres: List<String>,
    sourceName: String?,
    defaultMode: Int,
): Int {
    val flags = if (stored == NEVER_OPENED) 0 else stored
    val isFirstRead = stored == NEVER_OPENED || chapters.none { chapter -> chapter.isStarted }

    if (ReadingMode.fromFlag(flags) != null || !isFirstRead) return flags

    val mode =
        when (readerTypeHint(tags = genres, sourceName = sourceName)) {
            ReaderTypeHint.LONG_STRIP -> {
                ReadingMode.WEBTOON
            }

            ReaderTypeHint.LEFT_TO_RIGHT -> {
                ReadingMode.LEFT_TO_RIGHT.takeIf { defaultMode == ReadingMode.RIGHT_TO_LEFT.flagValue }
            }

            ReaderTypeHint.NONE -> {
                null
            }
        }

    return ReadingMode.withMode(viewerFlags = flags, mode = mode)
}

private val Chapter.isStarted: Boolean
    get() = isRead || position != ReadingPosition.Page(0)
