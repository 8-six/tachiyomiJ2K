package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.ReorderDrag
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.AddMergedSourceRow
import eu.kanade.tachiyomi.feature.manga.components.MergedChapterStrip
import eu.kanade.tachiyomi.feature.manga.components.MergedSourceItem
import eu.kanade.tachiyomi.feature.manga.components.MergedSourcePlace
import eu.kanade.tachiyomi.feature.manga.state.MergedSourceRow
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesEvent
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesUiState
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesViewModel
import kotlinx.coroutines.flow.mapNotNull

const val MERGED_SOURCES_TAG = "merged_sources"

private const val CHAPTERS_KEY = "chapters"
private const val ADD_KEY = "add"

private val HintEdge = 24.dp
private val GroupGap = 12.dp
private val ListEnd = 16.dp
private val ProgressHeight = 4.dp

/**
 * J2K's merged sources sheet over a merged work's details; [onRestore] opens the work an unmerge put back, and
 * [onOpen] a member in its own source.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergedSourcesSheet(
    viewModel: MergedSourcesViewModel,
    onDismiss: () -> Unit,
    onRestore: (WorkKey) -> Unit,
    onAddSource: () -> Unit,
    onOpen: (WorkKey) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnRestore by rememberUpdatedState(onRestore)

    LaunchedEffect(viewModel) {
        // A source added since the sheet last showed is read again.
        viewModel.onEvent(MergedSourcesEvent.Opened)
        viewModel.state
            .mapNotNull { current -> current.restoredKey }
            .collect { key ->
                viewModel.onEvent(MergedSourcesEvent.RestoredOpened)
                latestOnRestore(key)
            }
    }

    TachiModalBottomSheet(onDismissRequest = onDismiss) {
        MergedSourcesContent(state = state, onEvent = viewModel::onEvent, onAddSource = onAddSource, onOpen = onOpen)
    }
}

@Composable
fun MergedSourcesContent(
    state: MergedSourcesUiState,
    onEvent: (MergedSourcesEvent) -> Unit,
    modifier: Modifier = Modifier,
    /** Opens the merge search, whose picks join this merge. */
    onAddSource: () -> Unit = {},
    onOpen: (WorkKey) -> Unit = {},
) {
    val drag = remember { ReorderDrag() }

    Column(modifier = modifier.fillMaxWidth().testTag(MERGED_SOURCES_TAG)) {
        TachiSheetHeader(title = stringResource(R.string.entry_merged_sources)) {
            TachiTextButton(onClick = { onEvent(MergedSourcesEvent.UnmergeAsked) }) {
                Text(stringResource(R.string.entry_merged_unmerge_short))
            }
        }

        RefreshProgress(isShown = state.isRefreshing)

        LazyColumn(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = scaled(ListEnd))) {
            // The first item of the list, so a source dragged to the top does not take the scroll along.
            item(key = CHAPTERS_KEY) { ChaptersCard(state = state) }

            itemsIndexed(state.rows, key = { _, row -> row.key.toString() }) { index, row ->
                val isDragged = drag.key == row.key

                MergedSourceItem(
                    row = row,
                    place = MergedSourcePlace(index = index, count = state.rows.size),
                    drag = drag,
                    onEvent = onEvent,
                    onOpen = { onOpen(row.key) },
                    modifier =
                        Modifier
                            .placedIn(scope = this, isDragged = isDragged)
                            .testTag(MERGED_SOURCES_TAG + row.key.sourceId),
                )
            }

            if (!state.isLoading) {
                item(key = ADD_KEY) {
                    AddMergedSourceRow(
                        onClick = onAddSource,
                        modifier =
                            Modifier
                                .placedIn(scope = this, isDragged = false)
                                .padding(top = scaled(GroupGap))
                                .tachiCardRow(isFirst = true, isLast = true),
                    )
                }
            }
        }
    }

    MergedSourcesDialogs(state = state, onEvent = onEvent)
}

// Its room is always there, so the list does not move as a refresh starts and ends.
@Composable
private fun RefreshProgress(isShown: Boolean) {
    val label = stringResource(R.string.entry_merged_refreshing)

    Box(modifier = Modifier.fillMaxWidth().height(ProgressHeight).padding(horizontal = scaled(HintEdge))) {
        if (isShown) {
            TachiLinearProgress(modifier = Modifier.fillMaxWidth().semantics { contentDescription = label })
        }
    }
}

@Composable
private fun ChaptersCard(state: MergedSourcesUiState) {
    if (state.isLoading) return

    Column(modifier = Modifier.padding(bottom = scaled(GroupGap))) {
        MergedChapterStrip(state = state, modifier = Modifier.tachiCardRow(isFirst = true, isLast = true))

        if (!state.isRemovable) {
            Text(
                text = stringResource(R.string.entry_merged_last_member),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = scaled(HintEdge), top = scaled(8.dp), end = scaled(HintEdge)),
            )
        }
    }
}

// The others slide out of the way of the dragged row, which its own finger moves.
@Composable
@ReadOnlyComposable
private fun Modifier.placedIn(
    scope: LazyItemScope,
    isDragged: Boolean,
): Modifier = if (isDragged || LocalReduceMotion.current) this else with(scope) { animateItem() }

@Preview
@Composable
private fun MergedSourcesContentPreview() {
    TachiTheme(dynamicColor = false) {
        MergedSourcesContent(state = previewState(), onEvent = {})
    }
}

private fun previewState(): MergedSourcesUiState =
    MergedSourcesUiState(
        isLoading = false,
        rows =
            listOf(
                MergedSourceRow(
                    key = WorkKey(sourceId = 1L, path = "/a"),
                    title = "Blue Period",
                    sourceName = "MangaDex",
                    isInfo = true,
                    hasChapterUpdates = true,
                    usedCount = 70,
                ),
                MergedSourceRow(
                    key = WorkKey(sourceId = 2L, path = "/b"),
                    title = "Blue Period (Official)",
                    sourceName = "Comick",
                    isInfo = false,
                    hasChapterUpdates = false,
                    usedCount = 12,
                ),
            ),
    )
