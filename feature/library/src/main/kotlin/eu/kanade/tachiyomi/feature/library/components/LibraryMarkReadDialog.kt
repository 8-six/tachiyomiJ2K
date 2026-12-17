package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

private const val STACK_COVERS = 5
private val CoverWidth = 100.dp
private val CoverHeight = 150.dp
private val CoverOverlap = (-50).dp
private val CoverShadow = 4.dp
private val StackSpacing = 16.dp

/**
 * J2K's confirmation before a selection read mark: the picked covers stacked over "Mark all chapters
 * as read?". The mark itself still offers Undo afterwards.
 */
@Composable
internal fun LibraryMarkReadDialog(
    isRead: Boolean,
    covers: LibraryCovers,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(StackSpacing)) {
                CoverStack(covers = covers)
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

@Composable
private fun CoverStack(covers: LibraryCovers) {
    val shown = covers.items.take(STACK_COVERS)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CoverOverlap, Alignment.CenterHorizontally),
    ) {
        shown.forEachIndexed { index, entry ->
            CoverImage(
                model = coverModel(entry),
                contentDescription = entry.title,
                modifier =
                    Modifier
                        .zIndex((shown.size - index).toFloat())
                        .shadow(elevation = CoverShadow, shape = MaterialTheme.shapes.medium)
                        .size(width = CoverWidth, height = CoverHeight),
            )
        }
    }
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
            onConfirm = {},
            onDismiss = {},
        )
    }
}
