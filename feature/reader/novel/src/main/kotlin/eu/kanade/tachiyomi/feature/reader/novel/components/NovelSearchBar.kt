package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelSearchState

const val NOVEL_SEARCH_FIELD_TAG = "novel_search_field"

/** Search in the chapter: the query, the shown match out of all, and the buttons to move between matches. */
@Composable
internal fun NovelSearchBar(
    search: NovelSearchState,
    text: String,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val focus = remember { FocusRequester() }
    val hasMatches = search.matches.isNotEmpty()

    LaunchedEffect(focus) {
        // The field can take focus once it has been placed.
        withFrameNanos { }
        focus.requestFocus()
    }

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        ) {
            TextField(
                value = search.query,
                onValueChange = { query -> onEvent(NovelReaderToolEvent.SearchQueryChanged(query)) },
                modifier = Modifier.weight(1f).focusRequester(focus).testTag(NOVEL_SEARCH_FIELD_TAG),
                placeholder = { Text(text = stringResource(R.string.novel_reader_search)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onEvent(NovelReaderToolEvent.SearchNext) }),
                colors =
                    TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                    ),
            )
            SearchCount(search = search)
            SearchListButton(search = search, text = text, onEvent = onEvent)
            TachiIconButton(
                icon = Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(R.string.novel_reader_search_previous),
                onClick = { onEvent(NovelReaderToolEvent.SearchPrevious) },
                enabled = hasMatches,
            )
            TachiIconButton(
                icon = Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.novel_reader_search_next),
                onClick = { onEvent(NovelReaderToolEvent.SearchNext) },
                enabled = hasMatches,
            )
            TachiIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.novel_reader_search_close),
                onClick = { onEvent(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = false)) },
            )
        }
    }
}

// The list of every match opens over the reader; its button and sheet live together.
@Composable
private fun SearchListButton(
    search: NovelSearchState,
    text: String,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    var isListOpen by rememberSaveable { mutableStateOf(false) }
    val hasMatches = search.matches.isNotEmpty()

    TachiIconButton(
        icon = Icons.AutoMirrored.Filled.List,
        contentDescription = stringResource(R.string.novel_reader_search_list),
        onClick = { isListOpen = true },
        enabled = hasMatches,
    )

    if (isListOpen && hasMatches) {
        NovelSearchResultsSheet(
            search = search,
            text = text,
            onPick = { index ->
                isListOpen = false
                onEvent(NovelReaderToolEvent.SearchResultPicked(index))
            },
            onDismiss = { isListOpen = false },
        )
    }
}

@Composable
private fun SearchCount(search: NovelSearchState) {
    val label =
        when {
            search.query.isBlank() -> null
            search.matches.isEmpty() -> stringResource(R.string.novel_reader_search_none)
            else -> stringResource(R.string.novel_reader_search_count, search.index + 1, search.matches.size)
        }

    if (label != null) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
