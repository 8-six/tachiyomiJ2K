package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.core.ui.components.TachiTabRow
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptions
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsEvent
import kotlinx.coroutines.launch

const val RECENTS_OPTIONS_SHEET_TAG = "recents_options_sheet"

private val SheetBottom = 16.dp
private val TabTitles = listOf(R.string.recents_options_general, R.string.recents_history, R.string.recents_updates)

/** J2K's tabbed Recents display options sheet: General, History and Updates. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecentsOptionsSheet(
    options: RecentsOptions,
    initialTab: RecentsOptionsTab,
    onEvent: (RecentsOptionsEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        RecentsOptionsContent(options = options, initialTab = initialTab, onEvent = onEvent)
    }
}

@Composable
internal fun RecentsOptionsContent(
    options: RecentsOptions,
    initialTab: RecentsOptionsTab,
    onEvent: (RecentsOptionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = initialTab.ordinal) { TabTitles.size }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier.fillMaxWidth().padding(bottom = scaled(SheetBottom)).testTag(RECENTS_OPTIONS_SHEET_TAG),
    ) {
        TachiTabRow(selectedTabIndex = pagerState.currentPage, containerColor = Color.Transparent) {
            TabTitles.forEachIndexed { index, title ->
                TachiTab(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    text = { Text(stringResource(title)) },
                )
            }
        }

        HorizontalPager(state = pagerState, verticalAlignment = Alignment.Top) { page ->
            when (RecentsOptionsTab.entries[page]) {
                RecentsOptionsTab.GENERAL -> RecentsGeneralOptions(options = options, onEvent = onEvent)
                RecentsOptionsTab.HISTORY -> RecentsHistoryOptions(options = options, onEvent = onEvent)
                RecentsOptionsTab.UPDATES -> RecentsUpdatesOptions(options = options, onEvent = onEvent)
            }
        }
    }
}

@Preview
@Composable
private fun RecentsOptionsContentPreview() {
    TachiTheme(dynamicColor = false) {
        RecentsOptionsContent(options = RecentsOptions(), initialTab = RecentsOptionsTab.GENERAL, onEvent = {})
    }
}
