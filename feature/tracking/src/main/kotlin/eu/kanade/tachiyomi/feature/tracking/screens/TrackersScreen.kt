package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.TrackerAccountRow
import eu.kanade.tachiyomi.feature.tracking.components.errorText
import eu.kanade.tachiyomi.feature.tracking.overlays.TrackersDialogs
import eu.kanade.tachiyomi.feature.tracking.state.TrackerAccount
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginKind
import eu.kanade.tachiyomi.feature.tracking.state.TrackersEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackersMessage
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackersViewModel

const val TRACKERS_SCORING_TAG = "trackers_scoring"

/** Settings > Tracking, as J2K's tracking settings. */
@Composable
fun TrackersScreen(
    viewModel: TrackersViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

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

    TrackersContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackersContent(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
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
            snackbar.showSnackbar(text)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.tracking_title)) },
                navigationIcon = {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.tracking_back),
                        onClick = onBack,
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            progressItems(state = state, onEvent = onEvent)
            serviceItems(state = state, onEvent = onEvent)
            enhancedItems(state = state, onEvent = onEvent)
        }
    }

    TrackersDialogs(state = state, onEvent = onEvent)
}

private fun LazyListScope.progressItems(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
) {
    item(key = "progress") { Category(R.string.tracking_progress) }
    item(key = "after_reading") {
        SwitchRow(
            titleRes = R.string.tracking_update_after_reading,
            isChecked = state.progress.isUpdatedAfterReading,
            onChange = { onEvent(TrackersEvent.UpdateAfterReadingToggled(it)) },
        )
    }

    item(key = "marked_read") {
        SwitchRow(
            titleRes = R.string.tracking_update_marked_read,
            isChecked = state.progress.isUpdatedWhenMarkedRead,
            onChange = { onEvent(TrackersEvent.UpdateWhenMarkedReadToggled(it)) },
        )
    }

    item(key = "auto_sync") {
        SwitchRow(
            titleRes = R.string.tracking_auto_sync,
            summaryRes = R.string.tracking_auto_sync_summary,
            isChecked = state.progress.isAutoSyncedFromTrackers,
            onChange = { onEvent(TrackersEvent.AutoSyncToggled(it)) },
        )
    }
}

private fun LazyListScope.serviceItems(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
) {
    item(key = "services") { Category(R.string.tracking_services) }

    state.services.forEach { account ->
        item(key = "service_${account.syncId}") {
            TrackerAccountRow(account = account, onClick = { onEvent(account.clickEvent()) })
        }

        // J2K offers to read AniList's scoring type again while logged in to it.
        if (account.syncId == TrackerIds.ANILIST && account.isLogged) {
            item(key = "anilist_scoring") {
                ScoringRow(name = account.name, isUpdating = state.isScoringUpdating, onEvent = onEvent)
            }
        }
    }

    item(key = "services_info") { InfoText(R.string.tracking_info) }
}

private fun LazyListScope.enhancedItems(
    state: TrackersUiState,
    onEvent: (TrackersEvent) -> Unit,
) {
    if (state.enhanced.isEmpty()) return

    item(key = "enhanced") { Category(R.string.tracking_enhanced_services) }
    items(state.enhanced, key = { account -> "enhanced_${account.syncId}" }) { account ->
        TrackerAccountRow(account = account, onClick = { onEvent(TrackersEvent.EnhancedToggled(account.syncId)) })
    }

    item(key = "enhanced_info") { InfoText(R.string.tracking_enhanced_info) }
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
    ListItem(
        trailingContent =
            if (isUpdating) {
                { CircularProgressIndicator(modifier = Modifier.size(TachiTokens.Icon)) }
            } else {
                null
            },
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .clickable(role = Role.Button, enabled = !isUpdating) { onEvent(TrackersEvent.ScoringUpdateClicked) }
                .testTag(TRACKERS_SCORING_TAG),
    ) {
        Text(text = stringResource(R.string.tracking_update_scoring_type, name))
    }
}

@Composable
private fun Category(
    @StringRes titleRes: Int,
) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SwitchRow(
    @StringRes titleRes: Int,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
    @StringRes summaryRes: Int? = null,
) {
    ListItem(
        supportingContent = summaryRes?.let { summary -> { Text(text = stringResource(summary)) } },
        trailingContent = { Switch(checked = isChecked, onCheckedChange = null) },
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .toggleable(value = isChecked, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(text = stringResource(titleRes))
    }
}

@Composable
private fun InfoText(
    @StringRes textRes: Int,
) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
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
