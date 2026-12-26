package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarHidden
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.domain.browse.BrowseGrouping
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.BrowseContentTypeChips
import eu.kanade.tachiyomi.feature.browse.components.BrowseOverflowMenu
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheet
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetAction
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetCloseEffect
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetPage
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetPeekHeight
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetRisingPage
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetScaffold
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
    sheetRequest: BrowseSheetAction? = null,
    onSheetRequestHandle: () -> Unit = {},
    onSheetClose: () -> Unit = {},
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
        sheetRequest = sheetRequest,
        onSheetRequestHandle = onSheetRequestHandle,
        onSheetClose = onSheetClose,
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
    sheetRequest: BrowseSheetAction? = null,
    onSheetRequestHandle: () -> Unit = {},
    onSheetClose: () -> Unit = {},
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val searchField =
        rememberBrowseSearchField(initialQuery = state.query) { query -> onEvent(BrowseEvent.QueryChanged(query)) }

    val snackbar = remember { SnackbarHostState() }
    val actions =
        rememberBrowseActions(
            onEvent = onEvent,
            onSourceClick = onSourceClick,
            onHide = rememberBrowseSourceHiding(host = snackbar, onEvent = onEvent),
            onSettings = onSourceSettingsClick,
        )

    val sheet = rememberBottomSheetScaffoldState()
    val restingBar = restingBarHeight(LocalBottomBarPadding.current)
    var peek by remember { mutableStateOf(BrowseSheetPeekHeight) }

    BrowseSheetCloseEffect(sheetState = sheet.bottomSheetState, onClose = onSheetClose)

    BrowseSheetScaffold(
        state = sheet,
        sheetContent = { shownHeight ->
            sheetPage?.let { page ->
                BrowseSheet(
                    sheetState = sheet.bottomSheetState,
                    page = { BrowseSheetRisingPage(shownHeight = shownHeight, peekHeight = peek) { page(it) } },
                    onPeekChange = { height -> peek = maxOf(a = height, b = BrowseSheetPeekHeight) },
                    request = sheetRequest,
                    onRequestHandle = onSheetRequestHandle,
                    modifier = Modifier.padding(bottom = restingBar),
                )
            }
        },
        peekHeight = if (sheetPage == null) 0.dp else peek + restingBar,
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
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        // Only the list collapses the title: scrolling inside the sheet leaves it alone.
        BrowseList(
            state = state,
            actions = actions,
            onEvent = onEvent,
            hasSheet = sheetPage != null,
            modifier = Modifier.padding(padding).fillMaxSize().nestedScroll(topBarScroll.nestedScrollConnection),
        )
    }

    SourceCategoryDialogs(state = state.category, onEvent = { event -> onEvent(BrowseEvent.Category(event)) })
}

// What a source row does, with the source recorded as opened on the way.
@Composable
private fun rememberBrowseActions(
    onEvent: (BrowseEvent) -> Unit,
    onSourceClick: (source: BrowseSource, isLatest: Boolean) -> Unit,
    onHide: (BrowseSource) -> Unit,
    onSettings: ((BrowseSource) -> Unit)?,
): BrowseListActions =
    remember(onEvent, onSourceClick, onHide, onSettings) {
        BrowseListActions(
            onEvent = onEvent,
            onOpen = { source, isLatest ->
                onEvent(BrowseEvent.SourceOpened(source))
                onSourceClick(source, isLatest)
            },
            onHide = onHide,
            onSettings = onSettings,
        )
    }

// The content type chips over the sources.
@Composable
private fun BrowseList(
    state: BrowseUiState,
    actions: BrowseListActions,
    onEvent: (BrowseEvent) -> Unit,
    hasSheet: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (state.isShowingContentTypeFilter) {
            BrowseContentTypeChips(
                selected = state.contentType,
                onSelect = { type -> onEvent(BrowseEvent.ContentTypeSelected(type)) },
                modifier = Modifier.padding(vertical = scaled(4.dp)),
            )
        }

        // With no sheet, as in previews, the list itself stays above the bar.
        val listModifier = Modifier.weight(1f)

        BrowseBody(
            state = state,
            actions = actions,
            modifier = if (hasSheet) listModifier else listModifier.bottomBarPadding(),
        )
    }
}

// The resting sheet sits on the navigation bar and goes down with it, as J2K's does, to rest on the system's.
@Composable
private fun restingBarHeight(barPadding: Dp): Dp {
    val barHidden = LocalBottomBarHidden.current
    val isShown by remember(barHidden) { derivedStateOf { barHidden() < 0.5f } }

    val system = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    return if (isShown) barPadding else minOf(a = system, b = barPadding)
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
