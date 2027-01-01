package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiActivityStrip
import eu.kanade.tachiyomi.core.ui.components.TachiDrawer
import eu.kanade.tachiyomi.core.ui.components.TachiDrawerArrow
import eu.kanade.tachiyomi.core.ui.components.TachiDrawerState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.InstallProgress
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EXTENSIONS_CATALOGUE_TAG = "extensions_catalogue"
const val EXTENSIONS_UPDATE_ALL_TAG = "extensions_update_all"

/**
 * What can still be installed, in a drawer over the tab. Closed, it says what is being installed or has a new version.
 * A search that starts with the drawer closed finds the same on the page, which takes its place.
 */
@Composable
internal fun InstallDrawer(
    drawer: TachiDrawerState,
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    modifier: Modifier = Modifier,
) {
    val page = rememberLazyListState()
    val matches = remember(state.query) { LazyListState() }
    // A search in the page shows the catalogue there.
    val isOffered = state.hasDrawer && !state.isSearching

    TachiDrawer(
        state = drawer,
        strip = { InstallStrip(state = state, isOpen = drawer.isOpen, onEvent = actions.onEvent) },
        modifier = modifier,
        isShown = drawer.isOpen || isOffered,
    ) {
        if (state.groups.available.isEmpty()) {
            EmptyState(title = stringResource(R.string.extensions_empty), modifier = Modifier.fillMaxSize())
        } else {
            LazyColumn(
                state = if (state.isSearching) matches else page,
                contentPadding = PaddingValues(bottom = LocalBottomBarPadding.current),
                modifier = Modifier.fillMaxSize().testTag(EXTENSIONS_CATALOGUE_TAG),
            ) {
                catalogue(state = state, actions = actions)
            }
        }
    }
}

@Composable
private fun InstallStrip(
    state: ExtensionsUiState,
    isOpen: Boolean,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    val installing = state.installing
    val updates = state.groups.updates

    when {
        installing != null -> {
            TachiActivityStrip(
                text = installing.text(),
                count = installing.count(),
                bar = { TachiLinearProgress(modifier = Modifier.fillMaxSize()) },
            ) {
                TachiIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(UiR.string.ui_cancel),
                    onClick = { onEvent(ExtensionsEvent.CancelInstalls) },
                )
            }
        }

        // What a search leaves of the updates is not all there are.
        updates.isNotEmpty() && !state.isSearching -> {
            TachiActivityStrip(text = updates.text()) {
                TachiTextButton(
                    onClick = { onEvent(ExtensionsEvent.UpdateAll) },
                    modifier = Modifier.testTag(EXTENSIONS_UPDATE_ALL_TAG),
                ) {
                    Text(text = stringResource(R.string.extensions_update))
                }
            }
        }

        else -> {
            TachiActivityStrip(text = stringResource(R.string.extensions_install_more)) {
                TachiDrawerArrow(isOpen = isOpen)
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun InstallProgress.text(): String =
    when {
        name == null -> stringResource(R.string.extensions_installing)
        isUpdate -> stringResource(R.string.extensions_updating_name, name)
        else -> stringResource(R.string.extensions_installing_name, name)
    }

@Composable
@ReadOnlyComposable
private fun InstallProgress.count(): String? =
    if (total > 1) stringResource(R.string.extensions_installing_position, position, total) else null

@Composable
@ReadOnlyComposable
private fun List<ExtensionInfo>.text(): String =
    when (size) {
        1 -> {
            stringResource(R.string.extensions_update_one, first().name)
        }

        2 -> {
            stringResource(R.string.extensions_update_two, first().name, last().name)
        }

        else -> {
            pluralStringResource(
                id = R.plurals.extensions_update_more,
                count = size - 1,
                first().name,
                size - 1,
            )
        }
    }
