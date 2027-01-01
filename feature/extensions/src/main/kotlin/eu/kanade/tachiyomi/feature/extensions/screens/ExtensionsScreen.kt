package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.rememberTachiDrawerState
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionListActions
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionSheet
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionsList
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionsTopBar
import eu.kanade.tachiyomi.feature.extensions.components.InstallDrawer
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSourceInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsViewModel
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.ReposViewModel
import eu.kanade.tachiyomi.feature.extensions.state.nameOf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EXTENSIONS_UNINSTALL_CONFIRM_TAG = "extensions_uninstall_confirm"

/**
 * The Extensions tab: the repositories, what waits for the user and what is installed, with what each language still
 * offers in a drawer over them. It leads to the page and the settings of a source, the settings of extensions, the
 * website of one and to migration, where [onMigrate] gets the works that lost their source. [addRepoUrl] is a link to
 * add a repository.
 */
@Suppress("LongParameterList") // The view model, the places the list leads to and the update all link.
@Composable
fun ExtensionsScreen(
    viewModel: ExtensionsViewModel,
    reposViewModel: ReposViewModel,
    onSourceClick: (ExtensionSourceInfo) -> Unit,
    onSourceSettingsClick: (ExtensionSourceInfo) -> Unit,
    onSettingsClick: () -> Unit,
    onWebsiteClick: (url: String, title: String, sourceId: Long?) -> Unit,
    onMigrationClick: () -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    modifier: Modifier = Modifier,
    isUpdateAllRequested: Boolean = false,
    onUpdateAllHandle: () -> Unit = {},
    addRepoUrl: String? = null,
    onAddRepoHandle: () -> Unit = {},
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val repos by reposViewModel.state.collectAsStateWithLifecycle()

    // The "update all" link waits for the repositories, which say what has an update, then presses the button once.
    SideEffect(key1 = state.isRead to isUpdateAllRequested) {
        if (isUpdateAllRequested && state.isRead) {
            onUpdateAllHandle()
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
        }
    }

    // A repository's link fills in the dialog, where the user still has to save it.
    SideEffect(addRepoUrl) {
        if (addRepoUrl != null) {
            onAddRepoHandle()
            reposViewModel.onEvent(ReposEvent.AddClicked(addRepoUrl))
        }
    }

    ExtensionsContent(
        state = state,
        repos = repos,
        onEvent = viewModel::onEvent,
        onRepoEvent = reposViewModel::onEvent,
        modifier = modifier,
        onSourceClick = onSourceClick,
        onSourceSettingsClick = onSourceSettingsClick,
        onSettingsClick = onSettingsClick,
        onWebsiteClick = onWebsiteClick,
        onMigrationClick = onMigrationClick,
        onMigrate = onMigrate,
        overflowItems = overflowItems,
    )
}

@Suppress("LongParameterList") // The state, its events and the ways out of the screen.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionsContent(
    state: ExtensionsUiState,
    repos: ReposUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    onRepoEvent: (ReposEvent) -> Unit,
    modifier: Modifier = Modifier,
    onSourceClick: (ExtensionSourceInfo) -> Unit = {},
    onSourceSettingsClick: (ExtensionSourceInfo) -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onWebsiteClick: (url: String, title: String, sourceId: Long?) -> Unit = { _, _, _ -> },
    onMigrationClick: () -> Unit = {},
    onMigrate: (List<WorkKey>) -> Unit = {},
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbar = remember { SnackbarHostState() }
    val drawer = rememberTachiDrawerState()
    val stripRoom = if (state.hasDrawer) with(LocalDensity.current) { drawer.stripHeight.toDp() } else 0.dp
    val actions =
        ExtensionListActions(
            onEvent = onEvent,
            onSource = onSourceClick,
            onSourceSettings = onSourceSettingsClick,
            onWebsite = onWebsiteClick,
            onMigrate = onMigrate,
        )

    ExtensionsMessageEffect(state = state, host = snackbar, onEvent = onEvent)
    repos.message?.let { message -> ReposMessageEffect(message = message, host = snackbar, onEvent = onRepoEvent) }

    TachiScaffold(
        modifier = modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = {
            ExtensionsTopBar(
                state = state,
                onEvent = onEvent,
                onMigrationClick = onMigrationClick,
                onSettingsClick = onSettingsClick,
                scrollBehavior = topBarScroll,
                overflowItems = overflowItems,
            )
        },
        snackbarHost = {
            TachiSnackbarHost(
                hostState = snackbar,
                modifier = Modifier.bottomBarPadding().padding(bottom = stripRoom),
            )
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        // The progress of a read lies over the list, so it neither pushes the rows down nor drops them back.
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            ExtensionsBody(
                state = state,
                repos = repos,
                onRepoEvent = onRepoEvent,
                actions = actions,
                isCatalogueOpen = drawer.isOpen,
                contentPadding = PaddingValues(bottom = LocalBottomBarPadding.current + stripRoom),
                // A screen reader does not read what the open drawer covers.
                modifier = if (drawer.isOpen) Modifier.clearAndSetSemantics {} else Modifier,
            )

            if (!state.isLoading) InstallDrawer(drawer = drawer, state = state, actions = actions)

            if (state.isRefreshing || repos.isRefreshing) TachiLinearProgress(modifier = Modifier.fillMaxWidth())
        }
    }

    state.opened?.let { extension ->
        ExtensionSheet(
            extension = extension,
            state = state,
            repoName = repos.nameOf(extension.repoUrl),
            actions = actions,
        )
    }

    ExtensionsDialogs(state = state, onEvent = onEvent)
    ReposDialogs(state = repos, onEvent = onRepoEvent)
}

@Composable
private fun ExtensionsMessageEffect(
    state: ExtensionsUiState,
    host: SnackbarHostState,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(state.message) {
        val message = state.message

        if (message != null) {
            latestOnEvent(ExtensionsEvent.MessageShown)
            withContext(NonCancellable) {
                host.showSnackbar(message.text(resources))
            }
        }
    }
}

@Suppress("LongParameterList") // Two states with their events and the room of the list.
@Composable
private fun ExtensionsBody(
    state: ExtensionsUiState,
    repos: ReposUiState,
    onRepoEvent: (ReposEvent) -> Unit,
    actions: ExtensionListActions,
    isCatalogueOpen: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val isAwaited = state.isAwaited && repos.repos.isEmpty()

    when {
        state.isLoading || isAwaited -> {
            DelayedLoadingState(modifier = modifier.fillMaxSize().padding(contentPadding))
        }

        state.isEmpty && repos.isNone -> {
            Box(modifier = modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.repos_empty),
                    icon = ImageVector.vectorResource(R.drawable.ic_repository_24dp),
                    actionLabel = stringResource(R.string.repos_add),
                    onAction = { onRepoEvent(ReposEvent.AddClicked()) },
                )
            }
        }

        else -> {
            ExtensionsList(
                state = state,
                repos = repos,
                onRepoEvent = onRepoEvent,
                actions = actions,
                contentPadding = contentPadding,
                modifier = modifier,
                isCatalogueOpen = isCatalogueOpen,
            )
        }
    }
}

@Composable
private fun ExtensionsDialogs(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    state.confirmingUninstall?.let { extension ->
        UninstallExtensionDialog(extension = extension, onEvent = onEvent)
    }

    if (state.isAskingUpdateAll) UpdateAllDialog(onEvent = onEvent)
}

@Composable
private fun UpdateAllDialog(onEvent: (ExtensionsEvent) -> Unit) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(ExtensionsEvent.UpdateAllDismissed) },
        title = { Text(text = stringResource(R.string.extensions_update_all)) },
        text = { Text(text = stringResource(R.string.extensions_update_all_notice)) },
        confirmButton = {
            TachiTextButton(onClick = { onEvent(ExtensionsEvent.UpdateAllConfirmed) }) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
    )
}

@Composable
private fun UninstallExtensionDialog(
    extension: ExtensionInfo,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(ExtensionsEvent.UninstallDismissed) },
        title = { Text(text = stringResource(R.string.extensions_uninstall_title, extension.name)) },
        text = { Text(text = stringResource(R.string.extensions_uninstall_message)) },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(ExtensionsEvent.UninstallConfirmed) },
                modifier = Modifier.testTag(EXTENSIONS_UNINSTALL_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.extensions_uninstall))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = { onEvent(ExtensionsEvent.UninstallDismissed) }) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}
