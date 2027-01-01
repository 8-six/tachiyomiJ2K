package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.sourceToOpen

/**
 * The row of an extension in any of the lists. A press installs one of the catalogue and opens the source of one on the
 * device, or its details when it has no source to open.
 */
@Composable
internal fun ListedExtension(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    modifier: Modifier = Modifier,
) {
    val isAvailable = extension.state == ExtensionState.AVAILABLE
    val source = state.choices.sourceToOpen(extension = extension, locale = state.locale)

    val install = { actions.onEvent(ExtensionsEvent.Install(extension)) }
    val details = { actions.onEvent(ExtensionsEvent.DetailsOpened(extension)) }
    val open = { if (source == null) details() else actions.onSource(source) }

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
        onDetails = details.takeUnless { isAvailable },
        onUninstall = { actions.onEvent(ExtensionsEvent.UninstallClicked(extension)) }.takeUnless { isAvailable },
        onWebsiteClick = extension.websiteUrl?.let { url -> { actions.onWebsite(url, extension.name, null) } },
    )
}
