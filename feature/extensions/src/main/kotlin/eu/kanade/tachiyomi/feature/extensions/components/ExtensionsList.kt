package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState

const val EXTENSIONS_LIST_TAG = "extensions_list"

// What is left of the page under a few repositories.
private const val EMPTY_HEIGHT = 0.5f

/**
 * The repositories, what waits for the user and what is installed. A search looks for extensions alone, and shows what
 * can still be installed right under what already is, unless the drawer over the page, which shows it too, is open.
 */
@Suppress("LongParameterList") // Two states with their events and the room of the list.
@Composable
internal fun ExtensionsList(
    state: ExtensionsUiState,
    repos: ReposUiState,
    onRepoEvent: (ReposEvent) -> Unit,
    actions: ExtensionListActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    isCatalogueOpen: Boolean = false,
) {
    val page = rememberLazyListState()
    // Each text typed shows its matches from the first one, and leaving the search goes back to where the page was.
    val matches = remember(state.query) { LazyListState() }

    val links = rememberLinkHandler()

    KeepAtTop(list = page, groups = state.groups)

    LazyColumn(
        state = if (state.isSearching) matches else page,
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize().testTag(EXTENSIONS_LIST_TAG),
    ) {
        if (!state.isSearching) repositories(state = repos, onEvent = onRepoEvent, onOpen = links::openUri)
        if (state.groups.isPending) pending(state = state, actions = actions)
        if (state.groups.installed.isNotEmpty()) installed(state = state, actions = actions)
        if (state.isSearching && !isCatalogueOpen) catalogue(state = state, actions = actions)

        // The repositories may still be on their way to answer, which the progress over the list says.
        if (state.isEmpty && !state.isRefreshing) {
            item(key = "empty", contentType = "empty") {
                EmptyState(
                    title = stringResource(R.string.extensions_empty),
                    modifier = Modifier.fillParentMaxHeight(EMPTY_HEIGHT),
                )
            }
        }
    }
}

// Without this, a list at its top follows its first row down when a group comes in above it: after a trust or once the
// repositories were read, what waits for the user would be out of sight.
@Composable
private fun KeepAtTop(
    list: LazyListState,
    groups: ExtensionGroups,
) {
    // Not a LaunchedEffect: that would run after the list was already laid out on the moved row.
    DisposableEffect(groups) {
        if (list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0) list.requestScrollToItem(0)

        onDispose {}
    }
}

private fun LazyListScope.pending(
    state: ExtensionsUiState,
    actions: ExtensionListActions,
) {
    item(key = "pending", contentType = TITLE_TYPE) {
        TachiSectionTitle(title = stringResource(R.string.extensions_pending_group), modifier = tachiRowMotion())
    }

    val rows = state.groups.pendingRows()

    itemsIndexed(items = rows, key = { _, row -> row.key }, contentType = { _, row -> row::class }) { index, row ->
        val place = tachiRowMotion().tachiCardRow(isFirst = index == 0, isLast = index == rows.lastIndex)

        when (row) {
            is PendingRow.Untrusted -> {
                ListedExtension(extension = row.extension, state = state, actions = actions, modifier = place)
            }

            is PendingRow.Missing -> {
                MissingSourceRow(
                    source = row.source,
                    onMigrate = { actions.onMigrate(row.source.works) },
                    modifier = place,
                )
            }
        }
    }
}

private fun LazyListScope.installed(
    state: ExtensionsUiState,
    actions: ExtensionListActions,
) {
    item(key = "installed", contentType = TITLE_TYPE) {
        TachiSectionTitle(
            title = stringResource(R.string.extensions_installed),
            modifier = tachiRowMotion(),
            action = {
                InstalledSortMenu(
                    order = state.order,
                    onOrderPick = { order -> actions.onEvent(ExtensionsEvent.OrderPicked(order)) },
                )
            },
        )
    }

    val items = state.groups.installed

    itemsIndexed(
        items = items,
        key = { _, extension -> "installed/${extension.id}" },
        contentType = { _, _ -> EXTENSION_TYPE },
    ) { index, extension ->
        ListedExtension(
            extension = extension,
            state = state,
            actions = actions,
            modifier = tachiRowMotion().tachiCardRow(isFirst = index == 0, isLast = index == items.lastIndex),
        )
    }
}
