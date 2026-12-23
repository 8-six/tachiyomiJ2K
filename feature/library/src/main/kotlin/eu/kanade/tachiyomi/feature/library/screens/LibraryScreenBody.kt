package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.tachiFadeIn
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerBackState
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterTip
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
    drawerBack: LibraryDrawerBackState = remember { LibraryDrawerBackState() },
    isFilterTipShown: Boolean = false,
    onFilterTipDismiss: () -> Unit = {},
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
                onGlobalSearch = callbacks.onGlobalSearch,
                onEntryClick = callbacks.onEntryClick,
                onBrowseClick = callbacks.onBrowseClick,
                onSortClick = callbacks.onSortClick,
                searchField = searchField,
                // Loading, the grid and the empty screen fade into each other.
                modifier =
                    Modifier
                        .tachiFadeIn(Pair(first = state.isLoading && !state.hasEntries, second = state.hasEntries)),
            )

            LibraryPullIndicator(
                state = pullState,
                isRefreshing = state.runningUpdate != null,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            DrawerScrim(isVisible = drawer == LibraryDrawerStage.EXPANDED || drawer == LibraryDrawerStage.OPTIONS) {
                callbacks.onStageChange(LibraryDrawerStage.PEEK)
            }

            if (isFilterTipShown) {
                LibraryFilterTip(
                    onDismiss = onFilterTipDismiss,
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                            .fillMaxWidth(),
                )
            }

            LibraryFilterDrawerHost(
                stage = drawer,
                back = drawerBack,
                state = state,
                onEvent = callbacks.onEvent,
                onStageChange = callbacks.onStageChange,
                onSheetChange = callbacks.onSheetChange,
                modifier = Modifier.align(Alignment.BottomCenter),
                onHeightChange = callbacks.onDrawerHeightChange,
            )
        }
    }
}

// The expanded drawer dims the list a little, and a tap outside folds it back to the chips.
@Composable
private fun DrawerScrim(
    isVisible: Boolean,
    onDismiss: () -> Unit,
) {
    val alpha by animateFloatAsState(
        targetValue = if (isVisible) SCRIM_ALPHA else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "drawer scrim",
    )

    if (alpha > 0f) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = alpha))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
        )
    }
}

private const val SCRIM_ALPHA = 0.32f
