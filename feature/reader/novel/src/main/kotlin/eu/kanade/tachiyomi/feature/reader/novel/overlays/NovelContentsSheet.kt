package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextToolsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelToolSheet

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
                val isCurrent = index == current && entry.chapterPath == currentChapterPath

                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrent) FontWeight.Bold else null,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = ENTRY_MIN_HEIGHT)
                            .semantics { selected = isCurrent }
                            .clickable { onEvent(NovelReaderToolEvent.ContentsEntrySelected(entry.chapterPath)) }
                            .padding(horizontal = spacing.large, vertical = spacing.medium),
                )
            }
        }
    }
}
