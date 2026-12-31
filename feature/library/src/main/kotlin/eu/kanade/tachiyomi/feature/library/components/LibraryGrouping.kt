package eu.kanade.tachiyomi.feature.library.components

import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R

private val GroupingOrder =
    listOf(
        LibraryGrouping.CATEGORY,
        LibraryGrouping.MEDIA_KIND,
        LibraryGrouping.TAG,
        LibraryGrouping.SOURCE,
        LibraryGrouping.STATUS,
        LibraryGrouping.AUTHOR,
        LibraryGrouping.TRACKING_STATUS,
        LibraryGrouping.LANGUAGE,
        LibraryGrouping.UNGROUPED,
    )

// Ungrouped is only offered next to categories; without them the category grouping already reads as ungrouped.
internal fun libraryGroupingOptions(hasCategories: Boolean): List<LibraryGrouping> =
    GroupingOrder.filter { grouping -> grouping != LibraryGrouping.UNGROUPED || hasCategories }

// Without categories the two groupings show the same single section.
internal fun LibraryGrouping.shownWith(hasCategories: Boolean): LibraryGrouping =
    if (!hasCategories && this == LibraryGrouping.UNGROUPED) LibraryGrouping.CATEGORY else this

internal fun LibraryGrouping.labelRes(hasCategories: Boolean): Int =
    when (this) {
        LibraryGrouping.CATEGORY -> if (hasCategories) R.string.library_categories else R.string.library_group_by_none
        LibraryGrouping.MEDIA_KIND -> R.string.library_group_by_kind
        LibraryGrouping.TAG -> R.string.library_group_by_tag
        LibraryGrouping.SOURCE -> R.string.library_group_by_source
        LibraryGrouping.STATUS -> R.string.library_group_by_status
        LibraryGrouping.TRACKING_STATUS -> R.string.library_group_by_tracking
        LibraryGrouping.AUTHOR -> R.string.library_group_by_author
        LibraryGrouping.LANGUAGE -> R.string.library_group_by_language
        LibraryGrouping.UNGROUPED -> R.string.library_group_by_none
    }

internal fun LibraryGrouping.iconRes(): Int =
    when (this) {
        LibraryGrouping.CATEGORY -> R.drawable.ic_label_outline_24dp
        LibraryGrouping.MEDIA_KIND -> R.drawable.ic_library_books_24dp
        LibraryGrouping.TAG -> R.drawable.ic_style_24dp
        LibraryGrouping.SOURCE -> R.drawable.ic_browse_24dp
        LibraryGrouping.STATUS -> R.drawable.ic_progress_clock_24dp
        LibraryGrouping.TRACKING_STATUS -> R.drawable.ic_sync_24dp
        LibraryGrouping.AUTHOR -> R.drawable.ic_author_24dp
        LibraryGrouping.LANGUAGE -> R.drawable.ic_translate_24dp
        LibraryGrouping.UNGROUPED -> R.drawable.ic_ungroup_24dp
    }
