package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.domain.session.SessionFailure

enum class ReaderError {
    ENTRY_MISSING,
    CHAPTER_MISSING,
    SESSION_FAILED,
    UNSUPPORTED_SOURCE,
    CONTENT_FILE_MISSING,
    CONTENT_UNREADABLE,
    CONTENT_EMPTY,
}

fun ChapterContentFailure.toReaderError(): ReaderError =
    when (this) {
        ChapterContentFailure.UNSUPPORTED_SOURCE -> ReaderError.UNSUPPORTED_SOURCE
        ChapterContentFailure.FILE_NOT_FOUND -> ReaderError.CONTENT_FILE_MISSING
        ChapterContentFailure.UNREADABLE -> ReaderError.CONTENT_UNREADABLE
        ChapterContentFailure.EMPTY -> ReaderError.CONTENT_EMPTY
    }

fun SessionFailure.toReaderError(): ReaderError =
    when (this) {
        is SessionFailure.ChapterNotFound -> ReaderError.CHAPTER_MISSING

        is SessionFailure.DuplicateChapter,
        is SessionFailure.PositionFormatMismatch,
        is SessionFailure.NoPreviousChapter,
        is SessionFailure.NoNextChapter,
        is SessionFailure.ChapterPathMismatch,
        -> ReaderError.SESSION_FAILED
    }
