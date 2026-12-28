package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's "Delete category?": its works stay in the library and fall back to the default category. */
@Composable
internal fun CategoryDeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.library_delete_category)) },
        text = { Text(text = stringResource(R.string.library_delete_category_message)) },
        confirmButton = {
            TachiTextButton(onClick = onConfirm) {
                Text(text = stringResource(UiR.string.ui_delete))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}
