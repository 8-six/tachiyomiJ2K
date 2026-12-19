package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource

@ReadOnlyComposable
@Composable
fun readerErrorMessage(error: ReaderError): String = stringResource(readerErrorMessages.getValue(error))

// A table instead of a when keeps one entry per error without growing a branchy function; a test checks it is full.
internal val readerErrorMessages: Map<ReaderError, Int> =
    mapOf(
        ReaderError.ENTRY_MISSING to R.string.reader_error_entry_missing,
        ReaderError.CHAPTER_MISSING to R.string.reader_error_chapter_missing,
        ReaderError.SESSION_FAILED to R.string.reader_error_session_failed,
        ReaderError.SOURCE_MISSING to R.string.reader_error_source_missing,
        ReaderError.UNSUPPORTED_SOURCE to R.string.reader_error_unsupported_source,
        ReaderError.CONTENT_FILE_MISSING to R.string.reader_error_content_file_missing,
        ReaderError.CONTENT_PAGE_MISSING to R.string.reader_error_content_page_missing,
        ReaderError.CONTENT_UNREADABLE to R.string.reader_error_content_unreadable,
        ReaderError.CONTENT_EMPTY to R.string.reader_error_content_empty,
        ReaderError.CONTENT_NETWORK to R.string.reader_error_content_network,
        ReaderError.CONTENT_TOO_LARGE to R.string.reader_error_content_too_large,
        ReaderError.CONTENT_SOURCE_ERROR to R.string.reader_error_content_source_error,
        ReaderError.CONTENT_RATE_LIMITED to R.string.reader_error_content_rate_limited,
        ReaderError.CONTENT_TIMEOUT to R.string.reader_error_content_timeout,
        ReaderError.CONTENT_CLOUDFLARE to R.string.reader_error_content_cloudflare,
        ReaderError.CONTENT_LOGIN_REQUIRED to R.string.reader_error_content_login_required,
    )
