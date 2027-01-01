package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import eu.kanade.tachiyomi.core.ui.components.TachiMenuChoice
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPageItem
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.core.ui.components.TachiMenuTitle
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceLayout
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_MORE_TAG = "source_more"
const val SOURCE_LAYOUT_TAG = "source_layout"
const val SOURCE_SAVED_SEARCHES_TAG = "source_saved_searches"
const val SOURCE_SAVE_SEARCH_TAG = "source_save_search"
const val SOURCE_SETTINGS_TAG = "source_settings"

// J2K LocalSource.HELP_URL.
private const val LOCAL_SOURCE_HELP_URL = "https://mihon.app/docs/guides/local-source/"

/** The tag of a [layout] in the menu, or of the library's. */
fun sourceLayoutTag(layout: SourceLayout?): String = "source_layout_${layout?.name ?: "LIBRARY"}"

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
            var isOnLayout by remember { mutableStateOf(false) }

            TachiMenuPages(page = isOnLayout) { isLayoutPage ->
                if (isLayoutPage) {
                    SourceLayoutPage(
                        picked = state.display.ownLayout,
                        onPick = { layout -> pick { onEvent(SourceEvent.LayoutPicked(layout)) } },
                        onBack = { isOnLayout = false },
                    )
                } else {
                    SourceActions(
                        state = state,
                        onLayoutOpen = { isOnLayout = true },
                        onEvent = { event -> pick { onEvent(event) } },
                        onPick = pick,
                        onSettingsClick = onSettingsClick,
                    )
                }
            }
        }
    }
}

@Suppress("UnusedReceiverParameter") // The column of the menu holds the rows.
@Composable
private fun ColumnScope.SourceActions(
    state: SourceUiState,
    onLayoutOpen: () -> Unit,
    onEvent: (SourceEvent) -> Unit,
    onPick: (() -> Unit) -> Unit,
    onSettingsClick: () -> Unit,
) {
    TachiMenuPageItem(
        title = stringResource(R.string.source_layout),
        onClick = onLayoutOpen,
        modifier = Modifier.testTag(SOURCE_LAYOUT_TAG),
        leadingIcon = { Icon(painterResource(R.drawable.ic_covers_titled_24dp), contentDescription = null) },
    )

    // Save waits for a search or a filter to keep, and the saved ones for the first of them.
    if (state.isFiltered) SaveSearchEntry(onClick = { onEvent(SourceEvent.SaveSearchOpened) })

    if (state.history.saved.isNotEmpty()) {
        SavedSearchesEntry(onClick = { onEvent(SourceEvent.SavedSearchesOpened) })
    }

    // J2K's "Local source guide", only on the local source.
    if (state.isLocal) LocalSourceGuide(onPick = onPick)

    if (state.isConfigurable) {
        TachiMenuAction(
            label = stringResource(R.string.browse_settings),
            icon = rememberVectorPainter(Icons.Default.Settings),
            onClick = { onPick(onSettingsClick) },
            modifier = Modifier.testTag(SOURCE_SETTINGS_TAG),
        )
    }
}

// The layouts this source can show its works in, whatever the library and the other sources do.
@Suppress("UnusedReceiverParameter") // The column of the menu holds the rows.
@Composable
private fun ColumnScope.SourceLayoutPage(
    picked: SourceLayout?,
    onPick: (SourceLayout?) -> Unit,
    onBack: () -> Unit,
) {
    TachiMenuTitle(title = stringResource(R.string.source_layout), onBack = onBack)
    SourceLayoutOption.entries.forEach { option ->
        TachiMenuChoice(
            label = stringResource(option.label),
            isSelected = option.layout == picked,
            onClick = { onPick(option.layout) },
            modifier = Modifier.testTag(sourceLayoutTag(option.layout)),
            icon = painterResource(option.icon),
        )
    }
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
