package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionLanguageDialog
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionRow
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionSectionHeader
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionsSheetHeader
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionsTopBar
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

const val EXTENSIONS_LIST_TAG = "extensions_list"
const val EXTENSIONS_UNINSTALL_CONFIRM_TAG = "extensions_uninstall_confirm"

@Suppress("LongParameterList") // The view model and one callback for each place the list leads to.
@Composable
fun ExtensionsScreen(
    viewModel: ExtensionsViewModel,
    onBack: () -> Unit,
    onExtensionClick: (String) -> Unit,
    onReposClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSettingsClick: () -> Unit = {},
    isUpdateAllRequested: Boolean = false,
    onWebsiteClick: (url: String, title: String) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isUpdateAllDone by rememberSaveable { mutableStateOf(false) }

    // The "update all" link waits for the repositories, which say what has an update, then presses the button once.
    SideEffect(key1 = state.isRead) {
        if (isUpdateAllRequested && !isUpdateAllDone && state.isRead) {
            isUpdateAllDone = true
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
        }
    }

    ExtensionsContent(
        state = state,
        onEvent = { event -> viewModel.route(event = event, onWebsiteClick = onWebsiteClick) },
        onBack = onBack,
        onExtensionClick = onExtensionClick,
        onReposClick = onReposClick,
        onSettingsClick = onSettingsClick,
        modifier = modifier,
    )
}

// The list's state, its events and the four places it leads to.
@Suppress("LongParameterList")
@Composable
fun ExtensionsContent(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onExtensionClick: (String) -> Unit = {},
    onReposClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }

    ExtensionsMessageEffect(state = state, host = snackbar, onEvent = onEvent)

    Scaffold(
        modifier = modifier,
        topBar = {
            ExtensionsTopBar(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                onReposClick = onReposClick,
                onSettingsClick = onSettingsClick,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        ExtensionsBody(state = state, onEvent = onEvent, onExtensionClick = onExtensionClick, contentPadding = padding)
    }

    ExtensionsDialogs(state = state, onEvent = onEvent)
}

/** The Extensions page of the Browse sheet: the full screen's list under a compact header. */
@Composable
fun ExtensionsPane(
    viewModel: ExtensionsViewModel,
    onExtensionClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    onWebsiteClick: (url: String, title: String) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ExtensionsPaneContent(
        state = state,
        onEvent = { event -> viewModel.route(event = event, onWebsiteClick = onWebsiteClick) },
        onExtensionClick = onExtensionClick,
        onSettingsClick = onSettingsClick,
        modifier = modifier,
    )
}

@Composable
fun ExtensionsPaneContent(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    modifier: Modifier = Modifier,
    onExtensionClick: (String) -> Unit = {},
    onSettingsClick: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }

    ExtensionsMessageEffect(state = state, host = snackbar, onEvent = onEvent)

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ExtensionsSheetHeader(state = state, onEvent = onEvent, onSettingsClick = onSettingsClick)
            ExtensionsBody(
                state = state,
                onEvent = onEvent,
                onExtensionClick = onExtensionClick,
                contentPadding = PaddingValues(),
                modifier = Modifier.weight(1f),
            )
        }

        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter))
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
    onEvent: (ExtensionsEvent) -> Unit,
    onExtensionClick: (String) -> Unit,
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
                )
            }
        }

        else -> {
            ExtensionsList(
                state = state,
                onEvent = onEvent,
                onExtensionClick = onExtensionClick,
                contentPadding = contentPadding,
                modifier = modifier,
            )
        }
    }
}

// Opening a page is navigation, which the screen does; everything else is the view model's.
private fun ExtensionsViewModel.route(
    event: ExtensionsEvent,
    onWebsiteClick: (url: String, title: String) -> Unit,
) {
    if (event is ExtensionsEvent.WebsiteClicked) onWebsiteClick(event.url, event.title) else onEvent(event)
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

    if (state.isPickingLanguages) {
        ExtensionLanguageDialog(
            state = state,
            onToggle = { language, isEnabled ->
                onEvent(ExtensionsEvent.LanguageToggled(language = language, isEnabled = isEnabled))
            },
            onDismiss = { onEvent(ExtensionsEvent.LanguagesDismissed) },
        )
    }
}

@Composable
private fun ExtensionsList(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    onExtensionClick: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize().testTag(EXTENSIONS_LIST_TAG),
    ) {
        state.sections.forEach { section ->
            item(key = section.key, contentType = "header") {
                ExtensionSectionHeader(
                    section = section,
                    isUpdating = state.isUpdating,
                    onUpdateAll = { onEvent(ExtensionsEvent.UpdateAll) },
                    onUpdatesCancel = { onEvent(ExtensionsEvent.CancelUpdates) },
                    onOrderPick = { onEvent(ExtensionsEvent.OrderPicked(it)) },
                )
            }

            items(
                items = section.items,
                key = { "${section.key}/${it.id}" },
                contentType = { "extension" },
            ) { extension ->
                ExtensionRow(
                    extension = extension,
                    step = state.steps[extension.id],
                    onInstall = { onEvent(ExtensionsEvent.Install(extension)) },
                    onTrust = { onEvent(ExtensionsEvent.Trust(extension)) },
                    onCancel = { onEvent(ExtensionsEvent.CancelInstall(extension)) },
                    isInstallingPrivately = state.isInstallingPrivately,
                    modifier = Modifier.animateItem(),
                    onUninstall = { onEvent(ExtensionsEvent.UninstallClicked(extension)) },
                    onWebsiteClick =
                        extension.websiteUrl?.let { url ->
                            { onEvent(ExtensionsEvent.WebsiteClicked(url = url, title = extension.name)) }
                        },
                    // J2K opens the details of what is on the device; an extension still to install has none.
                    onClick =
                        if (extension.state == ExtensionState.AVAILABLE) {
                            null
                        } else {
                            { onExtensionClick(extension.id) }
                        },
                    onLongClick =
                        if (extension.state == ExtensionState.AVAILABLE) {
                            null
                        } else {
                            { onEvent(ExtensionsEvent.UninstallClicked(extension)) }
                        },
                )
            }
        }
    }
}

@Composable
private fun UpdateAllDialog(onEvent: (ExtensionsEvent) -> Unit) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(ExtensionsEvent.UpdateAllDismissed) },
        title = { Text(text = stringResource(R.string.extensions_update_all)) },
        text = { Text(text = stringResource(R.string.extensions_update_all_notice)) },
        confirmButton = {
            TextButton(onClick = { onEvent(ExtensionsEvent.UpdateAllConfirmed) }) {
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
            TextButton(
                onClick = { onEvent(ExtensionsEvent.UninstallConfirmed) },
                modifier = Modifier.testTag(EXTENSIONS_UNINSTALL_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.extensions_uninstall))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(ExtensionsEvent.UninstallDismissed) }) {
                Text(text = stringResource(R.string.extensions_cancel))
            }
        },
    )
}
