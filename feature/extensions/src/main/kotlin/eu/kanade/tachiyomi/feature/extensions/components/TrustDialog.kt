package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.extensions.R

const val EXTENSION_TRUST_CONFIRM_TAG = "extension_trust_confirm"

/**
 * J2K asks before trusting: a trusted extension runs its own code with the app's access. It offers to uninstall it too,
 * where there is an [onUninstall].
 */
@Composable
internal fun TrustDialog(
    onTrust: () -> Unit,
    onDismiss: () -> Unit,
    onUninstall: (() -> Unit)? = null,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.extensions_trust_title)) },
        text = { Text(text = stringResource(R.string.extensions_trust_warning)) },
        confirmButton = {
            TachiTextButton(
                onClick = {
                    onDismiss()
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
                    onDismiss()
                    onUninstall?.invoke()
                },
            ) {
                val label = if (onUninstall == null) android.R.string.cancel else R.string.extensions_uninstall

                Text(text = stringResource(label))
            }
        },
    )
}
