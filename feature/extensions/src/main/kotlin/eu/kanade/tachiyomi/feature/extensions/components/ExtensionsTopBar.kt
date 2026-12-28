package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.TachiTabHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.KindFilter
import kotlinx.coroutines.flow.drop
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EXTENSIONS_STORES_TAG = "extensions_stores"
const val EXTENSIONS_FILTER_TAG = "extensions_filter"

/** The title of the Extensions tab with the stores and the ⋮ beside it, over the search with its filter. */
@Suppress("LongParameterList") // The state, its events and the places the header leads to.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExtensionsTopBar(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    onStoresClick: () -> Unit,
    onMigrationClick: () -> Unit,
    onSettingsClick: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    TachiTabHeader(
        title = stringResource(R.string.extensions_title),
        scrollBehavior = scrollBehavior,
        modifier = modifier,
        actions = {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_store_24dp),
                contentDescription = stringResource(R.string.repos_title),
                onClick = onStoresClick,
                modifier = Modifier.testTag(EXTENSIONS_STORES_TAG),
            )
            ExtensionsOverflowMenu(
                isRefreshing = state.isRefreshing,
                onRefresh = { onEvent(ExtensionsEvent.Refreshed) },
                onMigrationClick = onMigrationClick,
                onSettingsClick = onSettingsClick,
                overflowItems = overflowItems,
            )
        },
    ) { place ->
        ExtensionsSearch(state = state, onEvent = onEvent, modifier = place)
    }
}

// The field owns the text, so typing never waits for the state.
@Composable
private fun ExtensionsSearch(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val field = rememberTextFieldState(state.query)
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { query -> latestOnEvent(ExtensionsEvent.QueryChanged(query)) }
    }

    TachiSearchBar(
        field = field,
        hint = stringResource(R.string.extensions_search),
        clearLabel = stringResource(UiR.string.ui_clear_search),
        onSearch = rememberTypingEnd(),
        modifier = modifier,
        actions = { FilterMenu(state = state, onEvent = onEvent) },
    )
}

@Composable
private fun FilterMenu(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        FilterButton(kind = state.kind, onClick = { isOpen = true })

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            KindFilter.entries.forEach { kind ->
                val isSelected = kind == state.kind

                TachiMenuItem(
                    text = { Text(text = stringResource(kind.label())) },
                    leadingIcon = { TachiRadioButton(selected = isSelected) },
                    onClick = {
                        isOpen = false
                        onEvent(ExtensionsEvent.KindPicked(kind))
                    },
                    modifier =
                        Modifier.semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        },
                )
            }

            TachiDivider()
            // The menu stays, so the list is seen changing behind it.
            TachiMenuItem(
                text = { Text(text = stringResource(R.string.extensions_show_nsfw)) },
                leadingIcon = { TachiCheckbox(checked = state.isShowingNsfw) },
                onClick = { onEvent(ExtensionsEvent.NsfwToggled) },
                modifier =
                    Modifier.semantics {
                        role = Role.Checkbox
                        toggleableState = ToggleableState(state.isShowingNsfw)
                    },
            )
        }
    }
}

// Colored and marked while a kind is hidden, since the list alone does not say so.
@Composable
private fun FilterButton(
    kind: KindFilter,
    onClick: () -> Unit,
) {
    val isActive = kind != KindFilter.ALL
    val summary = stringResource(kind.label())
    val label = stringResource(UiR.string.ui_filter)

    TachiTooltip(label = label) {
        TachiIconButton(
            onClick = onClick,
            modifier =
                Modifier
                    .testTag(EXTENSIONS_FILTER_TAG)
                    .semantics { if (isActive) stateDescription = summary },
        ) {
            BadgedBox(badge = { if (isActive) Badge(containerColor = MaterialTheme.colorScheme.primary) }) {
                Icon(painter = painterResource(R.drawable.ic_filter_list_24dp), contentDescription = label)
            }
        }
    }
}

private fun KindFilter.label(): Int =
    when (this) {
        KindFilter.ALL -> R.string.extensions_kind_all
        KindFilter.MANGA -> R.string.extensions_kind_manga
        KindFilter.NOVEL -> R.string.extensions_kind_novel
    }
