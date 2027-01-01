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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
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
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionListActions
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionsList
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionsTopBar
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EXTENSIONS_UNINSTALL_CONFIRM_TAG = "extensions_uninstall_confirm"

/**
 * The Extensions tab: what waits for the user, what is installed and what each language still offers. It leads to an
 * extension's details, the repositories, the settings of extensions, the website of one still to install and to
 * migration, where [onMigrate] gets the works that lost their source.
 */
@Suppress("LongParameterList") // The view model, the places the list leads to and the update all link.
@Composable
fun ExtensionsScreen(
    viewModel: ExtensionsViewModel,
    onExtensionClick: (String) -> Unit,
    onStoresClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onWebsiteClick: (url: String, title: String) -> Unit,
    onMigrationClick: () -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    modifier: Modifier = Modifier,
    isUpdateAllRequested: Boolean = false,
    onUpdateAllHandle: () -> Unit = {},
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The "update all" link waits for the repositories, which say what has an update, then presses the button once.
    SideEffect(key1 = state.isRead to isUpdateAllRequested) {
        if (isUpdateAllRequested && state.isRead) {
            onUpdateAllHandle()
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
        }
    }

    ExtensionsContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
        onExtensionClick = onExtensionClick,
        onStoresClick = onStoresClick,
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
    onEvent: (ExtensionsEvent) -> Unit,
    modifier: Modifier = Modifier,
    onExtensionClick: (String) -> Unit = {},
    onStoresClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onWebsiteClick: (url: String, title: String) -> Unit = { _, _ -> },
    onMigrationClick: () -> Unit = {},
    onMigrate: (List<WorkKey>) -> Unit = {},
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbar = remember { SnackbarHostState() }

    ExtensionsMessageEffect(state = state, host = snackbar, onEvent = onEvent)

    TachiScaffold(
        modifier = modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = {
            ExtensionsTopBar(
                state = state,
                onEvent = onEvent,
                onStoresClick = onStoresClick,
                onMigrationClick = onMigrationClick,
                onSettingsClick = onSettingsClick,
                scrollBehavior = topBarScroll,
                overflowItems = overflowItems,
            )
        },
        snackbarHost = { TachiSnackbarHost(hostState = snackbar, modifier = Modifier.bottomBarPadding()) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        // The progress of a read lies over the list, so it neither pushes the rows down nor drops them back.
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            ExtensionsBody(
                state = state,
                actions =
                    ExtensionListActions(
                        onEvent = onEvent,
                        onOpen = onExtensionClick,
                        onWebsite = onWebsiteClick,
                        onMigrate = onMigrate,
                    ),
                onStoresClick = onStoresClick,
                contentPadding = PaddingValues(bottom = LocalBottomBarPadding.current),
            )

            if (state.isRefreshing) TachiLinearProgress(modifier = Modifier.fillMaxWidth())
        }
    }

    ExtensionsDialogs(state = state, onEvent = onEvent)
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

@Composable
private fun ExtensionsBody(
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    onStoresClick: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    when {
        state.isAwaited -> {
            DelayedLoadingState(modifier = modifier.fillMaxSize().padding(contentPadding))
        }

        state.isEmpty -> {
            Box(modifier = modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.extensions_empty),
                    icon = ImageVector.vectorResource(R.drawable.ic_file_download_24dp),
                    actionLabel = stringResource(R.string.repos_title),
                    onAction = onStoresClick,
                )
            }
        }

        else -> {
            ExtensionsList(
                state = state,
                actions = actions,
                contentPadding = contentPadding,
                modifier = modifier,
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
