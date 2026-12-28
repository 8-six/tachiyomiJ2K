package eu.kanade.tachiyomi.feature.webview.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.webview.R
import eu.kanade.tachiyomi.core.ui.R as UiR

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
            TachiDestructiveButton(onClick = onConfirm) { Text(stringResource(UiR.string.ui_clear)) }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_cancel)) }
        },
    )
}
