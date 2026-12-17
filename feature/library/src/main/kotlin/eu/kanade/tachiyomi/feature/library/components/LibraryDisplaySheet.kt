package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import kotlinx.coroutines.launch

const val LIBRARY_DISPLAY_SHEET_TAG = "library_display_sheet"

private val SheetBottom = 16.dp
private val TabTitles =
    listOf(R.string.library_display_tab, R.string.library_badges_tab, R.string.library_categories)

/** The settings the J2K display options sheet edits. */
@Immutable
internal data class LibraryDisplaySheetState(
    val display: LibraryDisplaySettings,
    val badges: LibraryBadgeSettings,
)

internal fun LibraryUiState.displaySheetState(): LibraryDisplaySheetState =
    LibraryDisplaySheetState(display = display, badges = badgeSettings)

/** The J2K `Display options` sheet with its `Display`, `Badges` and `Categories` tabs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryDisplaySheet(
    state: LibraryDisplaySheetState,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onBadgesChange: (LibraryBadgeSettings) -> Unit,
    onDismiss: () -> Unit,
    onEditCategories: () -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        LibraryDisplaySheetContent(
            state = state,
            onDisplayChange = onDisplayChange,
            onBadgesChange = onBadgesChange,
            onEditCategories = onEditCategories,
        )
    }
}

@Suppress("LongParameterList") // The tabs' state, their callbacks and the opening tab.
@Composable
internal fun LibraryDisplaySheetContent(
    state: LibraryDisplaySheetState,
    onDisplayChange: (LibraryDisplaySettings) -> Unit,
    onBadgesChange: (LibraryBadgeSettings) -> Unit,
    modifier: Modifier = Modifier,
    initialTab: Int = 0,
    onEditCategories: () -> Unit = {},
) {
    val pagerState = rememberPagerState(initialPage = initialTab) { TabTitles.size }
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxWidth().padding(bottom = SheetBottom).testTag(LIBRARY_DISPLAY_SHEET_TAG)) {
        // The tabs sit on the sheet's own surface rather than a bar of their own.
        PrimaryTabRow(selectedTabIndex = pagerState.currentPage, containerColor = Color.Transparent) {
            TabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    text = { Text(stringResource(title)) },
                )
            }
        }

        // Pages keep their own heights; the sheet follows the tallest page on screen.
        HorizontalPager(state = pagerState, verticalAlignment = Alignment.Top) { page ->
            when (page) {
                0 -> {
                    LibraryDisplayTab(display = state.display, onDisplayChange = onDisplayChange)
                }

                1 -> {
                    LibraryBadgesTab(state = state, onDisplayChange = onDisplayChange, onBadgesChange = onBadgesChange)
                }

                else -> {
                    LibraryCategoriesTab(
                        display = state.display,
                        onDisplayChange = onDisplayChange,
                        onEditCategories = onEditCategories,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun LibraryDisplaySheetPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryDisplaySheetContent(
            state = LibraryDisplaySheetState(display = LibraryDisplaySettings(), badges = LibraryBadgeSettings()),
            onDisplayChange = {},
            onBadgesChange = {},
        )
    }
}
