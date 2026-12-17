package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep

const val EXTENSION_ACTION_TAG = "extension_action"

/**
 * J2K's trailing control: the install or update button, Trust for an untrusted extension, Retry after a failed
 * install, and the step with a spinner while one runs.
 */
@Composable
internal fun ExtensionAction(
    extension: ExtensionInfo,
    step: InstallStep?,
    onInstall: () -> Unit,
    onTrust: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tagged = modifier.testTag(EXTENSION_ACTION_TAG)

    when {
        step != null && step.isWorking -> {
            StepProgress(step = step, modifier = tagged)
        }

        step == InstallStep.ERROR -> {
            OutlinedButton(onClick = onInstall, modifier = tagged) {
                Text(text = stringResource(R.string.extensions_retry))
            }
        }

        extension.state == ExtensionState.UNTRUSTED -> {
            OutlinedButton(onClick = onTrust, modifier = tagged) {
                Text(text = stringResource(R.string.extensions_trust))
            }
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
                contentDescription = stringResource(R.string.extensions_install),
                onClick = onInstall,
                modifier = tagged,
            )
        }

        else -> {}
    }
}

@Composable
private fun StepProgress(
    step: InstallStep,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(step.label()),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
    }
}

private fun InstallStep.label(): Int =
    when (this) {
        InstallStep.DOWNLOADING -> R.string.extensions_downloading
        InstallStep.INSTALLING, InstallStep.INSTALLED -> R.string.extensions_installing
        InstallStep.PENDING, InstallStep.ERROR -> R.string.extensions_pending
    }
