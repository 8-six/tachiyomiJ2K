package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.browseSectionTitle
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState

const val BROWSE_LIST_TAG = "browse_list"

private val ListBottomPadding = 16.dp

/** The tag of a source's row; a pinned source has a second row with the same tag. */
fun browseSourceTag(sourceId: Long): String = "browse_source_$sourceId"

@Composable
internal fun BrowseBody(
    state: BrowseUiState,
    actions: BrowseListActions,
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

        state.groups.isEmpty() && state.query.isBlank() && state.category.active.isNotEmpty() -> {
            EmptyState(
                title = stringResource(R.string.browse_no_sources),
                message = stringResource(R.string.source_category_empty, state.category.active),
                modifier = modifier.fillMaxSize(),
            )
        }

        state.groups.isEmpty() && state.query.isBlank() -> {
            EmptyState(
                title = stringResource(R.string.browse_no_sources),
                message = stringResource(R.string.browse_no_sources_message),
                modifier = modifier.fillMaxSize(),
            )
        }

        state.groups.isEmpty() -> {
            EmptyState(
                title = stringResource(R.string.browse_no_results),
                modifier = modifier.fillMaxSize(),
                icon = Icons.Default.Search,
            )
        }

        else -> {
            BrowseSourceList(state = state, actions = actions, modifier = modifier)
        }
    }
}

@Composable
private fun BrowseSourceList(
    state: BrowseUiState,
    actions: BrowseListActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag(BROWSE_LIST_TAG),
        contentPadding = PaddingValues(bottom = LocalBottomBarPadding.current + scaled(ListBottomPadding)),
    ) {
        state.groups.forEachIndexed { groupIndex, group ->
            val sectionKey = group.section.key()

            item(key = "header:$sectionKey", contentType = "header") {
                TachiSectionTitle(
                    title = browseSectionTitle(group.section),
                    modifier = Modifier.animateItem(),
                    isFirst = groupIndex == 0,
                )
            }

            itemsIndexed(
                items = group.rows,
                key = { _, row -> "$sectionKey:${row.source.id}" },
                contentType = { _, _ -> "source" },
            ) { index, row ->
                SwipeableSourceItem(
                    row = row,
                    iconUrl = state.icons[row.source.id],
                    actions = actions,
                    modifier =
                        Modifier
                            .animateItem()
                            .tachiCardRow(isFirst = index == 0, isLast = index == group.rows.lastIndex)
                            .testTag(browseSourceTag(row.source.id)),
                )
            }
        }
    }
}

// A source can be listed twice, pinned and in its language, so its row key includes the section.
private fun BrowseSection.key(): String =
    when (this) {
        BrowseSection.Pinned -> "pinned"
        BrowseSection.LastUsed -> "last_used"
        BrowseSection.Local -> "local"
        is BrowseSection.Language -> "language:$code"
        is BrowseSection.Repository -> "repository:${url.orEmpty()}"
    }
