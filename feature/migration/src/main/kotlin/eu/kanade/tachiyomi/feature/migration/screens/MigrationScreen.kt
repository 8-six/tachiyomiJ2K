package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictKind
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState
import eu.kanade.tachiyomi.feature.migration.state.MigrationViewModel

const val MIGRATION_LIST_TAG = "migration_list"

private const val PREVIEW_TITLE = "Blue Period"

@Composable
fun MigrationScreen(
    viewModel: MigrationViewModel,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MigrationContent(state = state, onEvent = viewModel::onEvent, onDone = onDone, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MigrationContent(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.migration_title)) }) },
    ) { padding ->
        MigrationBody(state = state, onEvent = onEvent, onDone = onDone, contentPadding = padding)
    }
}

@Composable
private fun MigrationBody(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    onDone: () -> Unit,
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
                CircularProgressIndicator()
            }
        }

        state.isMissing -> {
            Box(
                modifier = Modifier.padding(contentPadding).padding(24.dp).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.migration_missing),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        else -> {
            MigrationForm(state = state, onEvent = onEvent, contentPadding = contentPadding)
        }
    }
}

@Composable
private fun MigrationForm(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.padding(contentPadding).fillMaxSize().testTag(MIGRATION_LIST_TAG),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "source_heading") { SectionTitle(stringResource(R.string.migration_source_heading)) }
        item(key = "source") { ListItem { Text(state.sourceTitle) } }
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

        item(key = "online_heading") { SectionTitle(stringResource(R.string.migration_online_heading)) }
        item(key = "online") { OnlineDestinations(state = state, onEvent = onEvent) }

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
private fun OnlineDestinations(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            state.isSearchingOnline -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.migration_online_searching),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            state.hasOnlineSearchFailed -> {
                Text(
                    text = stringResource(R.string.migration_online_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )

                TextButton(onClick = { onEvent(MigrationEvent.OnlineSearchRequested) }) {
                    Text(stringResource(R.string.migration_online_retry))
                }
            }

            state.onlineCandidates.isEmpty() -> {
                Text(
                    text = stringResource(R.string.migration_online_no_candidates),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            else -> {
                for (row in state.onlineCandidates) {
                    CandidateItem(
                        row = row,
                        selected = state.selectedDestination == row.key,
                        onClick = { onEvent(MigrationEvent.DestinationSelected(row.key)) },
                    )
                }
            }
        }

        if (state.onlineFailedSources > 0) {
            Text(
                text =
                    pluralCount(
                        id = R.plurals.migration_online_failed_sources,
                        count = state.onlineFailedSources,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CandidateItem(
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

    ListItem(
        modifier = modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        supportingContent = { Text(supporting) },
        trailingContent = { RadioButton(selected = selected, onClick = null) },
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

    ListItem(
        modifier =
            modifier.selectable(
                selected = selected,
                enabled = enabled,
                onClick = onClick,
                role = Role.RadioButton,
            ),
        supportingContent = { Text(supporting) },
        trailingContent = { RadioButton(selected = selected, enabled = enabled, onClick = null) },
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
        )
    }
}
