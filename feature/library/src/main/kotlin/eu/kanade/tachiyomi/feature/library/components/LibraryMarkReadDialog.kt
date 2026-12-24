package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

/**
 * J2K's confirmation before a selection read mark: the question and the picked covers
 * stacked under it. The mark itself still offers Undo afterwards.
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
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            val title = if (isRead) R.plurals.library_mark_read_title else R.plurals.library_mark_unread_title

            Text(text = pluralStringResource(title, count, count))
        },
        // The title already asks J2K's one question; the covers show what it is about.
        text = { LibraryCoverStack(covers = covers) },
        confirmButton = {
            TachiTextButton(onClick = onConfirm) {
                Text(stringResource(if (isRead) R.string.library_mark_as_read else R.string.library_mark_as_unread))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) {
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
