package eu.kanade.tachiyomi.feature.downloads.overlays

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.downloads.R

@Composable
internal fun StorageDeleteDialog(
    count: Int,
    sizeText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.storage_delete_title)) },
        text = {
            Text(
                text =
                    pluralStringResource(
                        id = R.plurals.storage_delete_message,
                        count = count,
                        formatArgs = arrayOf<Any>(count, sizeText),
                    ),
            )
        },
        confirmButton = {
            TachiDestructiveButton(onClick = onConfirm) { Text(text = stringResource(R.string.storage_delete)) }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(R.string.storage_cancel)) }
        },
        modifier = modifier,
    )
}
