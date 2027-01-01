package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_MORE_TAG = "source_more"
const val SOURCE_DISPLAY_TAG = "source_display"
const val SOURCE_SAVED_SEARCHES_TAG = "source_saved_searches"
const val SOURCE_SAVE_SEARCH_TAG = "source_save_search"
const val SOURCE_SETTINGS_TAG = "source_settings"

// J2K LocalSource.HELP_URL.
private const val LOCAL_SOURCE_HELP_URL = "https://mihon.app/docs/guides/local-source/"

/** The ⋮ of a source's page: how its works show, its searches and the source itself. */
@Composable
internal fun SourceOverflowMenu(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    // The menu closes before the entry acts, so a screen it opens does not come back to an open menu.
    val pick = { action: () -> Unit ->
        isExpanded = false
        action()
    }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(SOURCE_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            DisplayEntry(isList = state.display.isList, onClick = { pick { onEvent(SourceEvent.DisplayModeToggled) } })

            // Save waits for a search or a filter to keep, and the saved ones for the first of them.
            if (state.isFiltered) SaveSearchEntry(onClick = { pick { onEvent(SourceEvent.SaveSearchOpened) } })

            if (state.history.saved.isNotEmpty()) {
                SavedSearchesEntry(onClick = { pick { onEvent(SourceEvent.SavedSearchesOpened) } })
            }

            // J2K's "Local source guide", only on the local source.
            if (state.isLocal) LocalSourceGuide(onPick = pick)

            if (state.isConfigurable) {
                TachiMenuAction(
                    label = stringResource(R.string.browse_settings),
                    icon = rememberVectorPainter(Icons.Default.Settings),
                    onClick = { pick(onSettingsClick) },
                    modifier = Modifier.testTag(SOURCE_SETTINGS_TAG),
                )
            }
        }
    }
}

@Composable
private fun DisplayEntry(
    isList: Boolean,
    onClick: () -> Unit,
) {
    TachiMenuAction(
        label = stringResource(if (isList) R.string.source_display_grid else R.string.source_display_list),
        icon = painterResource(if (isList) R.drawable.ic_view_module_24dp else R.drawable.ic_view_list_24dp),
        onClick = onClick,
        modifier = Modifier.testTag(SOURCE_DISPLAY_TAG),
    )
}

@Composable
private fun SaveSearchEntry(onClick: () -> Unit) {
    TachiMenuAction(
        label = stringResource(R.string.source_filter_save),
        icon = painterResource(R.drawable.ic_save_outline_24dp),
        onClick = onClick,
        modifier = Modifier.testTag(SOURCE_SAVE_SEARCH_TAG),
    )
}

@Composable
private fun SavedSearchesEntry(onClick: () -> Unit) {
    TachiMenuAction(
        label = stringResource(R.string.source_history_saved),
        icon = painterResource(R.drawable.ic_bookmark_outline_24dp),
        onClick = onClick,
        modifier = Modifier.testTag(SOURCE_SAVED_SEARCHES_TAG),
    )
}

@Composable
private fun LocalSourceGuide(onPick: (() -> Unit) -> Unit) {
    val uriHandler = rememberLinkHandler()

    TachiMenuAction(
        label = stringResource(R.string.source_local_help_guide),
        icon = painterResource(R.drawable.ic_source_help_outline_24dp),
        onClick = { onPick { uriHandler.openUri(LOCAL_SOURCE_HELP_URL) } },
    )
}
