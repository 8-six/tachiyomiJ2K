package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterGroup

/** The two labels of a J2K filter group, such as `Downloaded` and `Not downloaded`. */
@Immutable
internal data class LibraryFilterLabels(
    val first: String,
    val second: String,
)

@Composable
internal fun LibraryFilterGroup.labels(): LibraryFilterLabels =
    when (this) {
        LibraryFilterGroup.UNREAD_PROGRESS -> {
            filterLabels(first = R.string.library_filter_not_started, second = R.string.library_filter_in_progress)
        }

        LibraryFilterGroup.UNREAD -> {
            filterLabels(first = R.string.library_filter_unread, second = R.string.library_filter_read)
        }

        LibraryFilterGroup.DOWNLOADED -> {
            filterLabels(first = R.string.library_filter_downloaded, second = R.string.library_filter_not_downloaded)
        }

        LibraryFilterGroup.COMPLETED -> {
            filterLabels(first = R.string.library_filter_completed, second = R.string.library_filter_ongoing)
        }

        LibraryFilterGroup.BOOKMARKED -> {
            filterLabels(first = R.string.library_filter_bookmarked, second = R.string.library_filter_not_bookmarked)
        }

        LibraryFilterGroup.TRACKED -> {
            filterLabels(first = R.string.library_filter_tracked, second = R.string.library_filter_not_tracked)
        }
    }

@Composable
private fun filterLabels(
    first: Int,
    second: Int,
): LibraryFilterLabels = LibraryFilterLabels(first = stringResource(first), second = stringResource(second))
