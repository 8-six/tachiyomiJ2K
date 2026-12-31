package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import eu.kanade.tachiyomi.feature.library.R
import java.util.Locale

/** The name a section header shows, with J2K names for the default and unknown groups. */
@Suppress("CyclomaticComplexMethod") // One name per kind of group.
@Composable
internal fun librarySectionTitle(
    key: LibraryGroupKey,
    title: String?,
): String =
    when (key) {
        is LibraryGroupKey.Category -> {
            key.category?.name ?: stringResource(R.string.library_category_default)
        }

        is LibraryGroupKey.Tag -> {
            key.name ?: stringResource(R.string.library_group_no_tags)
        }

        is LibraryGroupKey.Source -> {
            key.name
        }

        is LibraryGroupKey.Publication -> {
            stringResource(publicationStatusName(key.status))
        }

        is LibraryGroupKey.Tracking -> {
            stringResource(trackingStatusName(key.status))
        }

        is LibraryGroupKey.Author -> {
            key.name ?: stringResource(R.string.library_group_unknown_author)
        }

        is LibraryGroupKey.Language -> {
            languageName(key.languageTag)
                ?: stringResource(R.string.library_group_unknown_language)
        }

        is LibraryGroupKey.Kind -> {
            stringResource(key.kind.pluralLabel())
        }

        LibraryGroupKey.All -> {
            title ?: stringResource(R.string.library_category_all)
        }
    }

/** A subcategory with its parent, as J2K's header names it; the selector and the menus use it too. */
@Composable
internal fun librarySectionHeaderTitle(
    key: LibraryGroupKey,
    title: String?,
): String = (key as? LibraryGroupKey.Category)?.category?.displayName ?: librarySectionTitle(key, title)

internal fun publicationStatusName(status: PublicationStatus): Int =
    when (status) {
        PublicationStatus.UNKNOWN -> R.string.library_status_unknown
        PublicationStatus.ONGOING -> R.string.library_status_ongoing
        PublicationStatus.COMPLETED -> R.string.library_status_completed
        PublicationStatus.LICENSED -> R.string.library_status_licensed
        PublicationStatus.PUBLISHING_FINISHED -> R.string.library_status_publishing_finished
        PublicationStatus.CANCELLED -> R.string.library_status_cancelled
        PublicationStatus.ON_HIATUS -> R.string.library_status_on_hiatus
    }

private fun trackingStatusName(status: TrackingStatus?): Int =
    when (status) {
        null -> R.string.library_tracking_not_tracked
        TrackingStatus.READING -> R.string.library_tracking_reading
        TrackingStatus.REREADING -> R.string.library_tracking_rereading
        TrackingStatus.PLANNED -> R.string.library_tracking_planned
        TrackingStatus.ON_HOLD -> R.string.library_tracking_on_hold
        TrackingStatus.COMPLETED -> R.string.library_tracking_completed
        TrackingStatus.DROPPED -> R.string.library_tracking_dropped
    }

/** A language tag as its own name in the app language, for example "en" as "English". */
internal fun languageName(languageTag: String?): String? {
    if (languageTag.isNullOrBlank()) return null

    val locale = Locale.forLanguageTag(languageTag)
    val name = locale.getDisplayName(Locale.getDefault())

    return name.takeIf { it.isNotBlank() && it != languageTag }?.replaceFirstChar { it.titlecase(Locale.getDefault()) }
        ?: languageTag
}
