package eu.kanade.tachiyomi.feature.browse.screens

import androidx.activity.compose.BackHandler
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
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiCardDepth
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.domain.browse.SourcesFilterRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.SourcesFilterCheckItem
import eu.kanade.tachiyomi.feature.browse.components.SourcesFilterLanguageItem
import eu.kanade.tachiyomi.feature.browse.components.SourcesFilterTopBar
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterEvent
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterUiState
import eu.kanade.tachiyomi.feature.browse.state.SourcesFilterViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull

const val SOURCES_FILTER_SCREEN_TAG = "sources_filter_screen"
const val SOURCES_FILTER_LIST_TAG = "sources_filter_list"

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

    BackHandler(enabled = state.isSearchOpen) { onEvent(SourcesFilterEvent.SearchClosed) }

    TachiScaffold(
        modifier = modifier.testTag(SOURCES_FILTER_SCREEN_TAG),
        topBar = {
            SourcesFilterTopBar(state = state, onEvent = onEvent, onBack = onBack)
        },
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        val place = Modifier.padding(padding)

        when {
            state.isLoading -> {
                DelayedLoadingState(modifier = place)
            }

            state.groups.isEmpty() -> {
                EmptyState(title = stringResource(R.string.browse_no_sources), modifier = place)
            }

            else -> {
                LanguageList(state = state, onEvent = onEvent, modifier = place)
            }
        }
    }
}

@Composable
private fun LanguageList(
    state: SourcesFilterUiState,
    onEvent: (SourcesFilterEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOpen = { group: SourcesFilterGroup -> state.isSearching || group.language in state.openLanguages }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag(SOURCES_FILTER_LIST_TAG),
        contentPadding = PaddingValues(top = scaled(GroupGap), bottom = scaled(ListBottomPadding)),
    ) {
        state.groups.forEachIndexed { index, group ->
            val isSelfOpen = isOpen(group)

            languageGroup(
                group = group,
                card =
                    LanguageCard(
                        isOpen = isSelfOpen,
                        isFirst = index == 0 || isSelfOpen || isOpen(state.groups[index - 1]),
                        isLast = index == state.groups.lastIndex || isSelfOpen || isOpen(state.groups[index + 1]),
                        hasGapAbove = index > 0,
                    ),
                isSearching = state.isSearching,
                onEvent = onEvent,
            )
        }
    }
}

/** Closed languages share a card; an open one has its own, with its sources. */
private data class LanguageCard(
    val isOpen: Boolean,
    val isFirst: Boolean,
    val isLast: Boolean,
    val hasGapAbove: Boolean,
)

private fun LazyListScope.languageGroup(
    group: SourcesFilterGroup,
    card: LanguageCard,
    isSearching: Boolean,
    onEvent: (SourcesFilterEvent) -> Unit,
) {
    val language = group.language

    item(key = "language:$language", contentType = "language") {
        SourcesFilterLanguageItem(
            group = group,
            isOpen = card.isOpen,
            onOpenChange =
                if (isSearching) {
                    null
                } else {
                    { isOpen -> onEvent(SourcesFilterEvent.LanguageFolded(language = language, isOpen = isOpen)) }
                },
            onToggle = { isEnabled ->
                onEvent(SourcesFilterEvent.LanguageToggled(language = language, isEnabled = isEnabled))
            },
            modifier =
                tachiRowMotion()
                    .padding(top = if (card.isFirst && card.hasGapAbove) scaled(GroupGap) else 0.dp)
                    .tachiCardRow(isFirst = card.isFirst, isLast = !card.isOpen && card.isLast),
        )
    }

    if (!card.isOpen) return

    if (!isSearching && group.count > 1) {
        item(key = "all:$language", contentType = "source") {
            TachiCardDepth {
                SourcesFilterCheckItem(
                    title = stringResource(R.string.browse_all_sources),
                    isChecked = group.isAllChecked,
                    onToggle = { isChecked ->
                        onEvent(SourcesFilterEvent.LanguageSourcesToggled(language = language, isChecked = isChecked))
                    },
                    modifier = tachiRowMotion().tachiCardRow(isFirst = false, isLast = false),
                )
            }
        }
    }

    itemsIndexed(
        items = group.rows,
        key = { _, row -> "source:${row.source.id}" },
        contentType = { _, _ -> "source" },
    ) { index, row ->
        TachiCardDepth {
            SourcesFilterCheckItem(
                title = row.source.name,
                isChecked = row.isChecked,
                onToggle = { isChecked ->
                    onEvent(SourcesFilterEvent.SourceToggled(sourceId = row.source.id, isChecked = isChecked))
                },
                modifier = tachiRowMotion().tachiCardRow(isFirst = false, isLast = index == group.rows.lastIndex),
            )
        }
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
                                count = 2,
                                checkedCount = 1,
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
                                count = 3,
                                checkedCount = 0,
                                rows = emptyList(),
                            ),
                        ),
                    openLanguages = setOf("en"),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
