package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibraryRow
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel

const val LIBRARY_LIST_TAG = "library_list"

// The system picker does not know the .tachibk type, so every file is offered.
private val BACKUP_MIME_TYPES = arrayOf("*/*")

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onEntryClick: (WorkKey) -> Unit,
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
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryContent(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.library_title)) },
                actions = {
                    TextButton(onClick = onImportClick, enabled = state.importStatus != LibraryImportStatus.Running) {
                        Text(stringResource(R.string.library_import_backup))
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ImportStatus(status = state.importStatus, onDismiss = { onEvent(LibraryEvent.ImportStatusDismissed) })

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                state.rows.isEmpty() -> {
                    Text(
                        text = stringResource(R.string.library_empty),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }

                else -> {
                    LazyColumn(modifier = Modifier.testTag(LIBRARY_LIST_TAG)) {
                        items(state.rows, key = { row -> "${row.key.sourceId}:${row.key.path}" }) { row ->
                            LibraryRowItem(row = row, onClick = { onEntryClick(row.key) })
                        }
                    }
                }
            }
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

@Composable
private fun LibraryRowItem(
    row: LibraryRow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kind =
        when (row.kind) {
            MediaKind.MANGA -> stringResource(R.string.library_kind_manga)
            MediaKind.NOVEL -> stringResource(R.string.library_kind_novel)
        }

    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        supportingContent = {
            Text(
                stringResource(
                    R.string.library_row_supporting,
                    kind,
                    pluralStringResource(
                        id = R.plurals.library_progress,
                        count = row.totalCount,
                        formatArgs = arrayOf<Any>(row.readCount, row.totalCount),
                    ),
                ),
            )
        },
    ) {
        Text(row.title)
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
                    rows =
                        listOf(
                            LibraryRow(
                                key = WorkKey(sourceId = 1L, path = "/a"),
                                title = "Blue Period",
                                kind = MediaKind.MANGA,
                                readCount = 3,
                                totalCount = 60,
                            ),
                            LibraryRow(
                                key = WorkKey(sourceId = 2L, path = "/b"),
                                title = "Lord of Mysteries",
                                kind = MediaKind.NOVEL,
                                readCount = 0,
                                totalCount = 1,
                            ),
                        ),
                    importStatus = LibraryImportStatus.Done(works = 2, chapters = 61, skipped = 0),
                ),
            onEvent = {},
            onEntryClick = {},
            onImportClick = {},
        )
    }
}
