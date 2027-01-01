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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiCardDepth
import eu.kanade.tachiyomi.core.ui.components.TachiFoldTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.isOpen

const val EXTENSIONS_LIST_TAG = "extensions_list"
const val EXTENSION_GROUP_TAG = "extension_group_"

// What is left of the page under a few repositories.
private const val EMPTY_HEIGHT = 0.5f

private const val TITLE_TYPE = "title"
private const val EXTENSION_TYPE = "extension"

/**
 * The repositories, then the groups of extensions. Each group folds, except while a search, which looks for extensions
 * alone, shows all it finds.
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
        if (state.groups.pendingCount > 0) pending(state = state, actions = actions)
        if (state.groups.installed.isNotEmpty()) installed(state = state, actions = actions)
        if (state.groups.available.isNotEmpty()) available(state = state, actions = actions)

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
    item(key = ExtensionGroups.PENDING, contentType = TITLE_TYPE) {
        TachiFoldTitle(
            title = stringResource(R.string.extensions_pending_group),
            count = state.groups.pendingCount,
            isExpanded = state.isPendingOpen,
            onExpandedChange = state.fold(ExtensionGroups.PENDING, actions),
            modifier = tachiRowMotion().testTag(EXTENSION_GROUP_TAG + ExtensionGroups.PENDING),
        )
    }

    if (state.isPendingOpen) {
        val rows = state.groups.pendingRows(state.isShowingUpdates)

        itemsIndexed(items = rows, key = { _, row -> row.key }, contentType = { _, row -> row::class }) { index, row ->
            TachiCardDepth(isOpened = row.isOpened) {
                PendingRowContent(
                    row = row,
                    state = state,
                    actions = actions,
                    modifier =
                        tachiRowMotion().tachiCardRow(isFirst = index == 0, isLast = index == rows.lastIndex),
                )
            }
        }
    }
}

@Composable
private fun PendingRowContent(
    row: PendingRow,
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    modifier: Modifier = Modifier,
) {
    when (row) {
        PendingRow.Updates -> {
            UpdatesRow(
                updates = state.groups.updates,
                isUpdating = state.isUpdating,
                isExpanded = state.isShowingUpdates,
                onExpandedChange = { actions.onEvent(ExtensionsEvent.UpdatesToggled) },
                onUpdateAll = { actions.onEvent(ExtensionsEvent.UpdateAll) },
                onCancel = { actions.onEvent(ExtensionsEvent.CancelUpdates) },
                modifier = modifier,
            )
        }

        is PendingRow.Extension -> {
            ListedExtension(extension = row.extension, state = state, actions = actions, modifier = modifier)
        }

        is PendingRow.Missing -> {
            MissingSourceRow(
                source = row.source,
                onMigrate = { actions.onMigrate(row.source.works) },
                modifier = modifier,
            )
        }
    }
}

private fun LazyListScope.installed(
    state: ExtensionsUiState,
    actions: ExtensionListActions,
) {
    item(key = ExtensionGroups.INSTALLED, contentType = TITLE_TYPE) {
        TachiFoldTitle(
            title = stringResource(R.string.extensions_installed),
            count = state.groups.installed.size,
            isExpanded = state.isInstalledOpen,
            onExpandedChange = state.fold(ExtensionGroups.INSTALLED, actions),
            modifier = tachiRowMotion().testTag(EXTENSION_GROUP_TAG + ExtensionGroups.INSTALLED),
        ) {
            if (state.isInstalledOpen) {
                InstalledSortMenu(
                    order = state.order,
                    onOrderPick = { order -> actions.onEvent(ExtensionsEvent.OrderPicked(order)) },
                )
            }
        }
    }

    if (state.isInstalledOpen) {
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
                modifier =
                    tachiRowMotion().tachiCardRow(isFirst = index == 0, isLast = index == items.lastIndex),
            )
        }
    }
}

// Each language is a title over the card of its extensions.
private fun LazyListScope.available(
    state: ExtensionsUiState,
    actions: ExtensionListActions,
) {
    item(key = "available", contentType = TITLE_TYPE) {
        TachiSectionTitle(title = stringResource(R.string.extensions_available), modifier = tachiRowMotion())
    }

    state.groups.available.forEach { language ->
        val isOpen = state.isOpen(language)

        item(key = language.group, contentType = TITLE_TYPE) {
            TachiFoldTitle(
                title = languageLabel(language.lang, LocalConfiguration.current.locales[0]),
                count = language.items.size,
                isExpanded = isOpen,
                onExpandedChange = state.fold(language.group, actions),
                modifier = tachiRowMotion().testTag(EXTENSION_GROUP_TAG + language.group),
            )
        }

        if (isOpen) {
            itemsIndexed(
                items = language.items,
                key = { _, extension -> "${language.group}/${extension.id}" },
                contentType = { _, _ -> EXTENSION_TYPE },
            ) { row, extension ->
                ListedExtension(
                    extension = extension,
                    state = state,
                    actions = actions,
                    modifier =
                        tachiRowMotion().tachiCardRow(isFirst = row == 0, isLast = row == language.items.lastIndex),
                )
            }
        }
    }
}

// Nothing folds in a search, so its titles are not pressed.
private fun ExtensionsUiState.fold(
    group: String,
    actions: ExtensionListActions,
): ((Boolean) -> Unit)? = if (isSearching) null else { _ -> actions.onEvent(ExtensionsEvent.GroupToggled(group)) }

// J2K opens the details of what is on the device; an extension still to install has its website instead.
@Composable
private fun ListedExtension(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    modifier: Modifier = Modifier,
) {
    val isAvailable = extension.state == ExtensionState.AVAILABLE

    ExtensionRow(
        extension = extension,
        step = state.steps[extension.id],
        onInstall = { actions.onEvent(ExtensionsEvent.Install(extension)) },
        onTrust = { actions.onEvent(ExtensionsEvent.Trust(extension)) },
        onCancel = { actions.onEvent(ExtensionsEvent.CancelInstall(extension)) },
        modifier = modifier,
        isInstallingPrivately = state.isInstallingPrivately,
        isShowingLanguage = !isAvailable,
        onClick = { actions.onOpen(extension.id) }.takeUnless { isAvailable },
        onUninstall = { actions.onEvent(ExtensionsEvent.UninstallClicked(extension)) },
        onWebsiteClick = extension.websiteUrl?.let { url -> { actions.onWebsite(url, extension.name) } },
    )
}
