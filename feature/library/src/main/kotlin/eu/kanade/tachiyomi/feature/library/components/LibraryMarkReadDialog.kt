package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

private val StackSpacing = 16.dp

/**
 * J2K's confirmation before a selection read mark: the picked covers stacked over "Mark all chapters
 * as read?". The mark itself still offers Undo afterwards.
 */
@Suppress("LongParameterList") // What is marked, its covers and count, and the two answers.
@Composable
internal fun LibraryMarkReadDialog(
    isRead: Boolean,
    covers: LibraryCovers,
    // The picks, some of which may sit in a collapsed category with no cover to stack.
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            val title = if (isRead) R.plurals.library_mark_read_title else R.plurals.library_mark_unread_title

            Text(text = pluralStringResource(title, count, count))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(StackSpacing)) {
                LibraryCoverStack(covers = covers)
                val question =
                    if (isRead) R.string.library_mark_all_read_question else R.string.library_mark_all_unread_question

                Text(
                    text = stringResource(question),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(if (isRead) R.string.library_mark_as_read else R.string.library_mark_as_unread))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Preview(widthDp = 360)
@Composable
private fun LibraryMarkReadDialogPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryMarkReadDialog(
            isRead = true,
            covers =
                LibraryCovers(
                    listOf("Blue Period", "Frieren").map { title ->
                        LibraryEntryItem(
                            id = null,
                            key = WorkKey(sourceId = 1L, path = "/$title"),
                            title = title,
                            kind = MediaKind.MANGA,
                        )
                    },
                ),
            count = 2,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
