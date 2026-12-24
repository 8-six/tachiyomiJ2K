package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState

private const val READ_ALPHA = 0.5f

@Suppress("CognitiveComplexMethod", "LongMethod", "UnstableCollections") // One sheet with its row.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderChapterSheet(
    chapters: List<Chapter>,
    currentPath: String,
    onPick: (String) -> Unit,
    onBookmark: (path: String, color: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = chapters.indexOfFirst { it.path == currentPath }.coerceAtLeast(0)
    // The open chapter sits a few rows from the top, as J2K scrolls its list to it.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (current - 2).coerceAtLeast(0))

    TachiModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(state = listState) {
            items(chapters, key = { it.path }) { chapter ->
                val isCurrent = chapter.path == currentPath
                val color =
                    MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (chapter.isRead && !isCurrent) READ_ALPHA else 1f,
                    )

                TachiListItem(
                    supportingContent =
                        chapter.scanlator?.takeIf { it.isNotBlank() }?.let { scanlator ->
                            { Text(text = scanlator, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        },
                    trailingContent = {
                        ReaderBookmarkButton(
                            isBookmarked = chapter.isBookmarked,
                            color = chapter.bookmarkColor,
                            onToggle = { onBookmark(chapter.path, null) },
                            onPickColor = { color -> onBookmark(chapter.path, color) },
                        )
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

/** The chapter list sheet while it is open, with its picks sent as reader events. */
@Composable
internal fun ChapterListSlot(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    if (!state.isChapterListVisible) return

    ReaderChapterSheet(
        chapters = state.chapterList,
        currentPath = state.currentChapterPath,
        onPick = { path -> onEvent(MangaReaderEvent.ChapterPicked(path)) },
        onBookmark = { path, color ->
            onEvent(
                if (color == null) {
                    MangaReaderEvent.ChapterBookmarkToggled(path)
                } else {
                    MangaReaderEvent.ChapterBookmarkColored(path, color)
                },
            )
        },
        onDismiss = { onEvent(MangaReaderEvent.ChapterListVisibilityChanged(isVisible = false)) },
    )
}
