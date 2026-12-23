package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.domain.browse.BrowseGrouping
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.BrowseContentTypeChips
import eu.kanade.tachiyomi.feature.browse.components.BrowseOverflowMenu
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheet
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetPage
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetPeekHeight
import eu.kanade.tachiyomi.feature.browse.components.BrowseTopBar
import eu.kanade.tachiyomi.feature.browse.components.SourceCategoryDialogs
import eu.kanade.tachiyomi.feature.browse.components.rememberBrowseSearchField
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import eu.kanade.tachiyomi.feature.browse.state.BrowseViewModel
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent

const val BROWSE_SCREEN_TAG = "browse_screen"
const val BROWSE_FILTER_TAG = "browse_filter_action"

/**
 * What leaving Browse can lead to: a source, its latest titles, the filter screen, local folders, a source's own
 * settings, a global search, the pages of the bottom sheet or the app's main overflow (Settings among it).
 */
@Suppress("LongParameterList") // The ViewModel and the ways out of the screen.
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    onSourceClick: (source: BrowseSource, isLatest: Boolean) -> Unit,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLocalFoldersClick: (() -> Unit)? = null,
    onSourceSettingsClick: ((BrowseSource) -> Unit)? = null,
    onGlobalSearch: ((String) -> Unit)? = null,
    sheetPage: (@Composable (BrowseSheetPage) -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    isSheetRequested: Boolean = false,
    onSheetRequestHandle: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BrowseContent(
        state = state,
        onEvent = viewModel::onEvent,
        onSourceClick = onSourceClick,
        onFilterClick = onFilterClick,
        modifier = modifier,
        onLocalFoldersClick = onLocalFoldersClick,
        onSourceSettingsClick = onSourceSettingsClick,
        onGlobalSearch = onGlobalSearch,
        sheetPage = sheetPage,
        overflowItems = overflowItems,
        isSheetRequested = isSheetRequested,
        onSheetRequestHandle = onSheetRequestHandle,
    )
}

@Suppress("LongParameterList") // The state, its events and the ways out of the screen.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseContent(
    state: BrowseUiState,
    onEvent: (BrowseEvent) -> Unit,
    onSourceClick: (source: BrowseSource, isLatest: Boolean) -> Unit,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLocalFoldersClick: (() -> Unit)? = null,
    onSourceSettingsClick: ((BrowseSource) -> Unit)? = null,
    onGlobalSearch: ((String) -> Unit)? = null,
    sheetPage: (@Composable (BrowseSheetPage) -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    isSheetRequested: Boolean = false,
    onSheetRequestHandle: () -> Unit = {},
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val searchField =
        rememberBrowseSearchField(initialQuery = state.query) { query -> onEvent(BrowseEvent.QueryChanged(query)) }

    val snackbar = remember { SnackbarHostState() }
    val onHide = rememberBrowseSourceHiding(host = snackbar, onEvent = onEvent)
    val actions =
        remember(onEvent, onSourceClick, onHide, onSourceSettingsClick) {
            BrowseListActions(
                onEvent = onEvent,
                onOpen = { source, isLatest ->
                    onEvent(BrowseEvent.SourceOpened(source))
                    onSourceClick(source, isLatest)
                },
                onHide = onHide,
                onSettings = onSourceSettingsClick,
            )
        }

    val sheet = rememberBottomSheetScaffoldState()

    BottomSheetScaffold(
        scaffoldState = sheet,
        sheetContent = {
            sheetPage?.let { page ->
                BrowseSheet(
                    sheetState = sheet.bottomSheetState,
                    page = page,
                    isExtensionsRequested = isSheetRequested,
                    onRequestHandle = onSheetRequestHandle,
                )
            }
        },
        sheetPeekHeight = if (sheetPage == null) 0.dp else BrowseSheetPeekHeight,
        sheetDragHandle = null,
        modifier = modifier.testTag(BROWSE_SCREEN_TAG),
        topBar = {
            BrowseTopBar(
                field = searchField,
                scrollBehavior = topBarScroll,
                onGlobalSearch = onGlobalSearch,
                actions = {
                    BrowseTopBarActions(
                        state = state,
                        onEvent = onEvent,
                        onFilterClick = onFilterClick,
                        onLocalFoldersClick = onLocalFoldersClick,
                        overflowItems = overflowItems,
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // Only the list collapses the title: scrolling inside the sheet leaves it alone.
        val list = Modifier.padding(padding).fillMaxSize().nestedScroll(topBarScroll.nestedScrollConnection)

        BrowseList(state = state, onEvent = onEvent, actions = actions, modifier = list)
    }

    SourceCategoryDialogs(state = state.category, onEvent = { event -> onEvent(BrowseEvent.Category(event)) })
}

// The content type chips over the source list.
@Composable
private fun BrowseList(
    state: BrowseUiState,
    onEvent: (BrowseEvent) -> Unit,
    actions: BrowseListActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (state.isShowingContentTypeFilter) {
            BrowseContentTypeChips(
                selected = state.contentType,
                onSelect = { type -> onEvent(BrowseEvent.ContentTypeSelected(type)) },
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }

        BrowseBody(state = state, actions = actions, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun BrowseTopBarActions(
    state: BrowseUiState,
    onEvent: (BrowseEvent) -> Unit,
    onFilterClick: () -> Unit,
    onLocalFoldersClick: (() -> Unit)?,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)?,
) {
    TachiIconButton(
        icon = ImageVector.vectorResource(R.drawable.ic_rule_24dp),
        contentDescription = stringResource(R.string.browse_filter),
        onClick = onFilterClick,
        modifier = Modifier.testTag(BROWSE_FILTER_TAG),
    )
    BrowseOverflowMenu(
        isGroupedByRepository = state.grouping == BrowseGrouping.REPOSITORY,
        isCategoryActive = state.category.active.isNotEmpty(),
        onGroupingClick = { onEvent(BrowseEvent.GroupingToggled) },
        onCategoryClick = { onEvent(BrowseEvent.Category(SourceCategoryEvent.PickerOpened)) },
        onLocalFoldersClick = onLocalFoldersClick,
        overflowItems = overflowItems,
    )
}

@Preview
@Composable
private fun BrowseContentPreview() {
    val mangaDex = BrowseSource(id = 1L, name = "MangaDex", language = "en", isLatestSupported = true)
    val novelBin = BrowseSource(id = 2L, name = "NovelBin", language = "en")

    TachiTheme(dynamicColor = false) {
        BrowseContent(
            state =
                BrowseUiState(
                    isLoading = false,
                    groups =
                        listOf(
                            BrowseSourceGroup(
                                section = BrowseSection.Pinned,
                                rows =
                                    listOf(
                                        BrowseSourceRow(source = mangaDex, isPinned = true, isShowingLanguage = true),
                                    ),
                            ),
                            BrowseSourceGroup(
                                section = BrowseSection.Language("en"),
                                rows =
                                    listOf(
                                        BrowseSourceRow(source = mangaDex, isPinned = true, isShowingLanguage = false),
                                        BrowseSourceRow(source = novelBin, isPinned = false, isShowingLanguage = false),
                                    ),
                            ),
                        ),
                    isShowingContentTypeFilter = true,
                ),
            onEvent = {},
            onSourceClick = { _, _ -> },
            onFilterClick = {},
        )
    }
}
