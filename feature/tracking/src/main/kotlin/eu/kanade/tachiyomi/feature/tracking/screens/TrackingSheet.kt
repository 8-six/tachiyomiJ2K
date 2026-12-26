package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.TrackSearchPanel
import eu.kanade.tachiyomi.feature.tracking.components.TrackerList
import eu.kanade.tachiyomi.feature.tracking.components.TrackingSheetActions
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
const val TRACKING_REFRESH_TAG = "tracking_refresh"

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

    val uriHandler = rememberLinkHandler()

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

    val isReduced = LocalReduceMotion.current
    val sizeSpec = if (isReduced) snap() else MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    // The sheet slides to the height of what it shows: the pages swap in place and only this box grows.
    Box(modifier = modifier.fillMaxWidth().animateContentSize(sizeSpec).testTag(TRACKING_SHEET_TAG)) {
        AnimatedContent(
            targetState = state,
            contentKey = { shown -> shown.page() },
            transitionSpec = {
                val swap =
                    if (isReduced) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        fadeIn() togetherWith
                            fadeOut()
                    }

                swap using SizeTransform(clip = false) { _, _ -> snap() }
            },
            label = "tracking page",
        ) { shown ->
            SheetPage(state = shown, actions = actions)
        }

        TachiSnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

private enum class TrackingPage { LOADING, SEARCH, EMPTY, TRACKERS }

private fun TrackingSheetUiState.page(): TrackingPage =
    when {
        isLoading -> TrackingPage.LOADING
        search != null -> TrackingPage.SEARCH
        items.isEmpty() -> TrackingPage.EMPTY
        else -> TrackingPage.TRACKERS
    }

@Composable
private fun SheetPage(
    state: TrackingSheetUiState,
    actions: TrackingSheetActions,
) {
    when (state.page()) {
        TrackingPage.LOADING -> {
            Box(modifier = Modifier.fillMaxWidth().padding(scaled(32.dp)), contentAlignment = Alignment.Center) {
                TachiLoadingIndicator()
            }
        }

        TrackingPage.SEARCH -> {
            state.search?.let { search ->
                TrackSearchPanel(
                    search = search,
                    serviceName = state.item(search.syncId)?.name.orEmpty(),
                    onEvent = actions.onEvent,
                    modifier = Modifier.padding(bottom = scaled(16.dp)),
                )
            }
        }

        TrackingPage.EMPTY -> {
            Text(
                text = stringResource(R.string.tracking_none),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(scaled(24.dp)),
            )
        }

        TrackingPage.TRACKERS -> {
            Column {
                TachiSheetHeader(title = stringResource(R.string.tracking_title)) {
                    if (state.linkedCount > 0) {
                        TachiIconButton(
                            icon = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.tracking_refresh),
                            onClick = { actions.onEvent(TrackingSheetEvent.RefreshClicked) },
                            enabled = !state.isRefreshing,
                            modifier = Modifier.testTag(TRACKING_REFRESH_TAG),
                        )
                    }
                }

                TrackerList(state = state, actions = actions)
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
