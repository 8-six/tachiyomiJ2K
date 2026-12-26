package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep

const val EXTENSION_ACTION_TAG = "extension_action"
const val EXTENSION_TRUST_CONFIRM_TAG = "extension_trust_confirm"

private val RingSize = 36.dp

/**
 * J2K's trailing control: the install or update button, Trust for an untrusted extension, Retry after a failed
 * install, and the step while one runs, with a ring around the button that cancels it.
 */
@Suppress("LongParameterList") // The extension, its step, the button's three actions and its private label.
@Composable
internal fun ExtensionAction(
    extension: ExtensionInfo,
    step: InstallStep?,
    onInstall: () -> Unit,
    onTrust: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isInstallingPrivately: Boolean = false,
    onUninstall: (() -> Unit)? = null,
) {
    val tagged = modifier.testTag(EXTENSION_ACTION_TAG)

    when {
        step != null && step.isWorking -> {
            StepProgress(step = step, onCancel = onCancel, modifier = tagged)
        }

        step == InstallStep.ERROR -> {
            TachiOutlinedButton(onClick = onInstall, modifier = tagged) {
                Text(text = stringResource(R.string.extensions_retry))
            }
        }

        extension.loadError != null -> {
            FailedButtons(extension = extension, onUpdate = onInstall, onUninstall = onUninstall, modifier = tagged)
        }

        extension.state == ExtensionState.UNTRUSTED -> {
            TrustButton(onTrust = onTrust, onUninstall = onUninstall, modifier = tagged)
        }

        extension.state == ExtensionState.HAS_UPDATE -> {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_update_24dp),
                contentDescription = stringResource(R.string.extensions_update),
                onClick = onInstall,
                modifier = tagged,
            )
        }

        extension.state == ExtensionState.AVAILABLE -> {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_file_download_24dp),
                contentDescription =
                    stringResource(
                        if (isInstallingPrivately) R.string.extensions_add else R.string.extensions_install,
                    ),
                onClick = onInstall,
                modifier = tagged,
            )
        }

        else -> {}
    }
}

// One that did not load can be replaced or removed, never used.
@Composable
private fun FailedButtons(
    extension: ExtensionInfo,
    onUpdate: () -> Unit,
    onUninstall: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        if (extension.state == ExtensionState.HAS_UPDATE) {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_update_24dp),
                contentDescription = stringResource(R.string.extensions_update),
                onClick = onUpdate,
            )
        }

        if (onUninstall != null) {
            TachiOutlinedButton(onClick = onUninstall) {
                Text(text = stringResource(R.string.extensions_uninstall))
            }
        }
    }
}

// J2K asks before trusting: a trusted extension runs its own code with the app's access. It offers to uninstall it too.
@Composable
private fun TrustButton(
    onTrust: () -> Unit,
    onUninstall: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }

    TachiOutlinedButton(onClick = { isAsking = true }, modifier = modifier) {
        Text(text = stringResource(R.string.extensions_trust))
    }

    if (isAsking) {
        TachiAlertDialog(
            onDismissRequest = { isAsking = false },
            title = { Text(text = stringResource(R.string.extensions_trust_title)) },
            text = { Text(text = stringResource(R.string.extensions_trust_warning)) },
            confirmButton = {
                TachiTextButton(
                    onClick = {
                        isAsking = false
                        onTrust()
                    },
                    modifier = Modifier.testTag(EXTENSION_TRUST_CONFIRM_TAG),
                ) {
                    Text(text = stringResource(R.string.extensions_trust))
                }
            },
            dismissButton = {
                TachiTextButton(
                    onClick = {
                        isAsking = false
                        onUninstall?.invoke()
                    },
                ) {
                    Text(
                        text =
                            stringResource(
                                if (onUninstall == null) android.R.string.cancel else R.string.extensions_uninstall,
                            ),
                    )
                }
            },
        )
    }
}

@Composable
private fun StepProgress(
    step: InstallStep,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(scaled(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(step.label()),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Box(contentAlignment = Alignment.Center) {
            TachiLoadingIndicator(modifier = Modifier.size(RingSize))
            TachiIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.extensions_cancel),
                onClick = onCancel,
            )
        }
    }
}

private fun InstallStep.label(): Int =
    when (this) {
        InstallStep.DOWNLOADING -> R.string.extensions_downloading
        InstallStep.INSTALLING, InstallStep.INSTALLED -> R.string.extensions_installing
        InstallStep.PENDING, InstallStep.ERROR -> R.string.extensions_pending
    }
