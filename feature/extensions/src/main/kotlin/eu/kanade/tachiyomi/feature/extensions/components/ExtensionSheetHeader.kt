package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import eu.kanade.tachiyomi.feature.extensions.state.sourceToOpen
import eu.kanade.tachiyomi.feature.extensions.state.worksFrom
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EXTENSION_OPEN_TAG = "extension_open"
const val EXTENSION_SHEET_UPDATE_TAG = "extension_sheet_update"
const val EXTENSION_SHEET_TRUST_TAG = "extension_sheet_trust"

private val IconSize = 52.dp

/** The extension and how much of the library comes from it, what is wrong with it, or how its update is going. */
@Composable
internal fun ExtensionSheetHeader(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    modifier: Modifier = Modifier,
) {
    val step = state.steps[extension.id]
    val warning = warning(extension).takeIf { step?.isWorking != true }
    val colors = MaterialTheme.colorScheme

    Row(
        horizontalArrangement = Arrangement.spacedBy(scaled(14.dp)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(horizontal = TachiTokens.ListHorizontalMargin),
    ) {
        TachiSourceIcon(name = extension.name, url = extension.iconUrl, size = scaled(IconSize))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = extension.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )

            summary(step = step, warning = warning, works = state.worksFrom(extension))?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (warning == null) colors.onSurfaceVariant else colors.error,
                )
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun summary(
    step: InstallStep?,
    warning: Int?,
    works: Int,
): String? =
    when {
        step?.isWorking == true -> stringResource(step.label())
        warning != null -> stringResource(warning)
        works > 0 -> pluralStringResource(id = R.plurals.extensions_works, count = works, works)
        else -> null
    }

/** Opens the extension, and beside it what it waits for: a new version, or the user's trust. */
@Composable
internal fun ExtensionSheetButtons(
    extension: ExtensionInfo,
    state: ExtensionsUiState,
    actions: ExtensionListActions,
    onLeave: (then: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = state.choices.sourceToOpen(extension = extension, locale = state.locale)
    val step = state.steps[extension.id]
    val isUpdatable = extension.state == ExtensionState.HAS_UPDATE || step != null
    val spacing = LocalTachiSpacing.current

    if (source == null && !isUpdatable && extension.state != ExtensionState.UNTRUSTED) return

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = TachiTokens.ListHorizontalMargin)
                .padding(top = spacing.medium, bottom = spacing.small),
    ) {
        if (source != null) {
            TachiFilledButton(
                onClick = { onLeave { actions.onSource(source) } },
                modifier = Modifier.weight(1f).testTag(EXTENSION_OPEN_TAG),
            ) {
                Text(text = stringResource(R.string.extensions_open))
            }
        }

        if (extension.state == ExtensionState.UNTRUSTED) {
            TrustAction(
                onTrust = { actions.onEvent(ExtensionsEvent.Trust(extension)) },
                modifier = Modifier.weight(1f).testTag(EXTENSION_SHEET_TRUST_TAG),
            )
        } else if (isUpdatable) {
            UpdateAction(
                extension = extension,
                step = step,
                onEvent = actions.onEvent,
                modifier = Modifier.weight(1f).testTag(EXTENSION_SHEET_UPDATE_TAG),
            )
        }
    }
}

@Composable
private fun UpdateAction(
    extension: ExtensionInfo,
    step: InstallStep?,
    onEvent: (ExtensionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isWorking = step?.isWorking == true
    val label =
        when {
            isWorking -> UiR.string.ui_cancel
            step == InstallStep.ERROR -> UiR.string.ui_retry
            else -> R.string.extensions_update
        }

    TachiTonalButton(
        onClick = {
            val event =
                if (isWorking) ExtensionsEvent.CancelInstall(extension) else ExtensionsEvent.Install(extension)

            onEvent(event)
        },
        modifier = modifier,
    ) {
        Text(text = stringResource(label))
    }
}

@Composable
private fun TrustAction(
    onTrust: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }

    TachiFilledButton(onClick = { isAsking = true }, modifier = modifier) {
        Text(text = stringResource(R.string.extensions_trust))
    }

    if (isAsking) TrustDialog(onTrust = onTrust, onDismiss = { isAsking = false })
}
