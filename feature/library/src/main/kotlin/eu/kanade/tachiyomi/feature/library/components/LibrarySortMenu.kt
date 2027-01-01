package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.isArrowDown
import eu.kanade.tachiyomi.core.ui.R as UiR

const val LIBRARY_SORT_MENU_TAG = "library_sort_menu"

// Room for the longest sort of both pages, so the menu does not move when the other opens.
private val MenuWidth = 248.dp

// Both pages have as many lines, so the menu stays in its place when the other opens.
private val MainSorts =
    listOf(
        LibrarySort.TITLE,
        LibrarySort.LAST_READ,
        LibrarySort.LATEST_CHAPTER,
        LibrarySort.UNREAD,
        LibrarySort.TOTAL_CHAPTERS,
        LibrarySort.DATE_ADDED,
    )

private val OtherSorts =
    listOf(
        LibrarySort.DRAG_AND_DROP,
        LibrarySort.DATE_FETCHED,
        LibrarySort.AUTHOR,
        LibrarySort.ARTIST,
        LibrarySort.SOURCE,
        LibrarySort.RANDOM,
    )

/**
 * The sorts of a category, the less used ones under "More". It stays open: a pick shows its arrow at once, and
 * picking the same sort again turns it around.
 */
@Composable
internal fun LibrarySortMenu(
    sorting: LibrarySorting,
    isDynamic: Boolean,
    onSortPick: (LibrarySort) -> Unit,
    onDismiss: () -> Unit,
) {
    var isOnOthers by remember { mutableStateOf(sorting.sort in OtherSorts) }
    val row = @Composable { option: LibrarySort ->
        SortItem(
            option = option,
            isDynamic = isDynamic,
            selected = sorting.takeIf { current -> current.sort == option },
            onClick = { onSortPick(option) },
        )
    }

    TachiDropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = scaled(MenuWidth)).testTag(LIBRARY_SORT_MENU_TAG),
    ) {
        TachiMenuPages(page = isOnOthers) { isShowingOthers ->
            if (isShowingOthers) {
                TachiMenuTitle(title = stringResource(UiR.string.ui_more), onBack = { isOnOthers = false })
                OtherSorts.forEach { option -> row(option) }
            } else {
                MainSorts.forEach { option -> row(option) }
                TachiMenuDivider()
                LibraryMenuPageItem(
                    label = stringResource(UiR.string.ui_more),
                    icon = R.drawable.ic_sort_24dp,
                    onClick = { isOnOthers = true },
                )
            }
        }
    }
}

@Composable
private fun SortItem(
    option: LibrarySort,
    isDynamic: Boolean,
    selected: LibrarySorting?,
    onClick: () -> Unit,
) {
    val direction = selected?.let { sorting -> librarySortDirection(sorting) }

    LibraryMenuItem(
        label = stringResource(option.labelRes(isDynamic)),
        icon = option.iconRes(isDynamic),
        onClick = onClick,
        isSelected = selected != null,
        modifier = if (direction == null) Modifier else Modifier.semantics { stateDescription = direction },
        trailingIcon =
            selected?.let { sorting ->
                {
                    Icon(
                        painter = painterResource(librarySortStateIcon(sorting, fallback = R.drawable.ic_check_24dp)),
                        contentDescription = null,
                    )
                }
            },
    )
}

/** The spoken direction of [sorting], or null for drag and drop, which has none. */
@Composable
@ReadOnlyComposable
internal fun librarySortDirection(sorting: LibrarySorting): String? =
    if (sorting.sort == LibrarySort.DRAG_AND_DROP) {
        null
    } else {
        stringResource(if (sorting.isAscending) R.string.library_sort_ascending else R.string.library_sort_descending)
    }

/** The J2K direction arrow of [sorting]; drag and drop has none and shows [fallback]. */
internal fun librarySortStateIcon(
    sorting: LibrarySorting,
    fallback: Int,
): Int =
    when {
        sorting.sort == LibrarySort.DRAG_AND_DROP -> fallback
        sorting.isArrowDown -> R.drawable.ic_arrow_downward_24dp
        else -> R.drawable.ic_arrow_upward_24dp
    }

internal fun LibrarySort.labelRes(isDynamic: Boolean): Int =
    when (this) {
        LibrarySort.TITLE -> {
            R.string.library_sort_title
        }

        LibrarySort.LAST_READ -> {
            R.string.library_sort_last_read
        }

        LibrarySort.LATEST_CHAPTER -> {
            R.string.library_sort_latest_chapter
        }

        LibrarySort.UNREAD -> {
            R.string.library_sort_unread
        }

        LibrarySort.TOTAL_CHAPTERS -> {
            R.string.library_sort_total_chapters
        }

        LibrarySort.DATE_ADDED -> {
            R.string.library_sort_date_added
        }

        LibrarySort.DATE_FETCHED -> {
            R.string.library_sort_date_fetched
        }

        LibrarySort.DRAG_AND_DROP -> {
            if (isDynamic) R.string.library_sort_category else R.string.library_sort_drag_and_drop
        }

        LibrarySort.RANDOM -> {
            R.string.library_sort_random
        }

        LibrarySort.AUTHOR -> {
            R.string.library_sort_author
        }

        LibrarySort.ARTIST -> {
            R.string.library_sort_artist
        }

        LibrarySort.SOURCE -> {
            R.string.library_sort_source
        }
    }

private fun LibrarySort.iconRes(isDynamic: Boolean): Int =
    when (this) {
        LibrarySort.TITLE -> {
            R.drawable.ic_sort_by_alpha_24dp
        }

        LibrarySort.LAST_READ -> {
            R.drawable.ic_recent_read_outline_24dp
        }

        LibrarySort.LATEST_CHAPTER -> {
            R.drawable.ic_new_releases_outline_24dp
        }

        LibrarySort.UNREAD -> {
            R.drawable.ic_eye_off_outline_24dp
        }

        LibrarySort.TOTAL_CHAPTERS -> {
            R.drawable.ic_sort_by_numeric_24dp
        }

        LibrarySort.DATE_ADDED -> {
            R.drawable.ic_heart_outline_24dp
        }

        LibrarySort.DATE_FETCHED -> {
            R.drawable.ic_calendar_text_outline_24dp
        }

        LibrarySort.DRAG_AND_DROP -> {
            if (isDynamic) R.drawable.ic_label_outline_24dp else R.drawable.ic_swap_vert_24dp
        }

        LibrarySort.RANDOM -> {
            R.drawable.ic_shuffle_24dp
        }

        LibrarySort.AUTHOR -> {
            R.drawable.ic_author_24dp
        }

        LibrarySort.ARTIST -> {
            R.drawable.ic_brush_24dp
        }

        LibrarySort.SOURCE -> {
            R.drawable.ic_browse_24dp
        }
    }
