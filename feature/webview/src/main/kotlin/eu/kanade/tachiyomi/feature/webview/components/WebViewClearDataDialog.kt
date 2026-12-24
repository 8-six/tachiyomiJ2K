package eu.kanade.tachiyomi.feature.webview.components

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.webview.R

/** Clearing signs the user out of the site, so it asks first, naming the site. */
@Composable
internal fun WebViewClearDataDialog(
    host: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiAlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.webview_clear_data_title)) },
        text = { Text(stringResource(R.string.webview_clear_data_message, host)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.webview_clear_data_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.webview_cancel)) }
        },
    )
}
