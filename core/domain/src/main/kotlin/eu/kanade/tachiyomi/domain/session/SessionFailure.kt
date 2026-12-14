package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind

sealed interface SessionFailure {
    data class ChapterNotFound(
        val chapterPath: String,
    ) : SessionFailure

    data class DuplicateChapter(
        val chapterPath: String,
    ) : SessionFailure

    data class PositionFormatMismatch(
        val chapterPath: String,
        val expected: MediaKind,
        val actual: MediaKind,
    ) : SessionFailure

    data class NoPreviousChapter(
        val chapterPath: String,
    ) : SessionFailure

    data class NoNextChapter(
        val chapterPath: String,
    ) : SessionFailure

    data class ChapterPathMismatch(
        val expectedPath: String,
        val actualPath: String,
    ) : SessionFailure
}
