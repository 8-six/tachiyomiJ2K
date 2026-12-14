package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition

fun zeroPosition(kind: MediaKind): ReadingPosition =
    when (kind) {
        MediaKind.MANGA -> ReadingPosition.Page(index = 0)
        MediaKind.NOVEL -> ReadingPosition.Text(index = 0)
    }

fun mediaKindOf(position: ReadingPosition): MediaKind =
    when (position) {
        is ReadingPosition.Page -> MediaKind.MANGA
        is ReadingPosition.Text -> MediaKind.NOVEL
    }

fun resumePosition(
    chapter: Chapter,
    kind: MediaKind,
    contentLength: Int? = null,
): ResumePositionResult {
    if (contentLength != null) {
        require(contentLength >= 0) { "contentLength must be >= 0, was $contentLength" }
    }

    val actualKind = mediaKindOf(position = chapter.position)

    return when {
        actualKind != kind -> {
            ResumePositionResult.Failed(
                SessionFailure.PositionFormatMismatch(
                    chapterPath = chapter.path,
                    expected = kind,
                    actual = actualKind,
                ),
            )
        }

        chapter.isRead -> {
            ResumePositionResult.Ready(zeroPosition(kind = kind))
        }

        else -> {
            val savedIndex = chapter.position.index.coerceAtLeast(0)
            val clamped = clampPosition(kind = kind, index = savedIndex, contentLength = contentLength)

            ResumePositionResult.Ready(clamped)
        }
    }
}

private fun clampPosition(
    kind: MediaKind,
    index: Long,
    contentLength: Int?,
): ReadingPosition =
    when (kind) {
        MediaKind.MANGA -> {
            val maxIndex = contentLength?.let { length -> (length - 1).coerceAtLeast(0).toLong() }
            val clamped = if (maxIndex == null) index else index.coerceAtMost(maxIndex)

            ReadingPosition.Page(index = clamped)
        }

        MediaKind.NOVEL -> {
            val maxIndex = contentLength?.toLong()
            val clamped = if (maxIndex == null) index else index.coerceAtMost(maxIndex)

            ReadingPosition.Text(index = clamped)
        }
    }
