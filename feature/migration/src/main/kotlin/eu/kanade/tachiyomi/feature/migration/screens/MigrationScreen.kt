package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.overlays.MigrationSourceMatchMenu
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictKind
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState
import eu.kanade.tachiyomi.feature.migration.state.MigrationViewModel

const val MIGRATION_LIST_TAG = "migration_list"

private const val PREVIEW_TITLE = "Blue Period"

@Composable
fun MigrationScreen(
    viewModel: MigrationViewModel,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MigrationContent(
        state = state,
        onEvent = viewModel::onEvent,
        onDone = onDone,
        onBack = onBack,
        modifier = modifier,
    )
}

/** J2K's migration of one work: the pre-migration step, then the match it found with the plan to confirm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MigrationContent(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiScaffold(
        modifier = modifier,
        topBar = {
            TachiTopBar(
                title = stringResource(R.string.migration_title),
                navigationIcon = {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.migration_back),
                        onClick = onBack,
                    )
                },
                actions = { MigrationActions(state = state, onEvent = onEvent) },
            )
        },
    ) { padding ->
        MigrationBody(state = state, onEvent = onEvent, onDone = onDone, onBack = onBack, contentPadding = padding)
    }

    MigrationConfirmation(state = state, onEvent = onEvent)
}

@Composable
private fun MigrationActions(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    val isStarted = !state.isLoading && !state.isMissing && state.result == null

    when {
        !isStarted || state.options.sources.isEmpty() -> {}

        state.isChoosingOptions -> {
            MigrationSourceMatchMenu(
                onSelect = { match ->
                    onEvent(MigrationEvent.Options(MigrationOptionsEvent.SourcesMatched(match)))
                },
            )
        }

        else -> {
            TachiTextButton(
                onClick = { onEvent(MigrationEvent.OptionsRequested) },
                enabled = !state.isApplying,
            ) {
                Text(stringResource(R.string.migration_choose_sources))
            }
        }
    }
}

@Composable
private fun MigrationBody(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
) {
    val result = state.result

    when {
        result != null -> {
            MigrationResult(summary = result, onDone = onDone, contentPadding = contentPadding)
        }

        state.isLoading -> {
            Box(
                modifier = Modifier.padding(contentPadding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                TachiLoadingIndicator()
            }
        }

        state.isMissing -> {
            Box(
                modifier =
                    Modifier
                        .padding(contentPadding)
                        .padding(LocalTachiSpacing.current.scaled(24.dp))
                        .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.migration_missing),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        state.isChoosingOptions -> {
            MigrationOptionsPane(
                options = state.options,
                onEvent = { event -> onEvent(MigrationEvent.Options(event)) },
                onStart = { onEvent(MigrationEvent.StartClicked) },
                contentPadding = contentPadding,
            )
        }

        else -> {
            MigrationForm(state = state, onEvent = onEvent, onSkip = onBack, contentPadding = contentPadding)
        }
    }
}

@Composable
private fun MigrationForm(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    onSkip: () -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.padding(contentPadding).fillMaxSize().testTag(MIGRATION_LIST_TAG),
        contentPadding = PaddingValues(LocalTachiSpacing.current.scaled(16.dp)),
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
    ) {
        item(key = "source_heading") { SectionTitle(stringResource(R.string.migration_source_heading)) }
        item(key = "source") { TachiListItem { Text(state.sourceTitle) } }
        item(key = "flags") {
            MigrationFlagChips(
                flags = state.options.values.flags,
                onToggle = { flag -> onEvent(MigrationEvent.Options(MigrationOptionsEvent.FlagToggled(flag))) },
            )
        }

        item(key = "destination_heading") {
            SectionTitle(stringResource(R.string.migration_destination_heading))
        }

        if (state.candidates.isEmpty()) {
            item(key = "no_candidates") {
                Text(
                    text = stringResource(R.string.migration_no_candidates),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            items(state.candidates, key = { row -> "${row.key.sourceId}:${row.key.path}" }) { row ->
                CandidateItem(
                    row = row,
                    selected = state.selectedDestination == row.key,
                    onClick = { onEvent(MigrationEvent.DestinationSelected(row.key)) },
                )
            }
        }

        onlineItems(state = state, onEvent = onEvent)

        modeItems(state = state, onEvent = onEvent)

        if (state.selectedDestination == null) {
            item(key = "destination_hint") {
                Text(
                    text = stringResource(R.string.migration_select_destination),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            item(key = "plan") { PlanSection(state = state, onEvent = onEvent) }
        }

        item(key = "skip") {
            TachiTextButton(onClick = onSkip, enabled = !state.isApplying, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.migration_dont_migrate))
            }
        }
    }
}

private fun LazyListScope.modeItems(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    item(key = "mode_heading") { SectionTitle(stringResource(R.string.migration_mode_heading)) }
    item(key = "mode_move") {
        ModeItem(
            mode = MigrationMode.MOVE,
            selected = state.mode == MigrationMode.MOVE,
            enabled = !state.isApplying,
            onClick = { onEvent(MigrationEvent.ModeSelected(MigrationMode.MOVE)) },
        )
    }

    item(key = "mode_copy") {
        ModeItem(
            mode = MigrationMode.COPY,
            selected = state.mode == MigrationMode.COPY,
            enabled = !state.isApplying,
            onClick = { onEvent(MigrationEvent.ModeSelected(MigrationMode.COPY)) },
        )
    }
}

@Composable
internal fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text = text, style = MaterialTheme.typography.titleSmall, modifier = modifier)
}

@Composable
internal fun CandidateItem(
    row: MigrationCandidateRow,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sourceName = row.sourceName

    val supporting =
        if (sourceName == null) {
            val chapters =
                pluralStringResource(
                    id = R.plurals.migration_candidate_chapters,
                    count = row.chapterCount,
                    formatArgs = arrayOf<Any>(row.chapterCount),
                )

            row.author?.let { author -> stringResource(R.string.migration_candidate_supporting, author, chapters) }
                ?: chapters
        } else {
            row.author?.let { author ->
                stringResource(R.string.migration_candidate_supporting, author, sourceName)
            }
                ?: sourceName
        }

    TachiListItem(
        modifier = modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        supportingContent = { Text(supporting) },
        trailingContent = { TachiRadioButton(selected = selected) },
    ) {
        Text(row.title)
    }
}

@Composable
private fun ModeItem(
    mode: MigrationMode,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label =
        when (mode) {
            MigrationMode.MOVE -> stringResource(R.string.migration_mode_move)
            MigrationMode.COPY -> stringResource(R.string.migration_mode_copy)
        }

    val supporting =
        when (mode) {
            MigrationMode.MOVE -> stringResource(R.string.migration_mode_move_supporting)
            MigrationMode.COPY -> stringResource(R.string.migration_mode_copy_supporting)
        }

    TachiListItem(
        modifier =
            modifier.selectable(
                selected = selected,
                enabled = enabled,
                onClick = onClick,
                role = Role.RadioButton,
            ),
        supportingContent = { Text(supporting) },
        trailingContent = { TachiRadioButton(selected = selected, enabled = enabled) },
    ) {
        Text(label)
    }
}

@ReadOnlyComposable
@Composable
internal fun pluralCount(
    id: Int,
    count: Int,
): String =
    pluralStringResource(
        id = id,
        count = count,
        formatArgs = arrayOf<Any>(count),
    )

@Preview
@Composable
private fun MigrationContentPreview() {
    val destination = WorkKey(sourceId = 2L, path = "/dest")

    TachiTheme(dynamicColor = false) {
        MigrationContent(
            state =
                MigrationUiState(
                    isLoading = false,
                    sourceTitle = PREVIEW_TITLE,
                    sourceKind = MediaKind.MANGA,
                    candidates =
                        listOf(
                            MigrationCandidateRow(
                                key = destination,
                                title = PREVIEW_TITLE,
                                author = "Tsubasa Yamaguchi",
                                chapterCount = 60,
                            ),
                        ),
                    selectedDestination = destination,
                    plan =
                        MigrationPlanSummary(
                            destinationTitle = PREVIEW_TITLE,
                            chapters = 2,
                            history = 1,
                            categories = listOf("Lidos"),
                            tracking = 0,
                            downloads = 0,
                            unmatchedChapters = 0,
                            conflicts =
                                listOf(
                                    MigrationConflictRow(
                                        kind = MigrationConflictKind.EXISTING_CHAPTER_STATE,
                                        target = "/dest/1",
                                    ),
                                ),
                        ),
                ),
            onEvent = {},
            onDone = {},
            onBack = {},
        )
    }
}
