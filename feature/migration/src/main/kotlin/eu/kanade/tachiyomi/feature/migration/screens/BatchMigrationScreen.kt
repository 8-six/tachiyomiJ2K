package eu.kanade.tachiyomi.feature.migration.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiExtendedFab
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.counted
import eu.kanade.tachiyomi.feature.migration.overlays.MigrationSourceMatchMenu
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationPhase
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationUiState
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationViewModel
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

@Composable
fun BatchMigrationScreen(
    viewModel: BatchMigrationViewModel,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BatchMigrationContent(
        state = state,
        onEvent = viewModel::onEvent,
        onDone = onDone,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * J2K's batch migration: pre-migration options, a list that searches each work in turn, then one apply and a report.
 * Back while the list is open asks "Stop migrating?" as J2K does; the works already migrated stay migrated.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchMigrationContent(
    state: BatchMigrationUiState,
    onEvent: (BatchMigrationEvent) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val back = {
        when {
            state.phase == BatchMigrationPhase.REVIEW -> onEvent(BatchMigrationEvent.StopRequested)
            state.isListBehind -> onEvent(BatchMigrationEvent.OptionsClosed)
            else -> onBack()
        }
    }

    BackHandler(enabled = state.phase != BatchMigrationPhase.APPLYING) { back() }

    TachiScaffold(
        modifier = modifier,
        topBar = {
            TachiTopBar(
                title = batchTitle(state),
                navigationIcon = {
                    if (state.phase != BatchMigrationPhase.APPLYING) {
                        TachiTooltip(label = stringResource(UiR.string.ui_back)) {
                            TachiIconButton(onClick = back) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(UiR.string.ui_back),
                                )
                            }
                        }
                    }
                },
                actions = { BatchMigrationActions(state = state, onEvent = onEvent) },
            )
        },
        floatingActionButton = { BatchMigrationButtons(state = state, onEvent = onEvent) },
    ) { padding ->
        BatchMigrationBody(state = state, onEvent = onEvent, onDone = onDone, contentPadding = padding)
    }

    BatchMigrationDialogs(state = state, onEvent = onEvent, onStop = onBack)
}

@Composable
private fun BatchMigrationActions(
    state: BatchMigrationUiState,
    onEvent: (BatchMigrationEvent) -> Unit,
) {
    if (state.phase == BatchMigrationPhase.OPTIONS && state.options.sources.isNotEmpty()) {
        MigrationSourceMatchMenu(
            onSelect = { match ->
                onEvent(BatchMigrationEvent.Options(MigrationOptionsEvent.SourcesMatched(match)))
            },
        )
    }

    if (state.phase == BatchMigrationPhase.REVIEW) {
        TachiIconButton(
            icon = ImageVector.vectorResource(R.drawable.ic_tune_24dp),
            contentDescription = stringResource(R.string.migration_batch_options),
            onClick = { onEvent(BatchMigrationEvent.OptionsRequested) },
        )
    }
}

@Composable
private fun BatchMigrationButtons(
    state: BatchMigrationUiState,
    onEvent: (BatchMigrationEvent) -> Unit,
) {
    if (state.phase == BatchMigrationPhase.OPTIONS && state.options.isStartAvailable) {
        val label = stringResource(R.string.migration_batch_start)

        TachiExtendedFab(
            expanded = true,
            onClick = { onEvent(BatchMigrationEvent.StartClicked) },
            label = label,
            description = label,
            icon = { Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null) },
        )
    }

    if (state.isApplyAvailable) ApplyButtons(count = state.foundCount, onEvent = onEvent)
}

@Composable
private fun ApplyButtons(
    count: Int,
    onEvent: (BatchMigrationEvent) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val copyLabel = stringResource(R.string.migration_mode_copy)
    val moveLabel =
        counted(id = R.plurals.migration_batch_move, count = count) ?: stringResource(R.string.migration_mode_move)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing.scaled(12.dp), Alignment.End),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
        modifier = Modifier.padding(start = spacing.scaled(16.dp)),
    ) {
        TachiExtendedFab(
            expanded = true,
            onClick = { onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.COPY)) },
            label = copyLabel,
            description = counted(id = R.plurals.migration_batch_copy, count = count) ?: copyLabel,
            isSecondary = true,
            icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
        )
        TachiExtendedFab(
            expanded = true,
            onClick = { onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.MOVE)) },
            label = moveLabel,
            description = moveLabel,
            icon = { Icon(painter = painterResource(R.drawable.ic_swap_horiz_24dp), contentDescription = null) },
        )
    }
}

@Composable
private fun BatchMigrationBody(
    state: BatchMigrationUiState,
    onEvent: (BatchMigrationEvent) -> Unit,
    onDone: () -> Unit,
    contentPadding: PaddingValues,
) {
    when (state.phase) {
        BatchMigrationPhase.LOADING -> {
            LoadingState(
                modifier = Modifier.padding(contentPadding).fillMaxSize(),
                label = stringResource(R.string.migration_batch_loading),
            )
        }

        BatchMigrationPhase.OPTIONS -> {
            MigrationOptionsPane(
                options = state.options,
                onEvent = { event -> onEvent(BatchMigrationEvent.Options(event)) },
                contentPadding = contentPadding,
            )
        }

        BatchMigrationPhase.REVIEW -> {
            BatchMigrationReviewPane(state = state, onEvent = onEvent, contentPadding = contentPadding)
        }

        BatchMigrationPhase.APPLYING -> {
            ApplyingPane(state = state, contentPadding = contentPadding)
        }

        BatchMigrationPhase.REPORT -> {
            state.report?.let { report ->
                BatchMigrationReportPane(report = report, onDone = onDone, contentPadding = contentPadding)
            }
        }
    }
}

@Composable
private fun ApplyingPane(
    state: BatchMigrationUiState,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier.padding(contentPadding).padding(LocalTachiSpacing.current.scaled(24.dp)).fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(12.dp), Alignment.CenterVertically),
    ) {
        TachiLinearProgress(
            progress = { if (state.applyTotal == 0) 0f else state.applied.toFloat() / state.applyTotal },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.migration_batch_applying, state.applied, state.applyTotal),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun batchTitle(state: BatchMigrationUiState): String =
    if (state.phase == BatchMigrationPhase.REVIEW) {
        stringResource(R.string.migration_batch_title_progress, state.doneCount, state.items.size)
    } else {
        stringResource(R.string.migration_batch_title)
    }
