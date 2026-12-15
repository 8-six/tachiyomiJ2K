package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource

@ReadOnlyComposable
@Composable
fun readerErrorMessage(error: ReaderError): String =
    stringResource(
        when (error) {
            ReaderError.ENTRY_MISSING -> R.string.reader_error_entry_missing
            ReaderError.CHAPTER_MISSING -> R.string.reader_error_chapter_missing
            ReaderError.SESSION_FAILED -> R.string.reader_error_session_failed
            ReaderError.SOURCE_MISSING -> R.string.reader_error_source_missing
            ReaderError.UNSUPPORTED_SOURCE -> R.string.reader_error_unsupported_source
            ReaderError.CONTENT_FILE_MISSING -> R.string.reader_error_content_file_missing
            ReaderError.CONTENT_PAGE_MISSING -> R.string.reader_error_content_page_missing
            ReaderError.CONTENT_UNREADABLE -> R.string.reader_error_content_unreadable
            ReaderError.CONTENT_EMPTY -> R.string.reader_error_content_empty
            ReaderError.CONTENT_NETWORK -> R.string.reader_error_content_network
            ReaderError.CONTENT_TOO_LARGE -> R.string.reader_error_content_too_large
        },
    )
