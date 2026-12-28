package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiButtonPair
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiPairButton
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.MigrationCarryFold
import eu.kanade.tachiyomi.feature.migration.components.MigrationCompareTable
import eu.kanade.tachiyomi.feature.migration.components.MigrationCovers
import eu.kanade.tachiyomi.feature.migration.components.counted
import eu.kanade.tachiyomi.feature.migration.components.migrationErrorMessage
import eu.kanade.tachiyomi.feature.migration.state.MigrationError
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPage
import eu.kanade.tachiyomi.feature.migration.state.MigrationSide
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val MIGRATION_WORKS_TAG = "migration_works"

/** The two works, what changes between them and the two ways to go on. */
@Composable
internal fun MigrationWorksPage(
    state: MigrationUiState,
    work: MigrationSide,
    onEvent: (MigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().testTag(MIGRATION_WORKS_TAG)) {
        TachiSheetHeader(
            title = stringResource(R.string.migration_title),
            edge = TachiTokens.CardTextMargin,
        )
        Column(modifier = Modifier.weight(weight = 1f, fill = false).verticalScroll(rememberScrollState())) {
            MigrationCovers(work = work, destination = state.destination, isSearching = state.isSearching)
            Spacer(modifier = Modifier.height(scaled(16.dp)))
            TachiCardGroups {
                MigrationCompareTable(work = work, destination = state.destination)
                TachiGroupBreak()
                DestinationRow(
                    state = state,
                    onClick = { onEvent(MigrationEvent.PageOpened(MigrationPage.DESTINATIONS)) },
                )
                TachiGroupBreak()
                MigrationCarryFold(
                    flags = state.options.values.flags,
                    onToggle = { flag ->
                        onEvent(MigrationEvent.Options(MigrationOptionsEvent.FlagToggled(flag)))
                    },
                )
            }
        }

        PageFooter(state = state, work = work, onEvent = onEvent)
    }
}

@Composable
private fun DestinationRow(
    state: MigrationUiState,
    onClick: () -> Unit,
) {
    val label =
        if (state.destination == null && !state.isSearching) {
            R.string.migration_choose_destination
        } else {
            R.string.migration_change_destination
        }

    TachiListItem(
        modifier = Modifier.clickable(enabled = !state.isApplying, role = Role.Button, onClick = onClick),
        colors = tachiItemColors(),
        supportingContent = { Text(othersText(state)) },
        leadingContent = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
        trailingContent = {
            Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        },
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun othersText(state: MigrationUiState): String {
    val silent = counted(id = R.plurals.migration_sources_silent, count = state.failedSources)
    val found =
        counted(id = R.plurals.migration_others_found, count = state.otherCount)
            ?: stringResource(R.string.migration_others_none)

    return when {
        state.isSearching -> stringResource(R.string.migration_online_searching)
        state.hasSearchFailed -> stringResource(R.string.migration_online_failed)
        silent == null -> found
        else -> stringResource(R.string.migration_joined, found, silent)
    }
}

@Composable
private fun PageFooter(
    state: MigrationUiState,
    work: MigrationSide,
    onEvent: (MigrationEvent) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = TachiTokens.CardMargin)) {
        if (state.isApplying) {
            TachiLinearProgress(modifier = Modifier.fillMaxWidth().padding(top = scaled(8.dp)))
        }

        FooterNote(state = state, work = work, onRetry = { onEvent(MigrationEvent.PlanRetried) })
        TachiButtonPair(
            other =
                TachiPairButton(
                    label = stringResource(R.string.migration_mode_copy),
                    icon = rememberVectorPainter(Icons.Filled.Add),
                    isEnabled = state.isReady,
                    onClick = { onEvent(MigrationEvent.ConfirmRequested(MigrationMode.COPY)) },
                ),
            main =
                TachiPairButton(
                    label = stringResource(R.string.migration_mode_move),
                    icon = painterResource(R.drawable.ic_swap_horiz_24dp),
                    isEnabled = state.isReady,
                    onClick = { onEvent(MigrationEvent.ConfirmRequested(MigrationMode.MOVE)) },
                ),
            modifier = Modifier.padding(vertical = scaled(8.dp)),
        )
    }
}

@Composable
private fun FooterNote(
    state: MigrationUiState,
    work: MigrationSide,
    onRetry: () -> Unit,
) {
    val error = state.error
    val name = work.sourceName
    val text =
        when {
            error != null -> migrationErrorMessage(error)
            state.isApplying -> stringResource(R.string.migration_applying)
            state.isPlanning -> stringResource(R.string.migration_manual_preparing)
            state.destination == null && !state.isSearching -> stringResource(R.string.migration_not_found_note)
            name == null -> stringResource(R.string.migration_move_note_unknown)
            else -> stringResource(R.string.migration_move_note, name)
        }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = scaled(16.dp), vertical = scaled(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color =
                if (error == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )

        if (error == MigrationError.DESTINATION_FETCH_FAILED) {
            TachiTextButton(onClick = onRetry) { Text(stringResource(UiR.string.ui_retry)) }
        }
    }
}
