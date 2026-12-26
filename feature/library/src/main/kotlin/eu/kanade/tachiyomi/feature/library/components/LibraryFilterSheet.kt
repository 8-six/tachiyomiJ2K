package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterGroup
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterItem
import eu.kanade.tachiyomi.feature.library.state.LibraryTracker
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.NO_FILTER_CHOICE

const val LIBRARY_FILTER_SHEET_TAG = "library_filter_sheet"

private val SheetEdge = 16.dp
private val ChoiceGap = 8.dp

/**
 * What the J2K filter sheet shows: the filter groups, and whether every section is expanded so its
 * expand or collapse button reads right. [areAllExpanded] is null when there is one section, as J2K
 * hides the button then.
 */
@Immutable
internal data class LibraryFilterSheetState(
    val filter: LibraryFilter,
    val areAllExpanded: Boolean?,
    val trackers: List<LibraryTracker> = emptyList(),
    val seriesTypes: List<SeriesType> = listOf(SeriesType.MANGA),
    val filterOrder: List<LibraryFilterItem> = LibraryFilterItem.DEFAULT_ORDER,
)

/**
 * The groups on offer, in the saved order. As J2K does, Tracked needs a logged-in tracker and the series type needs a
 * library with more than manga; a group that is filtering stays, so it can be turned off.
 */
internal val LibraryFilterSheetState.shownItems: List<LibraryFilterItem>
    get() =
        filterOrder.filter { item ->
            when (item) {
                LibraryFilterItem.TRACKED -> {
                    trackers.isNotEmpty() || isFiltering(item)
                }

                LibraryFilterItem.SERIES_TYPE -> {
                    seriesTypes.size > 1 || isFiltering(item)
                }

                LibraryFilterItem.UNREAD_PROGRESS,
                LibraryFilterItem.UNREAD,
                LibraryFilterItem.DOWNLOADED,
                LibraryFilterItem.COMPLETED,
                LibraryFilterItem.BOOKMARKED,
                -> {
                    true
                }
            }
        }

internal fun LibraryFilterSheetState.isFiltering(item: LibraryFilterItem): Boolean {
    val group = item.group

    return if (group == null) filter.seriesType != null else group.choiceIn(filter) != NO_FILTER_CHOICE
}

/** The J2K library filter sheet, opened from the filter button beside the search card. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryFilterSheet(
    state: LibraryFilterSheetState,
    onFilterChange: (LibraryFilter) -> Unit,
    actions: LibraryFilterSheetActions,
    onDismiss: () -> Unit,
) {
    TachiModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
            ),
    ) {
        LibraryFilterSheetContent(state = state, onFilterChange = onFilterChange, actions = actions)
    }
}

@Composable
internal fun LibraryFilterSheetContent(
    state: LibraryFilterSheetState,
    onFilterChange: (LibraryFilter) -> Unit,
    actions: LibraryFilterSheetActions,
    modifier: Modifier = Modifier,
) {
    val filter = state.filter

    Column(
        modifier = modifier.fillMaxWidth().padding(bottom = scaled(SheetEdge)).testTag(LIBRARY_FILTER_SHEET_TAG),
        verticalArrangement = Arrangement.spacedBy(scaled(ChoiceGap)),
    ) {
        FlowRow(
            modifier = Modifier.padding(horizontal = scaled(SheetEdge)),
            horizontalArrangement = Arrangement.spacedBy(scaled(ChoiceGap)),
        ) {
            state.shownItems.forEach { item ->
                val group = item.group

                if (group == null) {
                    state.seriesTypes.forEach { type ->
                        SeriesTypeChip(type = type, filter = filter, onFilterChange = onFilterChange)
                    }
                } else {
                    LibraryFilterChoice(
                        labels = group.labels(),
                        choice = group.choiceIn(filter),
                        onChoice = { choice -> onFilterChange(group.pick(filter, choice)) },
                    )
                }
            }
        }

        // J2K's second row: group by, expand or collapse, display options, then clear once filtering.
        FlowRow(
            modifier = Modifier.padding(horizontal = scaled(SheetEdge)),
            horizontalArrangement = Arrangement.spacedBy(scaled(ChoiceGap)),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SheetActionButton(
                icon = painterResource(R.drawable.ic_label_outline_24dp),
                label = stringResource(R.string.library_group_by),
                onClick = actions.onGroupByClick,
            )

            state.areAllExpanded?.let { areAllExpanded ->
                ExpandAllButton(areAllExpanded = areAllExpanded, onClick = actions.onExpandAll)
            }

            SheetActionButton(
                icon = painterResource(R.drawable.ic_drag_handle_24dp),
                label = stringResource(R.string.library_reorder_filters),
                onClick = actions.onReorderFiltersClick,
            )

            SheetActionButton(
                icon = painterResource(R.drawable.ic_tune_24dp),
                label = stringResource(R.string.library_display_options),
                onClick = actions.onDisplayOptionsClick,
            )

            if (filter.isActive) {
                TachiTextButton(onClick = { onFilterChange(LibraryFilter()) }) {
                    Text(stringResource(R.string.library_clear_filters))
                }
            }
        }
    }
}

@Composable
private fun ExpandAllButton(
    areAllExpanded: Boolean,
    onClick: (Boolean) -> Unit,
) {
    // J2K offers to expand while any section is folded, and to collapse once every one is open.
    SheetActionButton(
        icon =
            rememberVectorPainter(
                if (areAllExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            ),
        label = stringResource(if (areAllExpanded) R.string.library_collapse_all else R.string.library_expand_all),
        onClick = { onClick(!areAllExpanded) },
    )
}

// J2K sheet actions are icon text buttons in the on-surface color, not the primary one.
@Composable
private fun SheetActionButton(
    icon: Painter,
    label: String,
    onClick: () -> Unit,
) {
    TachiTextButton(
        onClick = onClick,
        contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.padding(end = ButtonDefaults.IconSpacing).size(ButtonDefaults.IconSize),
        )
        Text(label)
    }
}

/**
 * The filter button beside the search card; it takes the primary color while a filter is on, and a
 * long press clears the filters, as J2K's filter button does.
 */
@Composable
internal fun LibraryFilterButton(
    isActive: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val label = stringResource(R.string.library_filter)
    val clearLabel = stringResource(R.string.library_clear_filters)

    TachiTooltip(label = label, isEnabled = onLongClick == null) {
        Box(
            modifier =
                Modifier
                    .size(TachiTokens.TouchTarget)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = clearLabel.takeIf { onLongClick != null },
                        role = Role.Button,
                        onClickLabel = label,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_filter_list_24dp),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}

// J2K hides the expand and collapse button when there is a single section to fold.
internal fun LibraryUiState.filterSheetState(): LibraryFilterSheetState =
    LibraryFilterSheetState(
        filter = filter,
        areAllExpanded = sections.takeIf { it.size > 1 }?.none { section -> section.isCollapsed },
        trackers = trackers,
        seriesTypes = filterOptions.seriesTypes,
        filterOrder = filterOrder,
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

@Preview
@Composable
private fun LibraryFilterSheetPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryFilterSheetContent(
            state =
                LibraryFilterSheetState(
                    filter = LibraryFilter(unread = UnreadFilter.INCLUDE, downloaded = FilterState.EXCLUDE),
                    areAllExpanded = true,
                ),
            onFilterChange = {},
            actions = LibraryFilterSheetActions(),
        )
    }
}
