package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.novel.text.NovelTextSearch
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelSearchState

private val RESULT_MIN_HEIGHT = 56.dp
private const val SNIPPET_LINES = 2

/** J2K's search sheet list: every match of the chapter in its words, a tap going to it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NovelSearchResultsSheet(
    search: NovelSearchState,
    text: String,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        NovelSearchResults(search = search, text = text, onPick = onPick)
    }
}

@Composable
internal fun NovelSearchResults(
    search: NovelSearchState,
    text: String,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val finder = remember(text) { NovelTextSearch(text) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = search.index.coerceAtLeast(0))
    val marked =
        SpanStyle(
            fontWeight = FontWeight.Bold,
            background = MaterialTheme.colorScheme.tertiaryContainer,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text =
                pluralStringResource(
                    id = R.plurals.novel_reader_search_results,
                    count = search.matches.size,
                    search.matches.size,
                ),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = spacing.large, vertical = spacing.small),
        )
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = spacing.large)) {
            itemsIndexed(items = search.matches, key = { _, match -> match.start }) { index, match ->
                val snippet = remember(finder, match) { finder.snippet(match) }

                Text(
                    text =
                        buildAnnotatedString {
                            append(snippet.text.take(snippet.matchStart))
                            withStyle(marked) {
                                append(
                                    snippet.text
                                        .substring(startIndex = snippet.matchStart, endIndex = snippet.matchEnd),
                                )
                            }

                            append(snippet.text.substring(snippet.matchEnd))
                        },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .semantics { selected = index == search.index }
                            .clickable { onPick(index) }
                            .heightIn(min = RESULT_MIN_HEIGHT)
                            .wrapContentHeight()
                            .padding(horizontal = spacing.large, vertical = spacing.small),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = SNIPPET_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
