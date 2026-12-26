package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAssistChip
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSegmentedButtons
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.domain.library.LibrarySearchComparator
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchBuilderState
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchInsert
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchOption

const val LIBRARY_SEARCH_BUILDER_TAG = "library_search_builder"

/** J2K's search builder: picks how a term joins the search and which field it looks at. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibrarySearchBuilderSheet(
    state: LibrarySearchBuilderState,
    onInsert: (LibrarySearchInsert) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiModalBottomSheet(onDismissRequest = onDismiss) {
        LibrarySearchBuilderContent(state = state, onInsert = onInsert)
    }
}

@Composable
internal fun LibrarySearchBuilderContent(
    state: LibrarySearchBuilderState,
    onInsert: (LibrarySearchInsert) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    var isExcluded by rememberSaveable { mutableStateOf(false) }
    var isOptionalPicked by rememberSaveable { mutableStateOf(false) }
    var datePick by remember { mutableStateOf<LibrarySearchDatePick?>(null) }
    val isOptional = isOptionalPicked && state.hasQuery
    val insert: (LibrarySearchInsert) -> Unit = { term ->
        onInsert(term.copy(isExcluded = isExcluded, isOptional = isOptional))
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TachiTokens.ListHorizontalMargin)
                .padding(bottom = spacing.medium)
                .testTag(LIBRARY_SEARCH_BUILDER_TAG),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        TachiSheetHeader(
            title =
                stringResource(
                    if (isOptional) R.string.library_search_filters_optional else R.string.library_search_filters,
                ),
            edge = 0.dp,
        )

        JoinRow(
            isExcluded = isExcluded,
            isOptional = isOptional.takeIf { state.hasQuery },
            onExcludedChange = { isPicked -> isExcluded = isPicked },
            onOptionalChange = { isPicked -> isOptionalPicked = isPicked },
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
            for (option in state.options) {
                SearchOptionChip(
                    option = option,
                    state = state,
                    onInsert = insert,
                    onDatePick = { pick -> datePick = pick },
                )
            }
        }
    }

    datePick?.let { pick ->
        LibrarySearchDateDialog(
            pick = pick,
            earliest = state.earliestDateAdded,
            onInsert = { term ->
                datePick = null
                insert(term)
            },
            onDismiss = { datePick = null },
        )
    }
}

// How the next term joins the search; a null [isOptional] hides the choice while there is nothing to be "or" to.
@Composable
private fun JoinRow(
    isExcluded: Boolean,
    isOptional: Boolean?,
    onExcludedChange: (Boolean) -> Unit,
    onOptionalChange: (Boolean) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TachiSegmentedButtons(
            options =
                listOf(
                    stringResource(R.string.library_search_include),
                    stringResource(R.string.library_search_exclude),
                ),
            selectedIndex = if (isExcluded) 1 else 0,
            onSelect = { index -> onExcludedChange(index == 1) },
            modifier = Modifier.weight(1f),
        )

        if (isOptional != null) {
            TachiFilterChip(
                label = stringResource(R.string.library_search_optional),
                selected = isOptional,
                onClick = { onOptionalChange(!isOptional) },
            )
        }
    }
}

@Composable
private fun SearchOptionChip(
    option: LibrarySearchOption,
    state: LibrarySearchBuilderState,
    onInsert: (LibrarySearchInsert) -> Unit,
    onDatePick: (LibrarySearchDatePick) -> Unit,
) {
    when (option.kind) {
        LibrarySearchOption.Kind.TEXT -> {
            TachiAssistChip(
                onClick = { onInsert(LibrarySearchInsert.text(option)) },
                label = { Text(stringResource(option.label)) },
            )
        }

        LibrarySearchOption.Kind.VALUES -> {
            val values =
                if (option == LibrarySearchOption.SERIES_TYPE) seriesTypeValues(state.seriesTypes) else ColorValues

            MenuChip(label = option.label, entries = values.map { (_, label) -> label }) { index ->
                onInsert(LibrarySearchInsert.value(option = option, value = values[index].first))
            }
        }

        LibrarySearchOption.Kind.NUMBER -> {
            MenuChip(
                label = option.label,
                entries = NumberComparisons.map { (_, label) -> label },
            ) { index ->
                onInsert(LibrarySearchInsert.number(option, NumberComparisons[index].first))
            }
        }

        LibrarySearchOption.Kind.DATE -> {
            val labels = DateComparisons.map { (_, label) -> label } + R.string.library_search_between

            MenuChip(label = option.label, entries = labels) { index ->
                onDatePick(
                    LibrarySearchDatePick(
                        option = option,
                        comparator = DateComparisons.getOrNull(index)?.first,
                    ),
                )
            }
        }
    }
}

// Lists are allowlisted as stable in config/compose-stability.conf.
@Suppress("UnstableCollections")
@Composable
private fun MenuChip(
    @StringRes label: Int,
    entries: List<Int>,
    onSelect: (Int) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box {
        TachiAssistChip(
            onClick = { isExpanded = true },
            label = { Text(stringResource(label)) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            entries.forEachIndexed { index, entry ->
                TachiMenuItem(
                    text = { Text(stringResource(entry)) },
                    onClick = {
                        isExpanded = false
                        onSelect(index)
                    },
                )
            }
        }
    }
}

private fun seriesTypeValues(types: List<SeriesType>): List<Pair<String, Int>> =
    types.map { type -> type.name.lowercase() to seriesTypeLabel(type) }

// The names the search knows the bookmark colors by.
private val ColorValues =
    listOf(
        "red" to R.string.library_search_color_red,
        "orange" to R.string.library_search_color_orange,
        "yellow" to R.string.library_search_color_yellow,
        "green" to R.string.library_search_color_green,
        "blue" to R.string.library_search_color_blue,
        "purple" to R.string.library_search_color_purple,
        "pink" to R.string.library_search_color_pink,
    )

private val NumberComparisons =
    listOf(
        LibrarySearchComparator.GT to R.string.library_search_more_than,
        LibrarySearchComparator.EQ to R.string.library_search_exactly,
        LibrarySearchComparator.LT to R.string.library_search_fewer_than,
    )

private val DateComparisons =
    listOf(
        LibrarySearchComparator.GT to R.string.library_search_after,
        LibrarySearchComparator.EQ to R.string.library_search_exactly,
        LibrarySearchComparator.LT to R.string.library_search_before,
    )

@Preview(showBackground = true)
@Composable
private fun LibrarySearchBuilderPreview() {
    TachiTheme(dynamicColor = false) {
        LibrarySearchBuilderContent(
            state =
                LibrarySearchBuilderState(
                    seriesTypes = listOf(SeriesType.MANGA, SeriesType.MANHWA),
                    hasScore = true,
                    hasQuery = true,
                ),
            onInsert = {},
        )
    }
}
