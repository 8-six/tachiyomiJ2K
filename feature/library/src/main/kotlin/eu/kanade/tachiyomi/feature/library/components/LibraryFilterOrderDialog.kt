package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterItem
import eu.kanade.tachiyomi.feature.library.state.moved

/** J2K's reorder-filters dialog: every filter group in its current order, moved one step at a time. */
@Suppress("UnstableCollections") // The order comes from the library state and changes with it.
@Composable
internal fun LibraryFilterOrderDialog(
    order: List<LibraryFilterItem>,
    onConfirm: (List<LibraryFilterItem>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var items by remember(order) { mutableStateOf(order) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.library_reorder_filters)) },
        text = {
            Column {
                items.forEachIndexed { index, item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(item.labelRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { items = items.moved(from = index, to = index - 1) },
                            enabled = index > 0,
                            modifier = Modifier.size(TachiTokens.TouchTarget),
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.library_move_up),
                            )
                        }

                        IconButton(
                            onClick = { items = items.moved(from = index, to = index + 1) },
                            enabled = index < items.lastIndex,
                            modifier = Modifier.size(TachiTokens.TouchTarget),
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.library_move_down),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(items) }) {
                Text(text = stringResource(R.string.library_reorder))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.library_edit_cancel))
            }
        },
    )
}

private fun LibraryFilterItem.labelRes(): Int =
    when (this) {
        LibraryFilterItem.UNREAD_PROGRESS -> R.string.library_filter_read_progress
        LibraryFilterItem.UNREAD -> R.string.library_filter_unread
        LibraryFilterItem.DOWNLOADED -> R.string.library_filter_downloaded
        LibraryFilterItem.COMPLETED -> R.string.library_filter_status
        LibraryFilterItem.SERIES_TYPE -> R.string.library_edit_series_type
        LibraryFilterItem.BOOKMARKED -> R.string.library_filter_bookmarked_title
        LibraryFilterItem.TRACKED -> R.string.library_filter_tracking
    }

@Preview(widthDp = 360)
@Composable
private fun FilterOrderDialogPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryFilterOrderDialog(
            order = LibraryFilterItem.DEFAULT_ORDER,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
