package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.rememberSearchField
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.core.ui.components.tachiSearchCardPlace
import eu.kanade.tachiyomi.domain.browse.SourcesSort
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterEvent
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCES_FILTER_SEARCH_TAG = "sources_filter_search"
const val SOURCES_FILTER_MORE_TAG = "sources_filter_more_action"

/** The bar of the languages and sources, with J2K's sort and its enable or disable all in the ⋮, over the search. */
@Composable
internal fun SourcesFilterTopBar(
    state: SourcesFilterUiState,
    onEvent: (SourcesFilterEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TachiTopBar(
            title = stringResource(R.string.browse_languages_and_sources),
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(UiR.string.ui_back),
                    onClick = onBack,
                )
            },
            actions = { FilterMenu(sort = state.sort, onEvent = onEvent) },
        )
        TachiSearchBar(
            field = rememberSearchField(state.query) { text -> onEvent(SourcesFilterEvent.QueryChanged(text)) },
            hint = stringResource(R.string.browse_sources_search),
            clearLabel = stringResource(UiR.string.ui_clear_search),
            onSearch = rememberTypingEnd(),
            modifier = Modifier.tachiSearchCardPlace(),
            fieldModifier = Modifier.testTag(SOURCES_FILTER_SEARCH_TAG),
        )
    }
}

@Composable
private fun FilterMenu(
    sort: SourcesSort,
    onEvent: (SourcesFilterEvent) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val pick = { event: SourcesFilterEvent ->
        isExpanded = false
        onEvent(event)
    }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(SOURCES_FILTER_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            SourcesSort.entries.forEach { option ->
                val isSelected = option == sort

                TachiMenuItem(
                    text = { Text(text = stringResource(option.labelRes())) },
                    leadingIcon = { TachiRadioButton(selected = isSelected) },
                    onClick = { pick(SourcesFilterEvent.SortSelected(option)) },
                    modifier =
                        Modifier.semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        },
                )
            }

            TachiDivider()
            TachiMenuItem(
                text = { Text(text = stringResource(R.string.browse_enable_all)) },
                leadingIcon = { MenuIcon(R.drawable.ic_check_box_24dp) },
                onClick = { pick(SourcesFilterEvent.AllToggled(isEnabled = true)) },
            )
            TachiMenuItem(
                text = { Text(text = stringResource(R.string.browse_disable_all)) },
                leadingIcon = { MenuIcon(R.drawable.ic_check_box_blank_24dp) },
                onClick = { pick(SourcesFilterEvent.AllToggled(isEnabled = false)) },
            )
        }
    }
}

private fun SourcesSort.labelRes(): Int =
    when (this) {
        SourcesSort.ALPHA -> R.string.browse_sort_alphabetically
        SourcesSort.ENABLED -> R.string.browse_sort_enabled
    }
