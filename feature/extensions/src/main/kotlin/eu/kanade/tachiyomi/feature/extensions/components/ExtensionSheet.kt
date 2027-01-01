package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.isIncognito
import eu.kanade.tachiyomi.feature.extensions.state.isPinned
import kotlinx.coroutines.launch

const val EXTENSION_SHEET_TAG = "extension_sheet"

/** Everything of one extension on the device: where it opens, its sources, what the user chose for it and its end. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExtensionSheet(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    repoName: String?,
    actions: ExtensionListActions,
) {
    val sheet =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()
    val onClose = { actions.onEvent(ExtensionsEvent.DetailsClosed) }

    // The sheet goes down before anything takes its place.
    val onLeave: (() -> Unit) -> Unit = { then ->
        scope.launch {
            sheet.hide()
            onClose()
            then()
        }
    }

    TachiModalBottomSheet(onDismissRequest = onClose, sheetState = sheet) {
        ExtensionSheetContent(
            extension = extension,
            state = state,
            repoName = repoName,
            actions = actions,
            onLeave = onLeave,
        )
    }
}

/** What the sheet holds. What leads out of it goes through [onLeave], which closes it first. */
@Suppress("LongParameterList") // The extension, where it is looked up and the ways out of the sheet.
@Composable
internal fun ExtensionSheetContent(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    repoName: String?,
    actions: ExtensionListActions,
    onLeave: (then: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val onEvent = actions.onEvent

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag(EXTENSION_SHEET_TAG)
                .semantics { paneTitle = extension.name }
                .verticalScroll(rememberScrollState())
                .padding(bottom = spacing.medium),
    ) {
        ExtensionSheetHeader(extension = extension, state = state)
        ExtensionSheetButtons(extension = extension, state = state, actions = actions, onLeave = onLeave)

        if (extension.state == ExtensionState.OBSOLETE && extension.loadError == null) {
            SheetNote(text = stringResource(R.string.extensions_obsolete_warning))
        }

        if (extension.sources.size > 1) {
            SourceSwitches(sources = extension.sources, choices = state.choices, onEvent = onEvent)
            TachiDivider(modifier = Modifier.padding(vertical = spacing.small))
        }

        if (extension.sources.isNotEmpty()) {
            SheetSwitch(
                label = stringResource(R.string.extensions_pin),
                isChecked = state.choices.isPinned(extension),
                onCheckedChange = { isPinned -> onEvent(ExtensionsEvent.PinToggled(extension, isPinned)) },
                modifier = Modifier.testTag(EXTENSION_PIN_TAG),
            )
            SheetSwitch(
                label = stringResource(R.string.extensions_incognito),
                isChecked = state.choices.isIncognito(extension),
                onCheckedChange = { isOn -> onEvent(ExtensionsEvent.IncognitoToggled(extension, isOn)) },
                modifier = Modifier.testTag(EXTENSION_INCOGNITO_TAG),
            )
            SettingsAction(extension = extension, state = state, actions = actions, onLeave = onLeave)
            WebsiteAction(extension = extension, state = state, actions = actions, onLeave = onLeave)
        }

        SheetAction(
            label = stringResource(R.string.extensions_uninstall),
            onClick = { onLeave { onEvent(ExtensionsEvent.UninstallClicked(extension)) } },
            modifier = Modifier.testTag(EXTENSION_UNINSTALL_TAG),
            color = MaterialTheme.colorScheme.error,
        )

        if (extension.versionName.isNotEmpty()) SheetNote(text = version(extension, repoName))
    }
}

@Composable
@ReadOnlyComposable
private fun version(
    extension: ExtensionInfo,
    repoName: String?,
): String =
    if (repoName == null) {
        stringResource(R.string.extensions_version, extension.versionName)
    } else {
        stringResource(R.string.extensions_version_from, extension.versionName, repoName)
    }

@Composable
private fun SheetNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = LocalTachiSpacing.current.small),
    )
}
