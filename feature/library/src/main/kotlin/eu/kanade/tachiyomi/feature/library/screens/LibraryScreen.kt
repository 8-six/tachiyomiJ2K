package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryGridModel
import eu.kanade.tachiyomi.feature.library.components.LibrarySectionsGrid
import eu.kanade.tachiyomi.feature.library.components.previewEntry
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel

// The system picker does not know the .tachibk type, so every file is offered.
private val BACKUP_MIME_TYPES = arrayOf("*/*")

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onEntryClick: (WorkKey) -> Unit,
    onBrowseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(LibraryEvent.Resumed)
        onPauseOrDispose {}
    }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onEvent(LibraryEvent.ImportPicked(uri.toString()))
        }

    LibraryContent(
        state = state,
        onEvent = viewModel::onEvent,
        onEntryClick = onEntryClick,
        onImportClick = { picker.launch(BACKUP_MIME_TYPES) },
        onBrowseClick = onBrowseClick,
        modifier = modifier,
    )
}

@Suppress("LongParameterList") // State, events and the three navigation callbacks are stable inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryContent(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBrowseClick: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.library_title)) },
                actions = {
                    LibraryOverflowMenu(
                        isImportEnabled = state.importStatus != LibraryImportStatus.Running,
                        onImportClick = onImportClick,
                    )
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ImportStatus(status = state.importStatus, onDismiss = { onEvent(LibraryEvent.ImportStatusDismissed) })

            LibraryBody(
                state = state,
                onEvent = onEvent,
                onEntryClick = onEntryClick,
                onBrowseClick = onBrowseClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LibraryBody(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onBrowseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasEntries = state.sections.any { section -> section.entries.isNotEmpty() || section.isCollapsed }

    when {
        state.isLoading && !hasEntries -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingState()
            }
        }

        state.error != null && !hasEntries -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(
                    title = stringResource(R.string.library_error),
                    onRetry = { onEvent(LibraryEvent.RetryRequested) },
                )
            }
        }

        hasEntries -> {
            val model =
                remember(state.sections, state.display, state.coverRatios, state.grouping) {
                    LibraryGridModel(
                        sections = state.sections,
                        display = state.display,
                        coverRatios = state.coverRatios,
                        isHeaderShown = state.isSectionHeaderShown(),
                    )
                }

            LibrarySectionsGrid(
                model = model,
                onEntryClick = onEntryClick,
                onEvent = onEvent,
                modifier = modifier.fillMaxSize(),
            )
        }

        state.isFilterActive -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.library_no_matches),
                    icon = Icons.Default.Search,
                    actionLabel = stringResource(R.string.library_clear_filters),
                    onAction = {
                        onEvent(LibraryEvent.SearchCleared)
                        onEvent(LibraryEvent.FilterReset)
                    },
                )
            }
        }

        else -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.library_empty),
                    actionLabel = stringResource(R.string.library_browse),
                    onAction = onBrowseClick,
                )
            }
        }
    }
}

private fun LibraryUiState.isSectionHeaderShown(): Boolean {
    // J2K hides the header when the library is one ungrouped list with nothing to fold.
    val isSingleUngroupedList =
        grouping == LibraryGrouping.UNGROUPED && sections.singleOrNull()?.key == LibraryGroupKey.All

    return !isSingleUngroupedList
}

@Composable
private fun LibraryOverflowMenu(
    isImportEnabled: Boolean,
    onImportClick: () -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.library_more_options),
            onClick = { isExpanded = true },
        )

        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_import_backup)) },
                enabled = isImportEnabled,
                onClick = {
                    isExpanded = false
                    onImportClick()
                },
            )
        }
    }
}

@Composable
private fun ImportStatus(
    status: LibraryImportStatus,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (status) {
        LibraryImportStatus.Idle -> {}

        LibraryImportStatus.Running -> {
            LinearProgressIndicator(modifier = modifier.fillMaxWidth())
        }

        is LibraryImportStatus.Done -> {
            StatusMessage(
                text =
                    stringResource(
                        R.string.library_import_done,
                        pluralStringResource(
                            id = R.plurals.library_entries,
                            count = status.works,
                            formatArgs = arrayOf<Any>(status.works),
                        ),
                        pluralStringResource(
                            id = R.plurals.library_chapters,
                            count = status.chapters,
                            formatArgs = arrayOf<Any>(status.chapters),
                        ),
                        status.skipped,
                    ),
                onDismiss = onDismiss,
                modifier = modifier,
            )
        }

        is LibraryImportStatus.Failed -> {
            StatusMessage(
                text = stringResource(R.string.library_import_failed, status.reason),
                onDismiss = onDismiss,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun StatusMessage(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        modifier = modifier,
        trailingContent = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.library_dismiss)) }
        },
    ) {
        Text(text)
    }
}

@Preview
@Composable
private fun LibraryContentPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryContent(
            state =
                LibraryUiState(
                    isLoading = false,
                    sections =
                        listOf(
                            LibrarySection(
                                key = LibraryGroupKey.All,
                                entries =
                                    listOf(
                                        previewEntry(title = "Blue Period", unread = 3),
                                        previewEntry(title = "A Will Eternal"),
                                    ),
                            ),
                        ),
                ),
            onEvent = {},
            onEntryClick = {},
            onImportClick = {},
        )
    }
}
