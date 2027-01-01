package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLargeScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.onlyBottom
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.core.ui.components.withoutBottom
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.SettingsCategory
import eu.kanade.tachiyomi.feature.tracking.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.tracking.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.tracking.components.TrackerAccountRow
import eu.kanade.tachiyomi.feature.tracking.components.errorText
import eu.kanade.tachiyomi.feature.tracking.overlays.TrackersDialogs
import eu.kanade.tachiyomi.feature.tracking.state.TrackerAccount
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginKind
import eu.kanade.tachiyomi.feature.tracking.state.TrackersEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackersMessage
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackersViewModel
import eu.kanade.tachiyomi.feature.tracking.state.TrackingProgressSettings
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKERS_SCORING_TAG = "trackers_scoring"
const val TRACKERS_DETAILS_TAG = "trackers_details"

/** Settings > Tracking, as J2K's tracking settings. */
@Composable
fun TrackersScreen(
    viewModel: TrackersViewModel,
    onBack: () -> Unit,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = rememberLinkHandler()

    // The browser login comes back here: the logged-in marks are read again.
    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(TrackersEvent.Resumed)
        onPauseOrDispose {}
    }

    state.authUrl?.let { url ->
        SideEffect {
            viewModel.onEvent(TrackersEvent.AuthUrlOpened)
            uriHandler.openUri(url)
        }
    }

    TrackersContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onDetailsClick = onDetailsClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackersContent(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onDetailsClick: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(state.message, onEvent) {
        state.message?.let { message ->
            val text =
                when (message) {
                    is TrackersMessage.LoggedIn -> resources.getString(R.string.tracking_logged_in, message.serviceName)
                    is TrackersMessage.Failed -> resources.errorText(message.error, message.serviceName)
                    TrackersMessage.ScoringUpdated -> resources.getString(R.string.tracking_scoring_updated)
                    TrackersMessage.ScoringFailed -> resources.getString(R.string.tracking_scoring_failed)
                }

            onEvent(TrackersEvent.MessageShown)
            withContext(NonCancellable) {
                snackbar.showSnackbar(text)
            }
        }
    }

    TachiLargeScaffold(
        title = stringResource(R.string.tracking_title),
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
        modifier = modifier,
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding.withoutBottom()).fillMaxSize(),
            contentPadding = padding.onlyBottom(),
        ) {
            item {
                TachiCardGroups {
                    ServiceItems(state = state, onEvent = onEvent)
                    EnhancedItems(state = state, onEvent = onEvent)
                    ProgressItems(state = state, onEvent = onEvent)
                    DetailsItem(onClick = onDetailsClick)
                }
            }
        }
    }

    TrackersDialogs(state = state, onEvent = onEvent)
}

@Composable
private fun ProgressItems(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
) {
    val defaults = TrackingProgressSettings()

    SettingsCategory(R.string.tracking_progress)
    SettingsSwitchRow(
        titleRes = R.string.tracking_update_after_reading,
        summaryRes = R.string.tracking_update_after_reading_summary,
        isChecked = state.progress.isUpdatedAfterReading,
        default = defaults.isUpdatedAfterReading,
        onChange = { onEvent(TrackersEvent.UpdateAfterReadingToggled(it)) },
    )

    SettingsSwitchRow(
        titleRes = R.string.tracking_update_marked_read,
        isChecked = state.progress.isUpdatedWhenMarkedRead,
        default = defaults.isUpdatedWhenMarkedRead,
        onChange = { onEvent(TrackersEvent.UpdateWhenMarkedReadToggled(it)) },
    )

    SettingsSwitchRow(
        titleRes = R.string.tracking_auto_sync,
        summaryRes = R.string.tracking_auto_sync_summary,
        isChecked = state.progress.isAutoSyncedFromTrackers,
        default = defaults.isAutoSyncedFromTrackers,
        onChange = { onEvent(TrackersEvent.AutoSyncToggled(it)) },
    )
}

@Composable
private fun ServiceItems(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
) {
    SettingsCategory(R.string.tracking_services)

    state.services.forEach { account ->
        key(account.syncId) {
            TrackerAccountRow(account = account, onClick = { onEvent(account.clickEvent()) })
        }

        // J2K offers to read AniList's scoring type again while logged in to it.
        if (account.syncId == TrackerIds.ANILIST && account.isLogged) {
            ScoringRow(name = account.name, isUpdating = state.isScoringUpdating, onEvent = onEvent)
        }
    }

    SettingsInfoText(R.string.tracking_info)
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
private fun DetailsItem(onClick: () -> Unit) {
    SettingsCategory(R.string.tracker_details)
    TachiSettingRow(
        supportingContent = { Text(text = stringResource(R.string.tracker_details_settings_summary)) },
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .testTag(TRACKERS_DETAILS_TAG),
    ) {
        Text(text = stringResource(R.string.tracker_details))
    }
}

@Composable
private fun EnhancedItems(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
) {
    if (state.enhanced.isEmpty()) return

    SettingsCategory(R.string.tracking_enhanced_services)
    state.enhanced.forEach { account ->
        key(account.syncId) {
            TrackerAccountRow(account = account, onClick = { onEvent(TrackersEvent.EnhancedToggled(account.syncId)) })
        }
    }

    SettingsInfoText(R.string.tracking_enhanced_info)
}

private fun TrackerAccount.clickEvent(): TrackersEvent =
    when {
        loginKind == TrackerLoginKind.ENHANCED -> TrackersEvent.EnhancedToggled(syncId)
        isLogged -> TrackersEvent.LogoutClicked(syncId)
        else -> TrackersEvent.LoginClicked(syncId)
    }

@Composable
private fun ScoringRow(
    name: String,
    isUpdating: Boolean,
    onEvent: (TrackersEvent) -> Unit,
) {
    TachiSettingRow(
        trailingContent =
            if (isUpdating) {
                { TachiLoadingIndicator(modifier = Modifier.size(TachiTokens.Icon)) }
            } else {
                null
            },
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, enabled = !isUpdating) { onEvent(TrackersEvent.ScoringUpdateClicked) }
                .testTag(TRACKERS_SCORING_TAG),
    ) {
        Text(text = stringResource(R.string.tracking_update_scoring_type, name))
    }
}

@Preview
@Composable
private fun TrackersContentPreview() {
    TachiTheme(dynamicColor = false) {
        TrackersContent(
            state =
                TrackersUiState(
                    services =
                        listOf(
                            TrackerAccount(
                                syncId = 1,
                                name = "MyAnimeList",
                                loginKind = TrackerLoginKind.BROWSER,
                                isLogged = true,
                                username = "reader",
                            ),
                            TrackerAccount(
                                syncId = 3,
                                name = "Kitsu",
                                loginKind = TrackerLoginKind.CREDENTIALS,
                                isLogged = false,
                            ),
                        ),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
