package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterGroup

/** The name of one of the two choices of this group, such as "Downloaded" and "Not downloaded". */
@StringRes
internal fun LibraryFilterGroup.labelRes(choice: Int): Int {
    val (first, second) =
        when (this) {
            LibraryFilterGroup.UNREAD_PROGRESS -> {
                R.string.library_filter_not_started to R.string.library_filter_in_progress
            }

            LibraryFilterGroup.UNREAD -> {
                R.string.library_filter_unread to R.string.library_filter_read
            }

            LibraryFilterGroup.DOWNLOADED -> {
                R.string.library_filter_downloaded to R.string.library_filter_not_downloaded
            }

            LibraryFilterGroup.COMPLETED -> {
                R.string.library_filter_completed to R.string.library_filter_ongoing
            }

            LibraryFilterGroup.BOOKMARKED -> {
                R.string.library_filter_bookmarked to R.string.library_filter_not_bookmarked
            }

            LibraryFilterGroup.TRACKED -> {
                R.string.library_filter_tracked to R.string.library_filter_not_tracked
            }
        }

    return if (choice == 0) first else second
}

@StringRes
internal fun MediaKind.pluralLabel(): Int =
    when (this) {
        MediaKind.MANGA -> R.string.library_kind_manga
        MediaKind.NOVEL -> R.string.library_title_novels
    }

@StringRes
internal fun seriesTypeLabel(type: SeriesType): Int =
    when (type) {
        SeriesType.MANGA -> R.string.library_series_manga
        SeriesType.MANHWA -> R.string.library_series_manhwa
        SeriesType.MANHUA -> R.string.library_series_manhua
        SeriesType.COMIC -> R.string.library_series_comic
        SeriesType.WEBTOON -> R.string.library_series_webtoon
    }
