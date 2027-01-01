package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LazyReorder
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLargeScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiRestoreButton
import eu.kanade.tachiyomi.core.ui.components.onlyBottom
import eu.kanade.tachiyomi.core.ui.components.withoutBottom
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.overlays.TrackerDetailsDialogs
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsViewModel
import eu.kanade.tachiyomi.feature.tracking.state.TrackerOrder
import eu.kanade.tachiyomi.feature.tracking.state.fieldTrackers
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKER_DETAILS_ROW_TAG = "tracker_details_row_"

// What a card group leaves over its next title.
private val GroupGap = 20.dp

/** Settings > Tracking > Tracker details, as J2K's `SettingsTrackerDetailsController`. */
@Composable
fun TrackerDetailsScreen(
    viewModel: TrackerDetailsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    TrackerDetailsContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerDetailsContent(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val reorder = remember(listState) { LazyReorder(listState) { key -> key is String } }
    val trackers = state.fieldTrackers()
    val order = remember(trackers) { TrackerOrder(trackers) }

    TachiLargeScaffold(
        title = stringResource(R.string.tracker_details),
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
        modifier = modifier,
        actions = {
            if (state.settings.isModified) {
                TachiRestoreButton(
                    defaultLabel = null,
                    onRestore = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.RESTORE)) },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(padding.withoutBottom()).fillMaxSize(),
            contentPadding = padding.onlyBottom(),
        ) {
            item {
                TachiCardGroups {
                    SyncTimeItems(state = state, onEvent = onEvent)
                    SourceItems(state = state, onEvent = onEvent)
                }
            }

            trackerPriorityItems(order = order, reorder = reorder, onEvent = onEvent)

            item {
                TachiCardGroups(modifier = Modifier.padding(top = scaled(GroupGap))) {
                    CoverItems(state = state, onEvent = onEvent)
                    TitleItems(state = state, onEvent = onEvent)
                    TagItems(state = state, onEvent = onEvent)
                    MangaBakaItems(state = state, onEvent = onEvent)
                }
            }
        }
    }

    TrackerDetailsDialogs(state = state, onEvent = onEvent)
}

@Preview
@Composable
private fun TrackerDetailsContentPreview() {
    TachiTheme(dynamicColor = false) {
        TrackerDetailsContent(state = TrackerDetailsUiState(), onEvent = {}, onBack = {})
    }
}
