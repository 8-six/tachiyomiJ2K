package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextToolsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelToolSheet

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

/** The work's highlights by chapter, each opening its passage; a tap on its note area edits it. */
@Composable
internal fun NovelHighlightsPanel(
    tools: NovelTextToolsState,
    onEvent: (NovelReaderEvent) -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val names = tools.contents.associate { entry -> entry.chapterPath to entry.title }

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
            LazyColumn(
                contentPadding =
                    androidx.compose.foundation.layout
                        .PaddingValues(bottom = spacing.large),
            ) {
                items(items = tools.highlights, key = { highlight ->
                    highlight.id ?: highlight.start.toLong()
                }) { highlight ->
                    HighlightRow(
                        highlight = highlight,
                        chapterName = names[highlight.chapterPath] ?: highlight.chapterPath,
                        onOpen = { highlight.id?.let { id -> onEvent(NovelReaderToolEvent.HighlightOpened(id)) } },
                        onEdit = { highlight.id?.let { id -> onEvent(NovelReaderToolEvent.HighlightTapped(id)) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightRow(
    highlight: HighlightRecord,
    chapterName: String,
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
                .clickable(onClick = onOpen)
                .padding(horizontal = spacing.large, vertical = spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(spacing.medium),
    ) {
        Box(
            modifier =
                Modifier
                    .width(COLOR_BAR_WIDTH)
                    .heightIn(min = ROW_MIN_HEIGHT - spacing.medium)
                    .fillMaxHeight()
                    .background(Color(NovelHighlightColor.fromIndex(highlight.color).argb), MaterialTheme.shapes.small),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
            Text(
                text = chapterName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = highlight.text,
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                maxLines = PASSAGE_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    text = note ?: stringResource(R.string.novel_reader_add_note),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = PASSAGE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
