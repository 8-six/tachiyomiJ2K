package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextToolsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelToolSheet

private const val NOTE_LINES = 2
private const val PASSAGE_LINES = 4
private val COLOR_BAR_WIDTH = 4.dp
private val ROW_MIN_HEIGHT = 56.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NovelHighlightsSheet(
    tools: NovelTextToolsState,
    onEvent: (NovelReaderEvent) -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiModalBottomSheet(
        onDismissRequest = { onEvent(NovelReaderToolEvent.SheetChanged(NovelToolSheet.NONE)) },
        modifier = modifier,
    ) {
        NovelHighlightsPanel(tools = tools, onEvent = onEvent, onExport = onExport)
    }
}

/** J2K's list: the work's highlights under their chapters' names, each opening its passage. */
@Composable
internal fun NovelHighlightsPanel(
    tools: NovelTextToolsState,
    onEvent: (NovelReaderEvent) -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.novel_reader_highlights),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onExport, enabled = tools.highlights.isNotEmpty()) {
                Text(text = stringResource(R.string.novel_reader_export_markdown))
            }
        }

        if (tools.highlights.isEmpty()) {
            Text(
                text = stringResource(R.string.novel_reader_highlights_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(spacing.large),
            )
        } else {
            ChapterHighlights(tools = tools, onEvent = onEvent)
        }
    }
}

// J2K's order: the book's chapters, each name once over its highlights.
@Composable
private fun ChapterHighlights(
    tools: NovelTextToolsState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val names = tools.contents.associate { entry -> entry.chapterPath to entry.title }
    // A chapter the contents don't name yet goes last.
    val order = tools.contents.withIndex().associate { (index, entry) -> entry.chapterPath to index }
    val chapters =
        tools.highlights
            .groupBy { highlight -> highlight.chapterPath }
            .toList()
            .sortedBy { (path, _) -> order[path] ?: Int.MAX_VALUE }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = spacing.large),
    ) {
        chapters.forEach { (path, highlights) ->
            item(key = path, contentType = "chapter") {
                Text(
                    text = names[path] ?: path,
                    modifier =
                        Modifier
                            .padding(start = spacing.large, top = spacing.medium, end = spacing.large)
                            .semantics { heading() },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            items(items = highlights, key = { highlight -> highlight.id ?: "$path:${highlight.start}" }) { highlight ->
                HighlightRow(
                    highlight = highlight,
                    onOpen = { highlight.id?.let { id -> onEvent(NovelReaderToolEvent.HighlightOpened(id)) } },
                    onEdit = { highlight.id?.let { id -> onEvent(NovelReaderToolEvent.HighlightTapped(id)) } },
                )
            }
        }
    }
}

@Composable
private fun HighlightRow(
    highlight: HighlightRecord,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val note = highlight.note

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_MIN_HEIGHT)
                .height(IntrinsicSize.Min)
                .clickable(onClick = onOpen)
                .padding(start = spacing.large, top = spacing.small, end = spacing.small, bottom = spacing.small),
        horizontalArrangement = Arrangement.spacedBy(spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .width(COLOR_BAR_WIDTH)
                    .fillMaxHeight()
                    .background(Color(NovelHighlightColor.fromIndex(highlight.color).argb), MaterialTheme.shapes.small),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
            Text(
                text = highlight.text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = PASSAGE_LINES,
                overflow = TextOverflow.Ellipsis,
            )

            if (!note.isNullOrBlank()) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = NOTE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        TachiIconButton(
            icon = Icons.Filled.Edit,
            contentDescription = stringResource(R.string.novel_reader_edit_highlight),
            onClick = onEdit,
        )
    }
}
