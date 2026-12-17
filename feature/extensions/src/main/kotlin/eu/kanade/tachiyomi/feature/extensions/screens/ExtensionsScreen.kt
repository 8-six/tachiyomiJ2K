package eu.kanade.tachiyomi.feature.extensions.screens

import android.content.res.Resources
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionRow
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionSectionHeader
import eu.kanade.tachiyomi.feature.extensions.components.ExtensionsTopBar
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsMessage
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsViewModel

const val EXTENSIONS_LIST_TAG = "extensions_list"

@Composable
fun ExtensionsScreen(
    viewModel: ExtensionsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ExtensionsContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun ExtensionsContent(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(state.message) {
        val message = state.message

        if (message != null) {
            latestOnEvent(ExtensionsEvent.MessageShown)
            snackbar.showSnackbar(message.text(resources))
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { ExtensionsTopBar(state = state, onEvent = onEvent, onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.isLoading -> {
                LoadingState(modifier = Modifier.fillMaxSize().padding(padding))
            }

            state.isEmpty -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.extensions_empty),
                        icon = ImageVector.vectorResource(R.drawable.ic_file_download_24dp),
                    )
                }
            }

            else -> {
                ExtensionsList(state = state, onEvent = onEvent, contentPadding = padding)
            }
        }
    }
}

@Composable
private fun ExtensionsList(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().testTag(EXTENSIONS_LIST_TAG),
    ) {
        state.sections.forEach { section ->
            item(key = section.key, contentType = "header") {
                ExtensionSectionHeader(
                    section = section,
                    onUpdateAll = { onEvent(ExtensionsEvent.UpdateAll) },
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
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

private fun ExtensionsMessage.text(resources: Resources): String =
    when (this) {
        is ExtensionsMessage.RepositoriesFailed -> {
            resources.getQuantityString(R.plurals.extensions_repositories_failed, count, count)
        }

        is ExtensionsMessage.InstallFailed -> {
            resources.getString(R.string.extensions_install_failed, name)
        }

        is ExtensionsMessage.TrustFailed -> {
            resources.getString(R.string.extensions_trust_failed, name)
        }
    }
