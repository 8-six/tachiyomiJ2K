package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState

/** The row of an extension in any of the lists. A press installs one of the catalogue and opens one on the device. */
@Composable
internal fun ListedExtension(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    modifier: Modifier = Modifier,
) {
    val isAvailable = extension.state == ExtensionState.AVAILABLE

    val install = { actions.onEvent(ExtensionsEvent.Install(extension)) }
    val open = { actions.onOpen(extension.id) }

    ExtensionRow(
        extension = extension,
        step = state.steps[extension.id],
        onInstall = install,
        onTrust = { actions.onEvent(ExtensionsEvent.Trust(extension)) },
        onCancel = { actions.onEvent(ExtensionsEvent.CancelInstall(extension)) },
        modifier = modifier,
        isInstallingPrivately = state.isInstallingPrivately,
        isShowingLanguage = !isAvailable,
        onClick = if (isAvailable) install else open,
        onUninstall = { actions.onEvent(ExtensionsEvent.UninstallClicked(extension)) }.takeUnless { isAvailable },
        onWebsiteClick = extension.websiteUrl?.let { url -> { actions.onWebsite(url, extension.name) } },
    )
}
