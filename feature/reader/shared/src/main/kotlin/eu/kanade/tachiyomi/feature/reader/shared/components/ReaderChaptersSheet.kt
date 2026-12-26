package eu.kanade.tachiyomi.feature.reader.shared.components

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.feature.reader.shared.R

private const val READ_ALPHA = 0.5f

// The rows left above the open chapter when the list opens, as J2K scrolls its list to it.
private const val ROWS_ABOVE = 2

// The room an icon button keeps around its icon, so the icon lines up with the sheet's edge.
private val IconInset = 12.dp

/** J2K's chapter list over the reader: a tap opens a chapter, and its bookmark is set in place. */
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
fun ReaderChaptersSheet(
    chapters: List<ReaderChapterItem>,
    currentPath: String,
    onPick: (path: String) -> Unit,
    onBookmark: (path: String, color: Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    ReaderSheet(onDismiss = onDismiss) {
        ReaderChaptersPanel(
            chapters = chapters,
            currentPath = currentPath,
            onPick = onPick,
            onBookmark = onBookmark,
        )
    }
}

/** What [ReaderChaptersSheet] holds. [onBookmark] gets the colour picked, or null to turn the bookmark on or off. */
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
fun ReaderChaptersPanel(
    chapters: List<ReaderChapterItem>,
    currentPath: String,
    onPick: (path: String) -> Unit,
    onBookmark: (path: String, color: Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = chapters.indexOfFirst { chapter -> chapter.path == currentPath }.coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (current - ROWS_ABOVE).coerceAtLeast(0))
    val spacing = LocalTachiSpacing.current

    Column(modifier = modifier.fillMaxWidth()) {
        TachiSheetHeader(title = stringResource(R.string.reader_chapters), edge = spacing.large)
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = spacing.large)) {
            itemsIndexed(items = chapters, key = { _, chapter -> chapter.path }) { index, chapter ->
                ChapterRow(
                    chapter = chapter,
                    title = chapter.title ?: stringResource(R.string.reader_chapter_numbered, index + 1),
                    isCurrent = chapter.path == currentPath,
                    onPick = { onPick(chapter.path) },
                    onBookmark = { color -> onBookmark(chapter.path, color) },
                )
            }
        }
    }
}

@Composable
private fun ChapterRow(
    chapter: ReaderChapterItem,
    title: String,
    isCurrent: Boolean,
    onPick: () -> Unit,
    onBookmark: (color: Int?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val edge = LocalTachiSpacing.current.large
    val alpha = if (chapter.isRead && !isCurrent) READ_ALPHA else 1f
    val details = chapter.details()
    val supporting: @Composable () -> Unit = {
        Text(
            text = details,
            color = scheme.onSurfaceVariant.copy(alpha = alpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    TachiListItem(
        modifier = Modifier.semantics { selected = isCurrent }.clickable(onClick = onPick),
        supportingContent = supporting.takeIf { details.isNotEmpty() },
        trailingContent = {
            ReaderBookmarkButton(
                isBookmarked = chapter.isBookmarked,
                color = chapter.bookmarkColor,
                onToggle = { onBookmark(null) },
                onPickColor = { color -> onBookmark(color) },
            )
        },
        colors =
            ListItemDefaults.colors(
                containerColor = if (isCurrent) scheme.secondaryContainer else Color.Transparent,
            ),
        startEdge = edge,
        endEdge = (edge - IconInset).coerceAtLeast(0.dp),
    ) {
        Text(
            text = title,
            color = scheme.onSurface.copy(alpha = alpha),
            fontWeight = if (isCurrent) FontWeight.Bold else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun ReaderChapterItem.details(): String {
    val released =
        dateUpload.takeIf { it > 0 }?.let { millis -> DateUtils.getRelativeTimeSpanString(millis).toString() }

    // A local file has no scanlator: its name stands there, which is often the heading again.
    val group = scanlator?.takeUnless { name -> name.isBlank() || name.equals(heading ?: title, ignoreCase = true) }

    return listOfNotNull(released, heading, group).joinToString(" • ")
}
