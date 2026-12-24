package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.domain.browse.SourcesSort
import eu.kanade.tachiyomi.feature.browse.R

const val SOURCES_FILTER_SORT_TAG = "sources_filter_sort_action"
const val SOURCES_FILTER_MORE_TAG = "sources_filter_more_action"

/** J2K's sources filter toolbar: back, the sort choice and enable or disable all. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourcesFilterTopBar(
    sort: SourcesSort,
    onSortSelect: (SourcesSort) -> Unit,
    onAllToggle: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTopBar(
        title = stringResource(R.string.browse_filter),
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.browse_back),
                onClick = onBack,
            )
        },
        actions = {
            SortMenu(sort = sort, onSortSelect = onSortSelect)
            AllMenu(onAllToggle = onAllToggle)
        },
        modifier = modifier,
    )
}

@Composable
private fun SortMenu(
    sort: SourcesSort,
    onSortSelect: (SourcesSort) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = ImageVector.vectorResource(R.drawable.ic_sort_24dp),
            contentDescription = stringResource(R.string.browse_sort),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(SOURCES_FILTER_SORT_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            SourcesSort.entries.forEach { option ->
                TachiMenuItem(
                    text = { Text(stringResource(option.labelRes())) },
                    leadingIcon = { TachiRadioButton(selected = option == sort) },
                    onClick = {
                        isExpanded = false
                        onSortSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun AllMenu(onAllToggle: (Boolean) -> Unit) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.browse_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(SOURCES_FILTER_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            TachiMenuItem(
                text = { Text(stringResource(R.string.browse_enable_all)) },
                onClick = {
                    isExpanded = false
                    onAllToggle(true)
                },
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.browse_disable_all)) },
                onClick = {
                    isExpanded = false
                    onAllToggle(false)
                },
            )
        }
    }
}

private fun SourcesSort.labelRes(): Int =
    when (this) {
        SourcesSort.ALPHA -> R.string.browse_sort_alphabetically
        SourcesSort.ENABLED -> R.string.browse_sort_enabled
    }
