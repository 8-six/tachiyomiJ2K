package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.domain.session.SessionFailure

enum class ReaderError {
    ENTRY_MISSING,
    CHAPTER_MISSING,
    SESSION_FAILED,
    SOURCE_MISSING,
    UNSUPPORTED_SOURCE,
    CONTENT_FILE_MISSING,
    CONTENT_PAGE_MISSING,
    CONTENT_UNREADABLE,
    CONTENT_EMPTY,
    CONTENT_NETWORK,
    CONTENT_TOO_LARGE,
    CONTENT_SOURCE_ERROR,
    CONTENT_RATE_LIMITED,
    CONTENT_TIMEOUT,
    CONTENT_CLOUDFLARE,
    CONTENT_LOGIN_REQUIRED,
    ;

    /** The page itself can fix this one or show what is wrong, so the error screen offers it in the WebView. */
    val isWebViewFixable: Boolean
        get() = this == CONTENT_CLOUDFLARE || this == CONTENT_LOGIN_REQUIRED || this == CONTENT_SOURCE_ERROR
}

fun ChapterContentFailure.toReaderError(): ReaderError =
    when (this) {
        ChapterContentFailure.SOURCE_MISSING -> ReaderError.SOURCE_MISSING
        ChapterContentFailure.UNSUPPORTED_SOURCE -> ReaderError.UNSUPPORTED_SOURCE
        ChapterContentFailure.FILE_NOT_FOUND -> ReaderError.CONTENT_FILE_MISSING
        ChapterContentFailure.PAGE_MISSING -> ReaderError.CONTENT_PAGE_MISSING
        ChapterContentFailure.UNREADABLE -> ReaderError.CONTENT_UNREADABLE
        ChapterContentFailure.EMPTY -> ReaderError.CONTENT_EMPTY
        ChapterContentFailure.NETWORK -> ReaderError.CONTENT_NETWORK
        ChapterContentFailure.TOO_LARGE -> ReaderError.CONTENT_TOO_LARGE
        ChapterContentFailure.SOURCE_ERROR -> ReaderError.CONTENT_SOURCE_ERROR
        ChapterContentFailure.RATE_LIMITED -> ReaderError.CONTENT_RATE_LIMITED
        ChapterContentFailure.TIMEOUT -> ReaderError.CONTENT_TIMEOUT
        ChapterContentFailure.CLOUDFLARE -> ReaderError.CONTENT_CLOUDFLARE
        ChapterContentFailure.LOGIN_REQUIRED -> ReaderError.CONTENT_LOGIN_REQUIRED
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
