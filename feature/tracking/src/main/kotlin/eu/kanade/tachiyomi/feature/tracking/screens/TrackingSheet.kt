package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.TrackSearchPanel
import eu.kanade.tachiyomi.feature.tracking.components.TrackerCard
import eu.kanade.tachiyomi.feature.tracking.components.TrackerCardStatus
import eu.kanade.tachiyomi.feature.tracking.components.TrackerEditorRow
import eu.kanade.tachiyomi.feature.tracking.components.TrackingSheetActions
import eu.kanade.tachiyomi.feature.tracking.components.TrackingSheetHeader
import eu.kanade.tachiyomi.feature.tracking.components.errorText
import eu.kanade.tachiyomi.feature.tracking.overlays.TrackingSheetDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingMessage
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetViewModel
import eu.kanade.tachiyomi.feature.tracking.state.item
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

const val TRACKING_SHEET_TAG = "tracking_sheet"

/** J2K's tracking sheet of the details screen, over the work's details. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackingSheet(
    viewModel: TrackingSheetViewModel,
    actions: TrackingSheetActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    TachiModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        TrackingSheetContent(state = state, actions = actions)
    }

    TrackingSheetDialog(state = state, onEvent = actions.onEvent)

    val uriHandler = LocalUriHandler.current

    state.authUrl?.let { url ->
        SideEffect {
            actions.onEvent(TrackingSheetEvent.AuthUrlOpened)
            uriHandler.openUri(url)
        }
    }
}

@Composable
fun TrackingSheetContent(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val search = state.search

    BackHandler(enabled = state.isEditing) { actions.onEvent(TrackingSheetEvent.EditorToggled(isOpen = false)) }

    BackHandler(enabled = search != null) { actions.onEvent(TrackingSheetEvent.SearchClosed) }

    LaunchedEffect(state.message, actions) {
        state.message?.let { message ->
            val text =
                when (message) {
                    is TrackingMessage.Failed -> resources.errorText(message.error, message.serviceName)
                    TrackingMessage.NoMatch -> resources.getString(R.string.tracking_no_match)
                    TrackingMessage.Offline -> resources.getString(R.string.tracking_offline)
                }

            actions.onEvent(TrackingSheetEvent.MessageShown)
            withContext(NonCancellable) {
                snackbar.showSnackbar(text)
            }
        }
    }

    Box(modifier = modifier.fillMaxWidth().testTag(TRACKING_SHEET_TAG)) {
        when {
            state.isLoading -> {
                TachiLoadingIndicator(modifier = Modifier.align(Alignment.Center).padding(32.dp))
            }

            search != null -> {
                TrackSearchPanel(
                    search = search,
                    serviceName = state.item(search.syncId)?.name.orEmpty(),
                    onEvent = actions.onEvent,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }

            state.items.isEmpty() -> {
                Text(
                    text = stringResource(R.string.tracking_none),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }

            else -> {
                Column {
                    TrackingSheetHeader(state = state, onEvent = actions.onEvent)

                    if (state.isEditing) {
                        EditorList(state = state, onEvent = actions.onEvent)
                    } else {
                        TrackerList(state = state, actions = actions)
                    }
                }
            }
        }

        TachiSnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun TrackerList(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
) {
    // J2K reads a tracker again after its entry was opened in the browser, where the user may have changed it.
    var openedInBrowser by rememberSaveable { mutableStateOf<Int?>(null) }

    LifecycleResumeEffect(actions) {
        openedInBrowser?.let { syncId -> actions.onEvent(TrackingSheetEvent.BrowserReturned(syncId)) }
        openedInBrowser = null
        onPauseOrDispose {
            // Nothing to stop: the refresh is one event.
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(state.items, key = { item -> item.syncId }) { item ->
            TrackerCard(
                item = item,
                status = TrackerCardStatus(isBusy = item.syncId in state.busy, isFailed = item.syncId in state.failed),
                actions = actions,
                onOpenBrowser = { openedInBrowser = item.syncId },
            )
        }
    }
}

@Composable
private fun EditorList(
    state: TrackingSheetUiState,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.items.filter { it.isLogged && it.entry != null }, key = { item -> item.syncId }) { item ->
            item.entry?.let { entry ->
                TrackerEditorRow(
                    item = item,
                    entry = entry,
                    status =
                        TrackerCardStatus(isBusy = item.syncId in state.busy, isFailed = item.syncId in state.failed),
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Preview
@Composable
private fun TrackingSheetContentPreview() {
    TachiTheme(dynamicColor = false) {
        TrackingSheetContent(
            state =
                TrackingSheetUiState(
                    isLoading = false,
                    items =
                        listOf(
                            TrackerItem(
                                syncId = 2,
                                name = "AniList",
                                isLogged = true,
                                isEnhanced = false,
                                entry =
                                    TrackedEntry(
                                        title = "Berserk",
                                        url = "https://anilist.co/manga/30002",
                                        status = null,
                                        lastChapterRead = 12,
                                        totalChapters = 380,
                                        score = "8",
                                        scoreIndex = 8,
                                        startedAt = 0L,
                                        finishedAt = 0L,
                                        isPrivate = false,
                                    ),
                                scores = listOf("0", "8"),
                                hasReadingDates = true,
                            ),
                            TrackerItem(syncId = 1, name = "MyAnimeList", isLogged = false, isEnhanced = false),
                        ),
                ),
            actions = TrackingSheetActions(),
        )
    }
}
