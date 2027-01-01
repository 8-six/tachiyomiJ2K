package eu.kanade.tachiyomi.feature.browse.components

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFadeThrough
import eu.kanade.tachiyomi.core.ui.components.TachiGridCells
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceDisplay
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_RESULTS_TAG = "source_results"
const val SOURCE_PAGE_RETRY_TAG = "source_page_retry"

/** The tag of a result. */
fun sourceEntryTag(path: String): String = "source_entry_$path"

// The next page loads while this many results are still below the last one shown, as J2K's pager does.
private const val PREFETCH_DISTANCE = 6
private const val GRID_SIZE_BASE = 1.5f
private const val COLUMN_WIDTH_STEP = 25f
private const val PERCENT = 100f
private const val FOOTER_KEY = "footer"

private val FooterPadding = 16.dp

/** The results of a source, as a grid or a list, with the next page loading at the end. */
@Composable
internal fun SourceResults(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val isReduced = LocalReduceMotion.current
    val shownScroll = remember { ShownScroll() }

    // A grid and a list have nothing in common to glide between, so one leaves before the other comes, as in the
    // library.
    AnimatedContent(
        targetState = state.display,
        modifier = modifier,
        transitionSpec = { tachiFadeThrough(isReduced) },
        contentKey = { display -> display.isList },
        label = "source layout",
    ) { display ->
        val scroll = rememberContinuedScroll(shownScroll)

        NextPageTrigger(gridState = scroll, state = state, onEvent = onEvent)
        ResultsGrid(
            state = state,
            display = display,
            scroll = scroll,
            onEvent = onEvent,
            contentPadding = contentPadding,
        )
    }
}

private class ShownScroll {
    var state: LazyGridState? = null
}

// A new layout opens at the work that was on top of the one before it.
@Composable
private fun rememberContinuedScroll(shown: ShownScroll): LazyGridState {
    val first = remember { Snapshot.withoutReadObservation { shown.state?.firstVisibleItemIndex ?: 0 } }
    val scroll = rememberLazyGridState(initialFirstVisibleItemIndex = first)

    SideEffect(scroll) { shown.state = scroll }

    return scroll
}

@Suppress("LongParameterList") // The page, how it shows, and where it is.
@Composable
private fun ResultsGrid(
    state: SourceUiState,
    display: SourceDisplay,
    scroll: LazyGridState,
    onEvent: (SourceEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    val entries = state.entries
    val pickedKeys = state.selection.keys
    val duplicateKeys = state.duplicateKeys
    val onClick = remember(onEvent) { { item: CatalogItem -> onEvent(SourceEvent.EntryClicked(item)) } }
    val onLongClick = remember(onEvent) { { item: CatalogItem -> onEvent(SourceEvent.EntryLongClicked(item)) } }

    BoxWithConstraints {
        val columns = display.columns(maxWidth)

        LazyVerticalGrid(
            columns = TachiGridCells(columns),
            state = scroll,
            contentPadding = contentPadding,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (display.isList) 0.dp else gridMargin())
                    .testTag(SOURCE_RESULTS_TAG),
        ) {
            itemsIndexed(items = entries, key = { _, entry -> entry.item.key.path }) { index, entry ->
                val pick = if (entry.item.key in pickedKeys) EntryPick.ON else EntryPick.OFF
                val itemModifier = tileMotion().testTag(sourceEntryTag(entry.item.key.path))

                if (display.isList) {
                    SourceListItem(
                        entry = entry,
                        display = display,
                        onClick = onClick,
                        onLongClick = onLongClick,
                        modifier =
                            Modifier
                                .tachiCardRow(isFirst = index == 0, isLast = index == entries.lastIndex)
                                .then(itemModifier),
                        isDuplicate = entry.item.key in duplicateKeys,
                        pick = pick,
                    )
                } else {
                    SourceGridItem(
                        entry = entry,
                        display = display,
                        onClick = onClick,
                        onLongClick = onLongClick,
                        modifier = itemModifier,
                        isDuplicate = entry.item.key in duplicateKeys,
                        pick = pick,
                    )
                }
            }

            item(key = FOOTER_KEY, span = { GridItemSpan(maxLineSpan) }) {
                SourcePageFooter(load = state.load, onEvent = onEvent)
            }
        }
    }
}

private fun SourceDisplay.columns(width: Dp): Int =
    if (isList) 1 else sourceGridColumns(widthDp = width.value, gridSize = gridSize)

// The works glide to their places when the number of columns changes, or one of them comes or goes.
@SuppressLint("ModifierFactoryExtensionFunction") // The animation belongs to the scope of the item.
@Composable
@ReadOnlyComposable
private fun LazyGridItemScope.tileMotion(): Modifier =
    if (LocalReduceMotion.current) Modifier else Modifier.animateItem(fadeOutSpec = null)

// The covers, not their tiles, stand at the screen's margin.
@Composable
@ReadOnlyComposable
private fun gridMargin(): Dp = TachiTokens.ListHorizontalMargin - scaled(TilePadding)

@Composable
private fun NextPageTrigger(
    gridState: LazyGridState,
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
) {
    val latestState by rememberUpdatedState(state)
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(gridState) {
        snapshotFlow {
            val layout = gridState.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            val current = latestState

            current.load == CatalogLoad.Idle &&
                !current.isEndOfList &&
                last >= layout.totalItemsCount - 1 - PREFETCH_DISTANCE
        }.distinctUntilChanged()
            .filter { isNeeded -> isNeeded }
            .collect { latestOnEvent(SourceEvent.NextPageRequested) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SourcePageFooter(
    load: CatalogLoad,
    onEvent: (SourceEvent) -> Unit,
) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = TachiTokens.TouchTarget).padding(scaled(FooterPadding))

    when (load) {
        is CatalogLoad.Loading -> {
            Row(modifier = modifier, horizontalArrangement = Arrangement.Center) { TachiLoadingIndicator() }
        }

        is CatalogLoad.Failed -> {
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.source_page_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TachiTextButton(
                    onClick = { onEvent(SourceEvent.RetryRequested) },
                    modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(SOURCE_PAGE_RETRY_TAG),
                ) {
                    Text(text = stringResource(UiR.string.ui_retry))
                }
            }
        }

        // The end of the list, or a page that waits for the next scroll.
        CatalogLoad.Idle -> {}
    }
}

/**
 * Number of grid columns for a width, with J2K's `grid_size_float` formula: each step of the preference makes a
 * column 1.5 times wider, rounded to a quarter of 100 dp.
 */
internal fun sourceGridColumns(
    widthDp: Float,
    gridSize: Float,
): Int {
    val size = GRID_SIZE_BASE.pow(gridSize)
    val columnWidth = COLUMN_WIDTH_STEP * (size * PERCENT / COLUMN_WIDTH_STEP).roundToInt() / PERCENT
    val width = (widthDp / PERCENT).roundToInt()

    if (columnWidth <= 0f) return 1

    return max(a = 1, b = (width / columnWidth).roundToInt())
}
