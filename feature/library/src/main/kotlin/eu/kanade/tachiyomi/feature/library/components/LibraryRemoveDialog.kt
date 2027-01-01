package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/** Asks before the picked works leave the library, which also deletes their downloads. */
@Composable
internal fun LibraryRemoveDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(pluralStringResource(R.plurals.library_remove_title, count, count)) },
        text = { Text(stringResource(R.string.library_remove_message)) },
        confirmButton = { TachiTextButton(onClick = onConfirm) { Text(stringResource(UiR.string.ui_remove)) } },
        dismissButton = { TachiTextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_cancel)) } },
    )
}

/** Asks before the downloads of the picked works are deleted; the works stay in the library. */
@Composable
internal fun LibraryDownloadsDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(pluralStringResource(R.plurals.library_remove_downloads_title, count, count)) },
        confirmButton = { TachiTextButton(onClick = onConfirm) { Text(stringResource(UiR.string.ui_delete)) } },
        dismissButton = { TachiTextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_cancel)) } },
    )
}

@Preview(widthDp = 360)
@Composable
private fun LibraryRemoveDialogPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryRemoveDialog(count = 2, onConfirm = {}, onDismiss = {})
    }
}
