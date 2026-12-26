package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.isArrowDown

const val LIBRARY_SORT_SHEET_TAG = "library_sort_sheet"

private val SheetEdge = 16.dp
private val IconSize = 24.dp

/** The sorts the J2K header sheet offers, in its order, with the sorts this app adds at the end. */
internal val LibrarySortOptions =
    listOf(
        LibrarySort.TITLE,
        LibrarySort.LAST_READ,
        LibrarySort.LATEST_CHAPTER,
        LibrarySort.UNREAD,
        LibrarySort.TOTAL_CHAPTERS,
        LibrarySort.DATE_ADDED,
        LibrarySort.DATE_FETCHED,
        LibrarySort.DRAG_AND_DROP,
        LibrarySort.AUTHOR,
        LibrarySort.ARTIST,
        LibrarySort.SOURCE,
        LibrarySort.RANDOM,
    )

/**
 * The J2K `Sort by` sheet a section header opens. It stays open, like J2K's: a pick shows its
 * arrow at once, and picking the current sort again flips its direction.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibrarySortSheet(
    sorting: LibrarySorting,
    isDynamic: Boolean,
    onSortPick: (LibrarySort) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
        )

    TachiModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LibrarySortSheetContent(sorting = sorting, isDynamic = isDynamic, onSortPick = onSortPick)
    }
}

@Composable
internal fun LibrarySortSheetContent(
    sorting: LibrarySorting,
    isDynamic: Boolean,
    onSortPick: (LibrarySort) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = scaled(SheetEdge))
                .testTag(LIBRARY_SORT_SHEET_TAG),
    ) {
        TachiSheetHeader(title = stringResource(R.string.library_sort_by))

        Column(modifier = Modifier.padding(horizontal = scaled(SheetEdge)).selectableGroup()) {
            LibrarySortOptions.forEach { option ->
                SortRow(
                    option = option,
                    isDynamic = isDynamic,
                    selected = sorting.takeIf { current -> current.sort == option },
                    onClick = { onSortPick(option) },
                )
            }
        }
    }
}

@Composable
private fun SortRow(
    option: LibrarySort,
    isDynamic: Boolean,
    selected: LibrarySorting?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isSelected = selected != null
    val contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface
    val background = if (isSelected) colors.secondaryContainer else Color.Transparent
    val direction = selected?.let { sorting -> librarySortDirection(sorting) }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(background)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .semantics { direction?.let { text -> stateDescription = text } }
                .padding(horizontal = scaled(SheetEdge)),
        horizontalArrangement = Arrangement.spacedBy(scaled(SheetEdge)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(option.iconRes(isDynamic)),
            contentDescription = null,
            tint = if (isSelected) contentColor else colors.onSurfaceVariant,
            modifier = Modifier.size(IconSize),
        )
        Text(
            text = stringResource(option.labelRes(isDynamic)),
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
            modifier = Modifier.weight(1f),
        )

        if (selected != null) {
            Icon(
                painter = painterResource(librarySortStateIcon(selected, fallback = R.drawable.ic_check_24dp)),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(IconSize),
            )
        }
    }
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

@Preview
@Composable
private fun LibrarySortSheetPreview() {
    TachiTheme(dynamicColor = false) {
        LibrarySortSheetContent(
            sorting = LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = false),
            isDynamic = false,
            onSortPick = {},
        )
    }
}
