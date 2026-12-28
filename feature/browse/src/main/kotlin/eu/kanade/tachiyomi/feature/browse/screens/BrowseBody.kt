package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiGlobalSearchRow
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.browseSectionTitle
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState

const val BROWSE_LIST_TAG = "browse_list"
const val BROWSE_LANGUAGES_TAG = "browse_languages"

private val ListBottomPadding = 16.dp
private val HintRoom = 8.dp

/** The tag of a source's row, or of the title over its covers. */
fun browseSourceTag(sourceId: Long): String = "browse_source_$sourceId"

/** The sources; while something is typed, the search for it in all of them comes first, as in the library. */
@Composable
internal fun BrowseBody(
    state: BrowseUiState,
    actions: BrowseListActions,
    onLanguagesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val query = state.query.trim()

    Column(modifier = modifier.fillMaxSize()) {
        if (query.isNotEmpty() && actions.onGlobalSearch != null) {
            TachiGlobalSearchRow(query = query, onClick = { actions.onGlobalSearch(query) })
        }

        BrowseSources(
            state = state,
            actions = actions,
            onLanguagesClick = onLanguagesClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BrowseSources(
    state: BrowseUiState,
    actions: BrowseListActions,
    onLanguagesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> {
            DelayedLoadingState(modifier = modifier.fillMaxSize())
        }

        state.hasError -> {
            ErrorState(
                title = stringResource(R.string.browse_error),
                onRetry = { actions.onEvent(BrowseEvent.Retried) },
                modifier = modifier.fillMaxSize(),
            )
        }

        state.isEmpty && !state.isSearching && state.category.active.isNotEmpty() -> {
            EmptyState(
                title = stringResource(R.string.browse_no_sources),
                message = stringResource(R.string.source_category_empty, state.category.active),
                modifier = modifier.fillMaxSize(),
            )
        }

        state.isEmpty && !state.isSearching -> {
            EmptyState(
                title = stringResource(R.string.browse_no_sources),
                message = stringResource(R.string.browse_no_sources_message),
                modifier = modifier.fillMaxSize(),
            )
        }

        state.isEmpty -> {
            EmptyState(
                title = stringResource(R.string.browse_no_results),
                modifier = modifier.fillMaxSize(),
                icon = Icons.Default.Search,
            )
        }

        else -> {
            BrowsePages(
                state = state,
                actions = actions,
                onLanguagesClick = onLanguagesClick,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun BrowsePages(
    state: BrowseUiState,
    actions: BrowseListActions,
    onLanguagesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val page = rememberLazyListState()
    // Each text typed shows its matches from the first one, and leaving the search goes back to where the page was.
    val matches = remember(state.query) { LazyListState() }

    BrowseSourceList(
        state = state,
        actions = actions,
        onLanguagesClick = onLanguagesClick,
        listState = if (state.isSearching) matches else page,
        modifier = modifier,
    )
}

@Composable
private fun BrowseSourceList(
    state: BrowseUiState,
    actions: BrowseListActions,
    onLanguagesClick: () -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag(BROWSE_LIST_TAG),
        contentPadding = PaddingValues(bottom = LocalBottomBarPadding.current + scaled(ListBottomPadding)),
    ) {
        if (state.pinned.isEmpty() && !state.isSearching) {
            item(key = "pin_hint", contentType = "hint") { PinHint(modifier = tachiRowMotion()) }
        }

        items(
            items = state.pinned,
            key = { row -> "pinned:${row.source.id}" },
            contentType = { "shelf" },
        ) { row ->
            BrowseShelfItem(
                row = row,
                shelf = state.shelves[row.source.id],
                iconUrl = state.icons[row.source.id],
                actions = actions,
                modifier = tachiRowMotion(),
            )
        }

        state.others.forEachIndexed { index, group ->
            sourceGroup(
                group = group,
                state = state,
                actions = actions,
                onLanguagesClick = onLanguagesClick.takeIf { index == 0 && !state.isSearching },
            )
        }
    }
}

private fun LazyListScope.sourceGroup(
    group: BrowseSourceGroup,
    state: BrowseUiState,
    actions: BrowseListActions,
    onLanguagesClick: (() -> Unit)?,
) {
    val sectionKey = group.section.key()

    item(key = "header:$sectionKey", contentType = "header") {
        val all = if (state.pinned.isEmpty()) R.string.browse_sources else R.string.browse_other_sources

        TachiSectionTitle(
            title = browseSectionTitle(section = group.section, all = stringResource(all)),
            modifier = tachiRowMotion(),
            action = onLanguagesClick?.let { open -> { LanguagesButton(onClick = open) } },
        )
    }

    itemsIndexed(
        items = group.rows,
        key = { _, row -> "source:${row.source.id}" },
        contentType = { _, _ -> "source" },
    ) { index, row ->
        SwipeableSourceItem(
            row = row,
            iconUrl = state.icons[row.source.id],
            actions = actions,
            modifier =
                tachiRowMotion()
                    .tachiCardRow(isFirst = index == 0, isLast = index == group.rows.lastIndex)
                    .testTag(browseSourceTag(row.source.id)),
        )
    }
}

@Composable
private fun LanguagesButton(onClick: () -> Unit) {
    TachiTextButton(onClick = onClick, modifier = Modifier.testTag(BROWSE_LANGUAGES_TAG)) {
        Text(text = stringResource(R.string.browse_languages))
    }
}

// The covers are what the page is for, and nothing else says how a source gets them.
@Composable
private fun PinHint(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.browse_pin_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = TachiTokens.CardTextMargin, vertical = scaled(HintRoom)),
    )
}

private fun BrowseSection.key(): String =
    when (this) {
        BrowseSection.All -> "all"
        BrowseSection.Local -> "local"
        is BrowseSection.Repository -> "repository:${url.orEmpty()}"
    }
