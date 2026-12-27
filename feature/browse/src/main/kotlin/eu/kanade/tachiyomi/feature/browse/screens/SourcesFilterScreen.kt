package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSearchField
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.domain.browse.SourcesFilterRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.SourcesFilterCheckItem
import eu.kanade.tachiyomi.feature.browse.components.SourcesFilterLanguageItem
import eu.kanade.tachiyomi.feature.browse.components.SourcesFilterTopBar
import eu.kanade.tachiyomi.feature.browse.components.languageTitle
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterEvent
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterUiState
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull

const val SOURCES_FILTER_SCREEN_TAG = "sources_filter_screen"
const val SOURCES_FILTER_LIST_TAG = "sources_filter_list"

private val SearchPadding = 8.dp
private val ListBottomPadding = 16.dp
private val GroupGap = 8.dp

@Composable
fun SourcesFilterScreen(
    viewModel: SourcesFilterViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SourcesFilterContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun SourcesFilterContent(
    state: SourcesFilterUiState,
    onEvent: (SourcesFilterEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)
    val latestNotice by rememberUpdatedState(state.notice)

    // The notice is cleared at once so the same toggle can show again; a newer one replaces the snackbar.
    LaunchedEffect(snackbar, resources) {
        snapshotFlow { latestNotice }
            .filterNotNull()
            .collectLatest { notice ->
                latestOnEvent(SourcesFilterEvent.NoticeShown)
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(
                    resources.getQuantityString(
                        if (notice.isEnabled) R.plurals.browse_sources_enabled else R.plurals.browse_sources_disabled,
                        notice.count,
                        notice.count,
                    ),
                )
            }
    }

    TachiScaffold(
        modifier = modifier.testTag(SOURCES_FILTER_SCREEN_TAG),
        topBar = {
            SourcesFilterTopBar(
                sort = state.sort,
                onSortSelect = { sort -> onEvent(SourcesFilterEvent.SortSelected(sort)) },
                onAllToggle = { isEnabled -> onEvent(SourcesFilterEvent.AllToggled(isEnabled)) },
                onBack = onBack,
            )
        },
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TachiSearchField(
                query = state.query,
                onQueryChange = { query -> onEvent(SourcesFilterEvent.QueryChanged(query)) },
                placeholder = stringResource(R.string.browse_search),
                modifier =
                    Modifier
                        .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = scaled(SearchPadding)),
            )

            when {
                state.isLoading -> {
                    DelayedLoadingState(modifier = Modifier.weight(1f))
                }

                state.groups.isEmpty() -> {
                    EmptyState(title = stringResource(R.string.browse_no_sources), modifier = Modifier.weight(1f))
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f).testTag(SOURCES_FILTER_LIST_TAG),
                        contentPadding = PaddingValues(bottom = scaled(ListBottomPadding)),
                    ) {
                        state.groups.forEach { group -> languageGroup(group = group, onEvent = onEvent) }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.languageGroup(
    group: SourcesFilterGroup,
    onEvent: (SourcesFilterEvent) -> Unit,
) {
    val isAllShown = group.isEnabled && group.isAllVisible

    item(key = "language:${group.language}", contentType = "language") {
        SourcesFilterLanguageItem(
            title = languageTitle(group.language),
            isEnabled = group.isEnabled,
            onToggle = { isEnabled ->
                onEvent(SourcesFilterEvent.LanguageToggled(language = group.language, isEnabled = isEnabled))
            },
            modifier =
                Modifier
                    .padding(top = scaled(GroupGap))
                    .tachiCardRow(isFirst = true, isLast = !isAllShown && group.rows.isEmpty()),
        )
    }

    if (isAllShown) {
        item(key = "all:${group.language}", contentType = "source") {
            SourcesFilterCheckItem(
                title = stringResource(R.string.browse_all_sources),
                isChecked = group.isAllChecked,
                onToggle = { isChecked ->
                    onEvent(SourcesFilterEvent.LanguageSourcesToggled(language = group.language, isChecked = isChecked))
                },
                modifier = Modifier.tachiCardRow(isFirst = false, isLast = group.rows.isEmpty()),
            )
        }
    }

    itemsIndexed(
        items = group.rows,
        key = { _, row -> "source:${row.source.id}" },
        contentType = { _, _ -> "source" },
    ) { index, row ->
        SourcesFilterCheckItem(
            title = row.source.name,
            isChecked = row.isChecked,
            onToggle = { isChecked ->
                onEvent(SourcesFilterEvent.SourceToggled(sourceId = row.source.id, isChecked = isChecked))
            },
            modifier = Modifier.tachiCardRow(isFirst = false, isLast = index == group.rows.lastIndex),
        )
    }
}

@Preview
@Composable
private fun SourcesFilterContentPreview() {
    TachiTheme(dynamicColor = false) {
        SourcesFilterContent(
            state =
                SourcesFilterUiState(
                    isLoading = false,
                    groups =
                        listOf(
                            SourcesFilterGroup(
                                language = "en",
                                isEnabled = true,
                                isAllChecked = false,
                                isAllVisible = true,
                                rows =
                                    listOf(
                                        SourcesFilterRow(
                                            source = BrowseSource(id = 1L, name = "MangaDex", language = "en"),
                                            isChecked = true,
                                        ),
                                        SourcesFilterRow(
                                            source = BrowseSource(id = 2L, name = "NovelBin", language = "en"),
                                            isChecked = false,
                                        ),
                                    ),
                            ),
                            SourcesFilterGroup(
                                language = "ja",
                                isEnabled = false,
                                isAllChecked = true,
                                isAllVisible = true,
                                rows = emptyList(),
                            ),
                        ),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
