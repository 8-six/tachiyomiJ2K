package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionDetailsHeader
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionIncognitoRow
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionSourceRow
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetails
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

const val EXTENSION_DETAILS_LIST_TAG = "extension_details_list"
const val EXTENSION_UNINSTALL_CONFIRM_TAG = "extension_uninstall_confirm"
const val EXTENSION_DETAILS_MORE_TAG = "extension_details_more"
const val EXTENSION_OPEN_REPO_TAG = "extension_open_repo"
const val EXTENSION_ENABLE_ALL_TAG = "extension_enable_all"
const val EXTENSION_DISABLE_ALL_TAG = "extension_disable_all"
const val EXTENSION_CLEAR_COOKIES_TAG = "extension_clear_cookies"

@Composable
fun ExtensionDetailsScreen(
    viewModel: ExtensionDetailsViewModel,
    onBack: () -> Unit,
    onSourceSettingsClick: (sourceId: Long, name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ExtensionDetailsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onSourceSettingsClick = onSourceSettingsClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionDetailsContent(
    state: ExtensionDetailsUiState,
    onEvent: (ExtensionDetailsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSourceSettingsClick: (sourceId: Long, name: String) -> Unit = { _, _ -> },
) {
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)
    val latestOnBack by rememberUpdatedState(onBack)

    LaunchedEffect(state.message) {
        val message = state.message

        if (message != null) {
            latestOnEvent(ExtensionDetailsEvent.MessageShown)
            withContext(NonCancellable) {
                snackbar.showSnackbar(message.text(resources))
            }
        }
    }

    val hasClosed = remember { AtomicBoolean(false) }

    // J2K closes the screen once the extension is uninstalled, here or elsewhere; only once, since the entry can
    // compose again while it leaves.
    SideEffect {
        if (state.isGone && hasClosed.compareAndSet(false, true)) latestOnBack()
    }

    TachiScaffold(
        modifier = modifier,
        topBar = { ExtensionDetailsTopBar(state = state, onBack = onBack, onEvent = onEvent) },
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        val details = state.details

        if (details == null) {
            DelayedLoadingState(modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            DetailsList(
                details = details,
                state = state,
                onEvent = onEvent,
                onSourceSettingsClick = onSourceSettingsClick,
                contentPadding = padding,
            )
        }
    }

    if (state.isConfirmingUninstall && state.details != null) {
        UninstallDialog(details = state.details, onEvent = onEvent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtensionDetailsTopBar(
    state: ExtensionDetailsUiState,
    onBack: () -> Unit,
    onEvent: (ExtensionDetailsEvent) -> Unit,
) {
    TachiTopBar(
        title = {
            Text(
                text = state.details?.run { info.name } ?: stringResource(R.string.extensions_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.extensions_back),
                onClick = onBack,
            )
        },
        actions = {
            if (state.details != null) {
                DetailsMenu(hasRepo = state.details.repoUrl != null, onEvent = onEvent)
            }
        },
    )
}

@Composable
private fun DetailsMenu(
    hasRepo: Boolean,
    onEvent: (ExtensionDetailsEvent) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.extensions_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(EXTENSION_DETAILS_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            if (hasRepo) {
                MenuAction(
                    label = R.string.extensions_open_repo,
                    tag = EXTENSION_OPEN_REPO_TAG,
                    onClick = { onEvent(ExtensionDetailsEvent.OpenRepoClicked) },
                    onClose = { isExpanded = false },
                )
            }

            MenuAction(
                label = R.string.extensions_enable_all,
                tag = EXTENSION_ENABLE_ALL_TAG,
                onClick = { onEvent(ExtensionDetailsEvent.EnableAllClicked) },
                onClose = { isExpanded = false },
            )
            MenuAction(
                label = R.string.extensions_disable_all,
                tag = EXTENSION_DISABLE_ALL_TAG,
                onClick = { onEvent(ExtensionDetailsEvent.DisableAllClicked) },
                onClose = { isExpanded = false },
            )
            MenuAction(
                label = R.string.extensions_clear_cookies,
                tag = EXTENSION_CLEAR_COOKIES_TAG,
                onClick = { onEvent(ExtensionDetailsEvent.ClearCookiesClicked) },
                onClose = { isExpanded = false },
            )
        }
    }
}

@Composable
private fun MenuAction(
    label: Int,
    tag: String,
    onClick: () -> Unit,
    onClose: () -> Unit,
) {
    TachiMenuItem(
        text = { Text(text = stringResource(label)) },
        onClick = {
            onClose()
            onClick()
        },
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun DetailsList(
    details: ExtensionDetails,
    state: ExtensionDetailsUiState,
    onEvent: (ExtensionDetailsEvent) -> Unit,
    onSourceSettingsClick: (sourceId: Long, name: String) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().testTag(EXTENSION_DETAILS_LIST_TAG),
    ) {
        item(key = "header", contentType = "header") {
            ExtensionDetailsHeader(
                details = details,
                step = state.step,
                onUpdate = { onEvent(ExtensionDetailsEvent.UpdateClicked) },
                onUpdateCancel = { onEvent(ExtensionDetailsEvent.UpdateCancelled) },
                onTrust = { onEvent(ExtensionDetailsEvent.TrustClicked) },
                onUninstall = { onEvent(ExtensionDetailsEvent.UninstallClicked) },
                onAppInfo = { onEvent(ExtensionDetailsEvent.AppInfoClicked) },
            )
        }

        // J2K puts the switch between the header and the sources, which it pauses as a whole.
        item(key = "incognito", contentType = "incognito") {
            HorizontalDivider()
            ExtensionIncognitoRow(
                isIncognito = state.isIncognito,
                onToggle = { isEnabled -> onEvent(ExtensionDetailsEvent.IncognitoToggled(isEnabled)) },
            )
        }

        if (details.sources.isNotEmpty()) {
            item(key = "sources", contentType = "title") {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.extensions_sources),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = 12.dp),
                )
            }
        }

        items(items = details.sources, key = { source -> source.id }, contentType = { "source" }) { source ->
            ExtensionSourceRow(
                source = source,
                onToggle = { isEnabled -> onEvent(ExtensionDetailsEvent.SourceToggled(source.id, isEnabled)) },
                onSettings = { onSourceSettingsClick(source.id, source.name) },
            )
        }
    }
}

@Composable
private fun UninstallDialog(
    details: ExtensionDetails,
    onEvent: (ExtensionDetailsEvent) -> Unit,
) {
    val confirm = if (details.isShared) R.string.extensions_uninstall else R.string.extensions_remove

    TachiAlertDialog(
        onDismissRequest = { onEvent(ExtensionDetailsEvent.UninstallDismissed) },
        title = { Text(text = stringResource(R.string.extensions_uninstall_title, details.info.name)) },
        text = { Text(text = stringResource(R.string.extensions_uninstall_message)) },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(ExtensionDetailsEvent.UninstallConfirmed) },
                modifier = Modifier.testTag(EXTENSION_UNINSTALL_CONFIRM_TAG),
            ) {
                Text(text = stringResource(confirm))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = { onEvent(ExtensionDetailsEvent.UninstallDismissed) }) {
                Text(text = stringResource(R.string.extensions_cancel))
            }
        },
    )
}
