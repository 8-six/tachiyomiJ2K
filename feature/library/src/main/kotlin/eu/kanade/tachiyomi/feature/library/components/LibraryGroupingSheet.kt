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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R
import kotlinx.coroutines.launch

const val LIBRARY_GROUPING_SHEET_TAG = "library_grouping_sheet"

private val SheetEdge = 16.dp
private val IconSize = 24.dp

/**
 * The groupings the J2K sheet offers, in its order. Ungrouped is only offered next to categories;
 * without them the category grouping already reads as ungrouped.
 */
internal fun libraryGroupingOptions(hasCategories: Boolean): List<LibraryGrouping> =
    GroupingOrder.filter { grouping -> grouping != LibraryGrouping.UNGROUPED || hasCategories }

private val GroupingOrder =
    listOf(
        LibraryGrouping.CATEGORY,
        LibraryGrouping.TAG,
        LibraryGrouping.SOURCE,
        LibraryGrouping.STATUS,
        LibraryGrouping.AUTHOR,
        LibraryGrouping.TRACKING_STATUS,
        LibraryGrouping.LANGUAGE,
        LibraryGrouping.UNGROUPED,
    )

/** The J2K `Group library by…` sheet. Picking a grouping applies it and closes the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryGroupingSheet(
    grouping: LibraryGrouping,
    hasCategories: Boolean,
    onGroupingChange: (LibraryGrouping) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()

    TachiModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LibraryGroupingSheetContent(
            grouping = grouping,
            hasCategories = hasCategories,
            onGroupingChange = { picked ->
                onGroupingChange(picked)
                scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
            },
        )
    }
}

@Composable
internal fun LibraryGroupingSheetContent(
    grouping: LibraryGrouping,
    hasCategories: Boolean,
    onGroupingChange: (LibraryGrouping) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = remember(hasCategories) { libraryGroupingOptions(hasCategories) }
    // Without categories the two groupings show the same single section.
    val shown = if (!hasCategories && grouping == LibraryGrouping.UNGROUPED) LibraryGrouping.CATEGORY else grouping

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = scaled(SheetEdge))
                .testTag(LIBRARY_GROUPING_SHEET_TAG),
    ) {
        TachiSheetHeader(title = stringResource(R.string.library_group_by))

        Column(modifier = Modifier.padding(horizontal = scaled(SheetEdge)).selectableGroup()) {
            options.forEach { option ->
                GroupingRow(
                    option = option,
                    hasCategories = hasCategories,
                    isSelected = option == shown,
                    onClick = { onGroupingChange(option) },
                )
            }
        }
    }
}

@Composable
private fun GroupingRow(
    option: LibraryGrouping,
    hasCategories: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface
    val background = if (isSelected) colors.secondaryContainer else Color.Transparent

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = LocalTachiSpacing.current.rowHeight)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(background)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = scaled(SheetEdge)),
        horizontalArrangement = Arrangement.spacedBy(scaled(SheetEdge)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(option.iconRes()),
            contentDescription = null,
            tint = if (isSelected) contentColor else colors.onSurfaceVariant,
            modifier = Modifier.size(IconSize),
        )
        Text(
            text = stringResource(option.labelRes(hasCategories)),
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
            modifier = Modifier.weight(1f),
        )

        if (isSelected) {
            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = contentColor)
        }
    }
}

private fun LibraryGrouping.labelRes(hasCategories: Boolean): Int =
    when (this) {
        LibraryGrouping.CATEGORY -> if (hasCategories) R.string.library_categories else R.string.library_group_by_none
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
        LibraryGrouping.TAG -> R.drawable.ic_style_24dp
        LibraryGrouping.SOURCE -> R.drawable.ic_browse_24dp
        LibraryGrouping.STATUS -> R.drawable.ic_progress_clock_24dp
        LibraryGrouping.TRACKING_STATUS -> R.drawable.ic_sync_24dp
        LibraryGrouping.AUTHOR -> R.drawable.ic_author_24dp
        LibraryGrouping.LANGUAGE -> R.drawable.ic_translate_24dp
        LibraryGrouping.UNGROUPED -> R.drawable.ic_ungroup_24dp
    }

@Preview
@Composable
private fun LibraryGroupingSheetPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryGroupingSheetContent(
            grouping = LibraryGrouping.SOURCE,
            hasCategories = true,
            onGroupingChange = {},
        )
    }
}
