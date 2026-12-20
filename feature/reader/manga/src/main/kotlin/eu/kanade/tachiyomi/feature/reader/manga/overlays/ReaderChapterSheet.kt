package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.feature.reader.manga.R

private const val READ_ALPHA = 0.5f

/**
 * J2K's chapter list in the reader: every chapter of the session, the open one in bold, a tap opens a chapter and the
 * bookmark button toggles its bookmark.
 */
@Suppress("CognitiveComplexMethod", "LongMethod", "UnstableCollections") // One sheet with its row.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderChapterSheet(
    chapters: List<Chapter>,
    currentPath: String,
    onPick: (String) -> Unit,
    onBookmark: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = chapters.indexOfFirst { it.path == currentPath }.coerceAtLeast(0)
    // The open chapter sits a few rows from the top, as J2K scrolls its list to it.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (current - 2).coerceAtLeast(0))

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(state = listState) {
            items(chapters, key = { it.path }) { chapter ->
                val isCurrent = chapter.path == currentPath
                val color =
                    MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (chapter.isRead && !isCurrent) READ_ALPHA else 1f,
                    )

                ListItem(
                    supportingContent =
                        chapter.scanlator?.takeIf { it.isNotBlank() }?.let { scanlator ->
                            { Text(text = scanlator, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        },
                    trailingContent = {
                        IconToggleButton(
                            checked = chapter.isBookmarked,
                            onCheckedChange = { onBookmark(chapter.path) },
                        ) {
                            Icon(
                                painter =
                                    painterResource(
                                        if (chapter.isBookmarked) {
                                            R.drawable.ic_bookmark_24dp
                                        } else {
                                            R.drawable.ic_bookmark_border_24dp
                                        },
                                    ),
                                contentDescription =
                                    stringResource(
                                        if (chapter.isBookmarked) {
                                            R.string.manga_reader_remove_bookmark
                                        } else {
                                            R.string.manga_reader_bookmark
                                        },
                                    ),
                            )
                        }
                    },
                    colors =
                        if (isCurrent) {
                            ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        } else {
                            ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        },
                    modifier = Modifier.clickable { onPick(chapter.path) },
                ) {
                    Text(
                        text = chapter.title,
                        color = color,
                        fontWeight = if (isCurrent) FontWeight.Bold else null,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
