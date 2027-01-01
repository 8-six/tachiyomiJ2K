package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.core.ui.components.TachiTabRow
import eu.kanade.tachiyomi.core.ui.components.rememberSidewaysSlop
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.categories.CategoriesEditor
import eu.kanade.tachiyomi.feature.library.categories.CategoriesEvent
import eu.kanade.tachiyomi.feature.library.categories.CategoriesPage
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import kotlinx.coroutines.launch

const val LIBRARY_PANEL_TAG = "library_panel"

// Every page has the height of the longest one, so the sheet stays where it is when the tab changes.
private val PanelHeight = 560.dp

/** The tabs of the library's panel. */
internal enum class LibraryPanelPage(
    val title: Int,
) {
    DISPLAY(R.string.library_display_tab),
    CATEGORIES(R.string.library_categories),
}

/** How the library looks and its categories, in one sheet. [gridWidthPx] is the grid's own width. */
@Suppress("LongParameterList") // The library, its categories and where the panel opens.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryPanel(
    state: LibraryUiState,
    editor: CategoriesEditor,
    gridWidthPx: Int,
    onEvent: (LibraryEvent) -> Unit,
    onDismiss: () -> Unit,
    initialPage: LibraryPanelPage = LibraryPanelPage.DISPLAY,
) {
    val sheet =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    SideEffect(Unit) { editor.onEvent(CategoriesEvent.Opened) }

    TachiModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        LibraryPanelContent(
            state = state,
            editor = editor,
            gridWidthPx = gridWidthPx,
            onEvent = onEvent,
            onDismiss = onDismiss,
            initialPage = initialPage,
        )
    }
}

@Suppress("LongParameterList") // The library, its categories and where the panel opens.
@Composable
internal fun LibraryPanelContent(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
    editor: CategoriesEditor = CategoriesEditor(),
    gridWidthPx: Int = 0,
    onDismiss: () -> Unit = {},
    initialPage: LibraryPanelPage = LibraryPanelPage.DISPLAY,
) {
    val pages = LibraryPanelPage.entries
    val pager = rememberPagerState(initialPage = initialPage.ordinal) { pages.size }
    val changeDisplay = { display: LibraryDisplaySettings ->
        onEvent(LibraryEvent.DisplaySettingsChanged(display))
    }

    val page: @Composable (LibraryPanelPage) -> Unit = { page ->
        when (page) {
            LibraryPanelPage.DISPLAY -> {
                LibraryDisplayPage(
                    state = state,
                    gridWidthPx = gridWidthPx,
                    onEvent = onEvent,
                    onDisplayChange = changeDisplay,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            LibraryPanelPage.CATEGORIES -> {
                CategoriesPage(
                    library = state,
                    editor = editor,
                    onLibraryEvent = onEvent,
                    onLibraryAction = { event ->
                        // Its notice shows over the library, which the sheet would cover.
                        onDismiss()
                        onEvent(event)
                    },
                    settings = {
                        LibraryJumpSettings(
                            display = state.display,
                            hasShowAll = state.grouping == LibraryGrouping.CATEGORY,
                            onDisplayChange = changeDisplay,
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    val usual = LocalViewConfiguration.current

    Column(modifier = modifier.testTag(LIBRARY_PANEL_TAG).navigationBarsPadding().height(PanelHeight)) {
        LibraryPanelTabs(pager)

        CompositionLocalProvider(LocalViewConfiguration provides rememberSidewaysSlop()) {
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
                CompositionLocalProvider(LocalViewConfiguration provides usual) { page(pages[index]) }
            }
        }
    }
}

@Composable
private fun LibraryPanelTabs(pager: PagerState) {
    val scope = rememberCoroutineScope()
    val isReduced = LocalReduceMotion.current

    TachiTabRow(selectedTabIndex = pager.targetPage, containerColor = Color.Transparent) {
        LibraryPanelPage.entries.forEach { tab ->
            TachiTab(
                selected = tab.ordinal == pager.targetPage,
                onClick = {
                    scope.launch {
                        if (isReduced) {
                            pager.scrollToPage(tab.ordinal)
                        } else {
                            pager.animateScrollToPage(tab.ordinal)
                        }
                    }
                },
                label = stringResource(tab.title),
            )
        }
    }
}

@Preview
@Composable
private fun LibraryPanelPreview() {
    TachiTheme(dynamicColor = false) { LibraryPanelContent(state = LibraryUiState(), onEvent = {}) }
}
