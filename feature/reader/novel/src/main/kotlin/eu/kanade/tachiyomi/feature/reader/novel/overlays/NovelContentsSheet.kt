package eu.kanade.tachiyomi.feature.reader.novel.overlays

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextToolsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTocEntry
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTocTitle
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelToolSheet

private const val READ_ALPHA = 0.6f
private const val TITLE_LINES = 2
private val ENTRY_MIN_HEIGHT = 48.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NovelContentsSheet(
    tools: NovelTextToolsState,
    currentChapterPath: String,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiModalBottomSheet(
        onDismissRequest = { onEvent(NovelReaderToolEvent.SheetChanged(NovelToolSheet.NONE)) },
        modifier = modifier,
    ) {
        NovelContentsPanel(tools = tools, currentChapterPath = currentChapterPath, onEvent = onEvent)
    }
}

/** The chapters of the work in reading order; the one being read is marked and shown first. */
@Composable
internal fun NovelContentsPanel(
    tools: NovelTextToolsState,
    currentChapterPath: String,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contents = tools.contents
    val spacing = LocalTachiSpacing.current
    val current = contents.indexOfFirst { entry -> entry.chapterPath == currentChapterPath }.coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = current)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.novel_reader_contents),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = spacing.large, vertical = spacing.small),
        )
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = spacing.large)) {
            itemsIndexed(items = contents, key = { _, entry -> entry.chapterPath }) { index, entry ->
                ContentsEntry(
                    entry = entry,
                    number = index + 1,
                    isCurrent = index == current && entry.chapterPath == currentChapterPath,
                    onClick = { onEvent(NovelReaderToolEvent.ContentsEntrySelected(entry.chapterPath)) },
                )
            }
        }
    }
}

// A chapter with only a file name or a path for a name, and no heading read yet, is numbered instead.
@Composable
private fun ContentsEntry(
    entry: NovelTocEntry,
    number: Int,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val title = remember(entry) { NovelTocTitle.resolve(entry) }
    val typography = MaterialTheme.typography

    val names = MaterialTheme.colorScheme
    // J2K dims what was read; the chapter being read stands out.
    val color =
        when {
            isCurrent -> names.primary
            entry.isRead -> names.onSurfaceVariant.copy(alpha = READ_ALPHA)
            else -> names.onSurface
        }

    val released =
        entry.dateUpload.takeIf { it > 0 }?.let { millis -> DateUtils.getRelativeTimeSpanString(millis).toString() }

    val details = listOfNotNull(released, entry.scanlator?.ifBlank { null }).joinToString(" • ")

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = ENTRY_MIN_HEIGHT)
                .semantics(mergeDescendants = true) { selected = isCurrent }
                .clickable(onClick = onClick)
                .padding(horizontal = spacing.large, vertical = spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.medium),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.title ?: stringResource(R.string.novel_reader_contents_chapter, number),
                style = typography.bodyLarge,
                fontWeight = if (isCurrent) FontWeight.Bold else null,
                color = color,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            title.supporting?.let { supporting ->
                Text(text = supporting, style = typography.bodyMedium, color = color)
            }

            if (details.isNotEmpty()) Text(text = details, style = typography.bodySmall, color = color)
        }

        if (entry.isBookmarked) {
            Icon(
                painter = painterResource(R.drawable.ic_novel_bookmark_24dp),
                contentDescription = stringResource(R.string.novel_reader_bookmarked),
                tint = if (entry.bookmarkColor == 0) names.primary else Color(entry.bookmarkColor),
            )
        }
    }
}
