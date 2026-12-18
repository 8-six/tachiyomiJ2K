package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import eu.kanade.tachiyomi.feature.library.components.LibraryGridModel
import eu.kanade.tachiyomi.feature.library.components.LibraryImportStatusBar
import eu.kanade.tachiyomi.feature.library.components.LibraryScroller
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

@Suppress("LongParameterList") // The list, its scroll state, the callbacks and the drawer are separate inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryScreenBody(
    state: LibraryUiState,
    model: LibraryGridModel,
    scroller: LibraryScroller,
    searchField: TextFieldState,
    pullState: PullToRefreshState,
    bottomPadding: Dp,
    callbacks: LibraryBodyCallbacks,
    drawer: LibraryDrawerStage,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        LibraryImportStatusBar(
            status = state.importStatus,
            onDismiss = { callbacks.onEvent(LibraryEvent.ImportStatusDismissed) },
        )

        Box(modifier = Modifier.weight(1f)) {
            LibraryBody(
                state = state,
                model = model,
                scroller = scroller,
                bottomPadding = bottomPadding,
                onEvent = callbacks.onMoveEvent,
                onEntryClick = callbacks.onEntryClick,
                onBrowseClick = callbacks.onBrowseClick,
                onSortClick = callbacks.onSortClick,
                searchField = searchField,
            )

            LibraryPullIndicator(state = pullState, modifier = Modifier.align(Alignment.TopCenter))

            LibraryFilterDrawerHost(
                stage = drawer,
                state = state,
                onEvent = callbacks.onEvent,
                onStageChange = callbacks.onStageChange,
                onSheetChange = callbacks.onSheetChange,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
