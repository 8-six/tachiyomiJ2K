package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiRowStyle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

private val LabelSpacing = 8.dp

/** The selection bar's "Remove" button and J2K's dialog behind it. */
@Composable
internal fun LibraryRemoveAction(
    count: Int,
    onEvent: (LibraryEvent) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    TachiTooltip(label = stringResource(R.string.library_remove)) {
        TachiIconButton(onClick = { isOpen = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_delete_24dp),
                contentDescription = stringResource(R.string.library_remove),
            )
        }
    }

    if (isOpen) {
        LibraryRemoveDialog(
            count = count,
            onConfirm = { isFromLibrary ->
                isOpen = false
                onEvent(LibraryEvent.SelectionRemoved(isFromLibrary = isFromLibrary))
            },
            onDismiss = { isOpen = false },
        )
    }
}

/**
 * J2K's "Remove": the downloads always go, so that row stays checked and disabled; "Remove from
 * library" starts checked and can be left out to clear only the downloads.
 */
@Composable
internal fun LibraryRemoveDialog(
    count: Int,
    onConfirm: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFromLibrary by rememberSaveable { mutableStateOf(true) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = pluralStringResource(R.plurals.library_remove_title, count, count)) },
        text = {
            Column {
                RemoveOptionRow(
                    label = stringResource(R.string.library_remove_downloads),
                    isChecked = true,
                    isEnabled = false,
                    onChange = {},
                )
                RemoveOptionRow(
                    label = stringResource(R.string.library_remove_from_library),
                    isChecked = isFromLibrary,
                    isEnabled = true,
                    onChange = { checked -> isFromLibrary = checked },
                )
            }
        },
        confirmButton = {
            TachiTextButton(onClick = { onConfirm(isFromLibrary) }) {
                Text(text = stringResource(R.string.library_remove))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun RemoveOptionRow(
    label: String,
    isChecked: Boolean,
    isEnabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    TachiCheckRow(
        isChecked = isChecked,
        onCheckedChange = onChange,
        isEnabled = isEnabled,
        style = TachiRowStyle(gap = LabelSpacing),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(widthDp = 360)
@Composable
private fun LibraryRemoveDialogPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryRemoveDialog(count = 2, onConfirm = {}, onDismiss = {})
    }
}
