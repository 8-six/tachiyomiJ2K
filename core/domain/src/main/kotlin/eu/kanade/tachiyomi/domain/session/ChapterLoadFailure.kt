package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind

sealed interface ChapterLoadFailure {
    data class NoSourceAvailable(
        val chapterPath: String,
    ) : ChapterLoadFailure

    data class CorruptedContent(
        val chapterPath: String,
        val reason: String,
    ) : ChapterLoadFailure

    data class EmptyContent(
        val chapterPath: String,
    ) : ChapterLoadFailure

    data class NetworkFailure(
        val chapterPath: String,
        val reason: String,
    ) : ChapterLoadFailure

    data class FormatMismatch(
        val chapterPath: String,
        val expected: MediaKind,
        val actual: MediaKind,
    ) : ChapterLoadFailure
}
